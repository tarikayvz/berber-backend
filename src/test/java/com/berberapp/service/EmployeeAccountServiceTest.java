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
import com.berberapp.dto.EmployeeChangePasswordRequest;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;
import com.berberapp.exception.*;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeAccountServiceTest {
    private static final String EMAIL = "employee@example.com";
    private static final String OLD = "OldPassword123!";
    private static final String NEW = "NewPassword456!";
    private static final long VERSION = 3L;
    @Mock EmployeeRepository employees;
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    @Mock EntityManager em;
    @Mock SessionRevocationService sessions;
    @Mock User account;
    @Mock Employee employee;
    private EmployeeAccountService service;

    @BeforeEach void setup() {
        service = new EmployeeAccountService(employees, users, encoder, em, sessions);
    }
    private EmployeeChangePasswordRequest request(String old, String next, String confirm) {
        EmployeeChangePasswordRequest r = new EmployeeChangePasswordRequest();
        r.setCurrentPassword(old); r.setNewPassword(next); r.setConfirmPassword(confirm);
        return r;
    }
    private void prepare() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(account));
        when(account.isActive()).thenReturn(true);
        when(account.getRole()).thenReturn("EMPLOYEE");
        when(account.getId()).thenReturn(1L);
        when(employees.findByUserIdForUpdate(1L)).thenReturn(Optional.of(employee));
        when(employee.isActive()).thenReturn(true);
        when(employee.getUser()).thenReturn(account);
        when(users.findByIdForUpdate(1L)).thenReturn(Optional.of(account));
        when(account.getTokenVersion()).thenReturn(VERSION);
    }
    private void validPassword() {
        when(account.getPassword()).thenReturn("old-hash");
        when(encoder.matches(OLD, "old-hash")).thenReturn(true);
        when(encoder.encode(NEW)).thenReturn("new-hash");
    }
    private void change(String old, String next, String confirm) {
        service.changePassword(request(old,next,confirm), EMAIL, VERSION);
    }
    private void unchanged() {
        verify(account, never()).setPassword(anyString());
        verify(account, never()).setPasswordChangeRequired(anyBoolean());
        verify(account, never()).incrementTokenVersion();
        verify(users, never()).saveAndFlush(any());
        verifyNoInteractions(sessions);
    }
    @Test void shouldChangePasswordAndRevokeSessions() {
        prepare(); validPassword(); change(OLD,NEW,NEW);
        InOrder order = inOrder(employees,users,em,account,encoder,sessions);
        order.verify(employees).findByUserIdForUpdate(1L);
        order.verify(users).findByIdForUpdate(1L);
        order.verify(em).refresh(account,LockModeType.PESSIMISTIC_WRITE);
        order.verify(account).getTokenVersion();
        order.verify(encoder).matches(OLD,"old-hash");
        order.verify(account).setPassword("new-hash");
        order.verify(account).setPasswordChangeRequired(false);
        order.verify(sessions).revokeAfterPasswordChange(account);
        order.verify(users).saveAndFlush(account);
        verify(sessions,times(1)).revokeAfterPasswordChange(account);
        verify(account,never()).incrementTokenVersion();
    }
    @Test void shouldRejectStaleVersion() {
        prepare();
        assertThrows(UnauthorizedException.class, () -> service.changePassword(request(OLD,NEW,NEW),EMAIL,VERSION-1));
        unchanged(); verifyNoInteractions(encoder);
    }
    @Test void shouldRejectWrongPassword() {
        prepare(); when(account.getPassword()).thenReturn("old-hash");
        assertThrows(BadRequestException.class, () -> change("wrong",NEW,NEW)); unchanged();
    }
    @Test void shouldRejectUnchangedPassword() {
        prepare(); when(account.getPassword()).thenReturn("old-hash");
        when(encoder.matches(OLD,"old-hash")).thenReturn(true);
        assertThrows(BadRequestException.class, () -> change(OLD,OLD,OLD)); unchanged();
    }
    @Test void shouldRejectMismatch() {
        prepare(); assertThrows(BadRequestException.class, () -> change(OLD,NEW,"different")); unchanged(); verifyNoInteractions(encoder);
    }
    @Test void shouldRejectShortPassword() {
        prepare(); assertThrows(BadRequestException.class, () -> change(OLD,"123","123")); unchanged();
    }
    @Test void shouldRejectUnicodeOver72Bytes() {
        prepare(); String next = "ş".repeat(37);
        assertThrows(BadRequestException.class, () -> change(OLD,next,next)); unchanged();
    }
    @Test void shouldRejectBlankCurrentPassword() {
        prepare(); assertThrows(BadRequestException.class, () -> change("",NEW,NEW)); unchanged();
    }
    @Test void shouldRejectNullRequest() {
        assertThrows(BadRequestException.class, () -> service.changePassword(null,EMAIL,VERSION));
        verifyNoInteractions(users,employees,encoder,em,sessions);
    }
    @Test void shouldPropagateRevocationFailure() {
        prepare(); validPassword();
        doThrow(new IllegalStateException("failure")).when(sessions).revokeAfterPasswordChange(account);
        assertThrows(IllegalStateException.class, () -> change(OLD,NEW,NEW));
        verify(users,never()).saveAndFlush(any());
        verify(account,never()).incrementTokenVersion();
    }
}
