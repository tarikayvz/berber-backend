package com.berberapp.service;

import java.util.Optional;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.exception.*;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeAccountActivationServiceTest {
    private static final String EMAIL = "owner@example.com";
    @Mock EmployeeRepository employees;
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    @Mock EntityManager em;
    @Mock SessionRevocationService sessions;
    @Mock User owner;
    @Mock User account;
    @Mock Employee employee;
    @Mock BarberShop shop;
    private EmployeeAccountService service;

    @BeforeEach void setup() {
        service = new EmployeeAccountService(employees, users, encoder, em, sessions);
    }
    private void ownerReady() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(owner.isActive()).thenReturn(true);
        when(owner.getRole()).thenReturn("BARBER_OWNER");
        when(owner.getId()).thenReturn(1L);
    }
    private void employeeReady() {
        ownerReady();
        when(employees.findOwnedEmployeeForUpdate(10L, 1L)).thenReturn(Optional.of(employee));
    }
    private void activeEmployeeReady() {
        employeeReady();
        when(employee.isActive()).thenReturn(true);
    }
    private void accountReady() {
        activeEmployeeReady();
        when(employee.getUser()).thenReturn(account);
        when(account.getRole()).thenReturn("EMPLOYEE");
        when(account.getId()).thenReturn(2L);
        when(users.findByIdForUpdate(2L)).thenReturn(Optional.of(account));
    }
    private void activate() { service.activateAccount(10L, EMAIL); }
    private void responseReady() { when(employee.getBarberShop()).thenReturn(shop); }
    private void unchanged() {
        verify(account, never()).setActive(anyBoolean());
        verify(account, never()).incrementTokenVersion();
        verify(users, never()).saveAndFlush(any());
        verifyNoInteractions(sessions);
    }
    @Test void shouldActivateAndRevoke() {
        accountReady(); responseReady();
        java.util.concurrent.atomic.AtomicBoolean active = new java.util.concurrent.atomic.AtomicBoolean(false);
        when(account.isActive()).thenAnswer(invocation -> active.get());
        doAnswer(invocation -> { active.set(invocation.getArgument(0)); return null; })
                .when(account).setActive(anyBoolean());
        when(account.isPasswordChangeRequired()).thenReturn(true);
        var response = service.activateAccount(10L, EMAIL);
        assertTrue(response.isAccountActive());
        assertTrue(response.isEmployeeActive());
        assertTrue(response.isLoginAllowed());
        assertTrue(response.isPasswordChangeRequired());
        InOrder order = inOrder(employees, users, em, account, sessions);
        order.verify(employees).findOwnedEmployeeForUpdate(10L, 1L);
        order.verify(users).findByIdForUpdate(2L);
        order.verify(em).refresh(account, LockModeType.PESSIMISTIC_WRITE);
        order.verify(sessions).revokeBeforeAccountActivation(account);
        order.verify(account).setActive(true);
        order.verify(users).saveAndFlush(account);
        verifyNoMoreInteractions(sessions);
        verify(account, never()).incrementTokenVersion();
        verify(employee, never()).setActive(anyBoolean());
        verify(owner, never()).setActive(anyBoolean());
        verify(owner, never()).incrementTokenVersion();
        verify(account, never()).setPassword(anyString());
        verify(account, never()).setPasswordChangeRequired(anyBoolean());
    }
    @Test void shouldSkipAlreadyActiveAccount() {
        accountReady(); responseReady();
        when(account.isActive()).thenReturn(true);
        activate(); unchanged();
    }
    @Test void shouldRejectUnknownOwner() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.empty());
        assertThrows(UnauthorizedException.class, this::activate); unchanged();
    }
    @Test void shouldRejectInactiveOwner() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        assertThrows(ForbiddenException.class, this::activate); unchanged();
    }
    @Test void shouldRejectWrongRole() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(owner.isActive()).thenReturn(true);
        when(owner.getRole()).thenReturn("CUSTOMER");
        assertThrows(ForbiddenException.class, this::activate); unchanged();
    }
    @Test void shouldRejectForeignEmployee() {
        ownerReady();
        when(employees.findOwnedEmployeeForUpdate(10L, 1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, this::activate); unchanged();
    }
    @Test void shouldRejectMissingAccount() {
        activeEmployeeReady();
        assertThrows(ResourceNotFoundException.class, this::activate); unchanged();
    }
    @Test void shouldRejectWrongAccountRole() {
        activeEmployeeReady(); when(employee.getUser()).thenReturn(account);
        when(account.getRole()).thenReturn("CUSTOMER");
        assertThrows(ConflictException.class, this::activate); unchanged();
    }
    @Test void shouldPropagateRevocationFailure() {
        accountReady();
        var failure = new IllegalStateException("revocation failed");
        doThrow(failure).when(sessions).revokeBeforeAccountActivation(account);
        assertSame(failure, assertThrows(IllegalStateException.class, this::activate));
        verify(users, never()).saveAndFlush(any());
        verify(account, never()).setActive(anyBoolean());
    }
    @Test void shouldRejectInactiveEmployee() {
        employeeReady();
        assertThrows(ConflictException.class, this::activate);
        unchanged();
        verify(users, never()).findByIdForUpdate(anyLong());
    }
    @Test void shouldRejectMissingLockedAccount() {
        activeEmployeeReady();
        when(employee.getUser()).thenReturn(account);
        when(account.getRole()).thenReturn("EMPLOYEE");
        when(account.getId()).thenReturn(2L);
        when(users.findByIdForUpdate(2L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, this::activate);
        unchanged();
    }
    @Test void shouldRejectRoleChangedAfterLock() {
        accountReady();
        when(account.getRole()).thenReturn("EMPLOYEE", "CUSTOMER");
        assertThrows(ConflictException.class, this::activate);
        unchanged();
    }
}
