
package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;

import org.mockito.InOrder;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import com.berberapp.dto.EmployeeRequest;
import com.berberapp.exception.BadRequestException;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import com.berberapp.dto.EmployeeResponse;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.ConflictException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class EmployeeDeactivationServiceTest {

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

        employee.setActive(true);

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

    private void noAppointments() {
        when(appointmentRepository.findActiveFutureAppointments(eq(EMPLOYEE_ID),
            any(LocalDateTime.class), anyList(), eq(AppointmentStatus.IN_PROGRESS)))
            .thenReturn(List.of());
    }
    private User linkedAccount() {
        User account = new User();
        ReflectionTestUtils.setField(account, "id", 20L);
        account.setRole("EMPLOYEE"); account.setActive(true);
        employee.setUser(account);
        when(userRepository.findByIdForUpdate(20L)).thenReturn(Optional.of(account));
        return account;
    }
    private void deactivate() { employeeService.deactivateEmployee(EMPLOYEE_ID, EMAIL); }
    @Test void shouldRevokeBeforeSavingProfile() {
        mockOwnedEmployee(); noAppointments(); User account = linkedAccount();
        long version = account.getTokenVersion();
        when(employeeRepository.saveAndFlush(employee)).thenReturn(employee);
        deactivate();
        InOrder order = inOrder(employeeRepository, appointmentRepository, userRepository,
            entityManager, sessionRevocationService);
        order.verify(employeeRepository).findOwnedEmployeeForUpdate(EMPLOYEE_ID, OWNER_ID);
        order.verify(appointmentRepository).findActiveFutureAppointments(eq(EMPLOYEE_ID),
            any(LocalDateTime.class), anyList(), eq(AppointmentStatus.IN_PROGRESS));
        order.verify(userRepository).findByIdForUpdate(20L);
        order.verify(entityManager).refresh(account, LockModeType.PESSIMISTIC_WRITE);
        order.verify(sessionRevocationService).revokeAfterAccountDisabled(account);
        order.verify(userRepository).saveAndFlush(account);
        order.verify(employeeRepository).saveAndFlush(employee);
        assertFalse(employee.isActive()); assertTrue(account.isActive());
        assertEquals(version, account.getTokenVersion());
        verifyNoMoreInteractions(sessionRevocationService);
        verifyNoInteractions(employeeNotificationService);
    }
    @Test void shouldSkipInactiveProfile() {
        employee.setActive(false); mockOwnedEmployee(); deactivate();
        verifyNoInteractions(appointmentRepository, sessionRevocationService, entityManager);
        verify(employeeRepository, never()).saveAndFlush(any());
    }
    @Test void shouldDeactivateWithoutLinkedAccount() {
        mockOwnedEmployee(); noAppointments();
        when(employeeRepository.saveAndFlush(employee)).thenReturn(employee);
        deactivate(); assertFalse(employee.isActive());
        verifyNoInteractions(sessionRevocationService, entityManager);
        verify(userRepository, never()).saveAndFlush(any());
    }
    @Test void shouldPreserveSessionsWhenAppointmentsBlock() {
        mockOwnedEmployee();
        when(appointmentRepository.findActiveFutureAppointments(eq(EMPLOYEE_ID),
            any(LocalDateTime.class), anyList(), eq(AppointmentStatus.IN_PROGRESS)))
            .thenReturn(List.of(new Appointment()));
        assertThrows(ConflictException.class, this::deactivate);
        assertTrue(employee.isActive()); verifyNoInteractions(sessionRevocationService, entityManager);
        verify(employeeRepository, never()).saveAndFlush(any());
    }
    @Test void shouldRejectForeignEmployee() {
        when(userRepository.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(employeeRepository.findOwnedEmployeeForUpdate(EMPLOYEE_ID, OWNER_ID)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, this::deactivate);
        verifyNoInteractions(sessionRevocationService, appointmentRepository);
    }
    @Test void shouldRejectWrongLinkedRole() {
        mockOwnedEmployee(); noAppointments(); User account = linkedAccount();
        account.setRole("CUSTOMER");
        assertThrows(ConflictException.class, this::deactivate);
        assertTrue(employee.isActive()); verifyNoInteractions(sessionRevocationService);
        verify(employeeRepository, never()).saveAndFlush(any());
    }
    @Test void shouldPropagateRevocationFailure() {
        mockOwnedEmployee(); noAppointments(); User account = linkedAccount();
        var failure = new IllegalStateException("revocation failed");
        doThrow(failure).when(sessionRevocationService).revokeAfterAccountDisabled(account);
        assertSame(failure, assertThrows(IllegalStateException.class, this::deactivate));
        assertTrue(employee.isActive());
        verify(employeeRepository, never()).saveAndFlush(any());
        verify(userRepository, never()).saveAndFlush(any());
    }
}
