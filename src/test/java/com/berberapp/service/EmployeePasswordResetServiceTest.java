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
import com.berberapp.dto.EmployeeAccountResetPasswordRequest;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.exception.*;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeePasswordResetServiceTest {
    private static final String EMAIL = "owner@example.com";
    private static final String TEMP = "ResetTemp789!";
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
    private void accountReady() {
        employeeReady();
        when(employee.getUser()).thenReturn(account);
        when(account.getRole()).thenReturn("EMPLOYEE");
        when(account.getId()).thenReturn(2L);
        when(users.findByIdForUpdate(2L)).thenReturn(Optional.of(account));
    }
    private EmployeeAccountResetPasswordRequest request(String password) {
        var request = new EmployeeAccountResetPasswordRequest();
        request.setTemporaryPassword(password);
        return request;
    }
    private void unchanged() {
        verify(account, never()).setPassword(anyString());
        verify(account, never()).setPasswordChangeRequired(anyBoolean());
        verify(account, never()).incrementTokenVersion();
        verify(users, never()).saveAndFlush(any());
        verifyNoInteractions(sessions);
    }
    private void reset(String password) {
        service.resetPassword(10L, request(password), EMAIL);
    }
    private void success(String password) {
        accountReady();
        when(account.getPassword()).thenReturn("old-hash");
        when(encoder.encode(password)).thenReturn("new-hash");
        when(users.saveAndFlush(account)).thenReturn(account);
        when(employee.getBarberShop()).thenReturn(shop);
        when(employee.getId()).thenReturn(10L);
        when(account.isPasswordChangeRequired()).thenReturn(true);
        var response = service.resetPassword(10L, request(password), EMAIL);
        assertEquals(10L, response.getEmployeeId());
        assertEquals(2L, response.getUserId());
        assertTrue(response.isPasswordChangeRequired());
        InOrder order = inOrder(employees, users, em, account, encoder, sessions);
        order.verify(employees).findOwnedEmployeeForUpdate(10L, 1L);
        order.verify(users).findByIdForUpdate(2L);
        order.verify(em).refresh(account, LockModeType.PESSIMISTIC_WRITE);
        order.verify(encoder).matches(password, "old-hash");
        order.verify(encoder).encode(password);
        order.verify(account).setPassword("new-hash");
        order.verify(account).setPasswordChangeRequired(true);
        order.verify(sessions).revokeAfterPasswordChange(account);
        order.verify(users).saveAndFlush(account);
        verify(sessions, times(1)).revokeAfterPasswordChange(account);
        verifyNoMoreInteractions(sessions);
        verify(account, never()).incrementTokenVersion();
        verify(owner, never()).incrementTokenVersion();
        verify(owner, never()).setPassword(anyString());
        verify(owner, never()).setPasswordChangeRequired(anyBoolean());
    }
    @Test void shouldResetAndRevokeOnlyTargetSessions() { success(TEMP); }
    @Test void shouldAcceptExactly72Bytes() { success("A".repeat(72)); }
    @Test void shouldRejectNullRequest() {
        assertThrows(BadRequestException.class, () -> service.resetPassword(10L, null, EMAIL));
        verifyNoInteractions(users, employees, encoder, em, sessions);
    }
    @Test void shouldRejectUnknownOwner() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.empty());
        assertThrows(UnauthorizedException.class, () -> reset(TEMP));
        unchanged(); verifyNoInteractions(employees, encoder, em);
    }
    @Test void shouldRejectInactiveOwner() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        assertThrows(ForbiddenException.class, () -> reset(TEMP));
        unchanged(); verifyNoInteractions(employees, encoder, em);
    }
    @Test void shouldRejectWrongRole() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(owner));
        when(owner.isActive()).thenReturn(true);
        when(owner.getRole()).thenReturn("CUSTOMER");
        assertThrows(ForbiddenException.class, () -> reset(TEMP));
        unchanged(); verifyNoInteractions(employees, encoder, em);
    }
    @Test void shouldRejectUnownedEmployee() {
        ownerReady();
        when(employees.findOwnedEmployeeForUpdate(10L, 1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> reset(TEMP));
        unchanged(); verifyNoInteractions(encoder, em);
    }
    @Test void shouldRejectMissingAccount() {
        employeeReady();
        assertThrows(ResourceNotFoundException.class, () -> reset(TEMP));
        unchanged(); verifyNoInteractions(encoder, em);
    }
    @Test void shouldRejectWrongAccountRole() {
        employeeReady();
        when(employee.getUser()).thenReturn(account);
        when(account.getRole()).thenReturn("CUSTOMER");
        assertThrows(ConflictException.class, () -> reset(TEMP));
        unchanged(); verifyNoInteractions(encoder, em);
    }
    @Test void shouldRejectSamePassword() {
        accountReady();
        when(account.getPassword()).thenReturn("old-hash");
        when(encoder.matches(TEMP, "old-hash")).thenReturn(true);
        assertThrows(BadRequestException.class, () -> reset(TEMP));
        unchanged(); verify(encoder, never()).encode(anyString());
    }
    @Test void shouldRejectShortPassword() {
        accountReady(); assertThrows(BadRequestException.class, () -> reset("123"));
        unchanged(); verifyNoInteractions(encoder);
    }
    @Test void shouldRejectBlankPassword() {
        accountReady(); assertThrows(BadRequestException.class, () -> reset(" "));
        unchanged(); verifyNoInteractions(encoder);
    }
    @Test void shouldRejectUnicodeOver72Bytes() {
        accountReady(); assertThrows(BadRequestException.class, () -> reset("ü".repeat(37)));
        unchanged(); verifyNoInteractions(encoder);
    }
    @Test void shouldPropagateRevocationFailure() {
        accountReady();
        when(account.getPassword()).thenReturn("old-hash");
        when(encoder.encode(TEMP)).thenReturn("new-hash");
        var failure = new IllegalStateException("revocation failed");
        doThrow(failure).when(sessions).revokeAfterPasswordChange(account);
        assertSame(failure, assertThrows(IllegalStateException.class, () -> reset(TEMP)));
        verify(users, never()).saveAndFlush(any());
        verify(account, never()).incrementTokenVersion();
    }
}
