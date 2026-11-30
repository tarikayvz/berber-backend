package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.mockito.InOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.berberapp.exception.ForbiddenException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.test.util.ReflectionTestUtils;


import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;


import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class EmployeeActivationServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private BarberShopRepository barberShopRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private AppointmentRepository appointmentRepository;
    
    @Mock
    private EntityManager entityManager;

    @Mock
    private EmployeeNotificationService employeeNotificationService;
    
    @Mock
    private SessionRevocationService sessionRevocationService;

    @InjectMocks
    private EmployeeService employeeService;

    private User owner;

    private BarberShop shop;

    private Employee employee;

    private static final String EMAIL =
        "ahmet@example.com";

    private static final Long OWNER_ID = 1L;

    private static final Long SHOP_ID = 2L;

    private static final Long EMPLOYEE_ID = 2L;

    // ==========================================
    // HER TESTTEN ONCE CALISIR
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = new User();

        ReflectionTestUtils.setField(
            owner, "id", OWNER_ID);

        owner.setName("Ahmet Yilmaz");

        owner.setEmail(EMAIL);

        owner.setRole("BARBER_OWNER");

        shop = new BarberShop();

        ReflectionTestUtils.setField(
            shop, "id", SHOP_ID);

        shop.setName("Elite Barber");

        shop.setOwner(owner);

        employee = new Employee();

        employee.setId(EMPLOYEE_ID);

        employee.setName("Ali Demir");

        employee.setActive(false);

        employee.setBarberShop(shop);
    }

    // ==========================================
    // SAHIPLIK SORGULARINI TAKLIT ET
    // ==========================================

    private void mockOwnedEmployee() {

        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(owner));

        when(employeeRepository.findOwnedEmployeeForUpdate(
                EMPLOYEE_ID,
                OWNER_ID))
            .thenReturn(Optional.of(employee));
    }

    private User linkedAccount(boolean active) {
        User account = new User();
        ReflectionTestUtils.setField(account, "id", 20L);
        account.setRole("EMPLOYEE");
        account.setActive(active);
        employee.setUser(account);
        when(userRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(account));
        return account;
    }

    private void activate() {
        employeeService.activateEmployee(EMPLOYEE_ID, EMAIL);
    }

    private void verifyNoWrites() {
        verify(employeeRepository, never()).saveAndFlush(any());
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(appointmentRepository, employeeNotificationService);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldRevokeBeforeActivationAndPreserveAccountStatus(boolean active) {
        mockOwnedEmployee();
        User account = linkedAccount(active);
        long version = account.getTokenVersion();
        doAnswer(invocation -> {
            assertFalse(employee.isActive());
            account.incrementTokenVersion();
            return null;
        }).when(sessionRevocationService).revokeBeforeAccountActivation(account);
        when(employeeRepository.saveAndFlush(employee)).thenAnswer(invocation -> {
            assertTrue(employee.isActive());
            return employee;
        });
        activate();
        InOrder order = inOrder(employeeRepository, userRepository, entityManager, sessionRevocationService);
        order.verify(employeeRepository).findOwnedEmployeeForUpdate(EMPLOYEE_ID, OWNER_ID);
        order.verify(userRepository).findByIdForUpdate(20L);
        order.verify(entityManager).refresh(account, LockModeType.PESSIMISTIC_WRITE);
        order.verify(sessionRevocationService).revokeBeforeAccountActivation(account);
        order.verify(userRepository).saveAndFlush(account);
        order.verify(employeeRepository).saveAndFlush(employee);
        assertTrue(employee.isActive());
        assertEquals(active, account.isActive());
        assertEquals(version + 1, account.getTokenVersion());
        verifyNoMoreInteractions(sessionRevocationService);
        verifyNoInteractions(appointmentRepository, employeeNotificationService);
    }

    @Test void shouldSkipAlreadyActiveProfile() {
        employee.setActive(true);
        mockOwnedEmployee();
        activate();
        verifyNoWrites();
        verifyNoInteractions(sessionRevocationService, entityManager);
        verify(userRepository, never()).findByIdForUpdate(any());
    }

    @Test void shouldActivateWithoutLinkedAccount() {
        mockOwnedEmployee();
        when(employeeRepository.saveAndFlush(employee)).thenReturn(employee);
        activate();
        assertTrue(employee.isActive());
        verify(employeeRepository).saveAndFlush(employee);
        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(sessionRevocationService, entityManager, appointmentRepository, employeeNotificationService);
    }

    @Test void shouldRejectUnknownOwner() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.empty());
        assertThrows(UnauthorizedException.class, this::activate);
        verifyNoWrites();
        verifyNoInteractions(sessionRevocationService, entityManager);
    }

    @Test void shouldRejectWrongOwnerRole() {
        owner.setRole("CUSTOMER");
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        assertThrows(ForbiddenException.class, this::activate);
        verifyNoWrites();
        verifyNoInteractions(sessionRevocationService, entityManager);
    }

    @Test void shouldRejectForeignEmployee() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(employeeRepository.findOwnedEmployeeForUpdate(EMPLOYEE_ID, OWNER_ID)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, this::activate);
        verifyNoWrites();
        verifyNoInteractions(sessionRevocationService, entityManager);
    }

    @Test void shouldRejectMissingLockedAccount() {
        mockOwnedEmployee();
        User account = new User();
        ReflectionTestUtils.setField(account, "id", 20L);
        employee.setUser(account);
        when(userRepository.findByIdForUpdate(20L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, this::activate);
        assertFalse(employee.isActive());
        verifyNoWrites();
        verifyNoInteractions(sessionRevocationService, entityManager);
    }

    @Test void shouldRejectRoleChangedAfterLock() {
        mockOwnedEmployee();
        User account = linkedAccount(true);
        doAnswer(invocation -> { account.setRole("CUSTOMER"); return null; })
            .when(entityManager).refresh(account, LockModeType.PESSIMISTIC_WRITE);
        assertThrows(ConflictException.class, this::activate);
        assertFalse(employee.isActive());
        verifyNoWrites();
        verifyNoInteractions(sessionRevocationService);
    }

    @Test void shouldPropagateRevocationFailure() {
        mockOwnedEmployee();
        User account = linkedAccount(true);
        var failure = new IllegalStateException("revocation failed");
        doThrow(failure).when(sessionRevocationService).revokeBeforeAccountActivation(account);
        assertSame(failure, assertThrows(IllegalStateException.class, this::activate));
        assertFalse(employee.isActive());
        verifyNoWrites();
    }

    @Test void shouldNotActivateWhenAccountSaveFails() {
        mockOwnedEmployee();
        User account = linkedAccount(true);
        var failure = new IllegalStateException("account save failed");
        when(userRepository.saveAndFlush(account)).thenThrow(failure);
        assertSame(failure, assertThrows(IllegalStateException.class, this::activate));
        assertFalse(employee.isActive());
        verify(sessionRevocationService).revokeBeforeAccountActivation(account);
        verify(employeeRepository, never()).saveAndFlush(any());
    }
}
