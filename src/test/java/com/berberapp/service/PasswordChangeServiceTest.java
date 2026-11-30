package com.berberapp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.berberapp.dto.ChangePasswordRequest;
import com.berberapp.entity.User;
import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class PasswordChangeServiceTest {
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;
    @Mock SessionRevocationService sessions;
    @Mock User user;
    private PasswordChangeService service;
    private static final String OLD = "OldPassword123!", NEW = "NewPassword456!", HASH = "oldHash";
    @BeforeEach void setup() { service = new PasswordChangeService(users, encoder, sessions); }
    private void locked() { when(users.findByIdForUpdate(1L)).thenReturn(Optional.of(user)); }
    private void active() { locked(); when(user.isActive()).thenReturn(true); }
    private void ready(String role) { active(); when(user.getTokenVersion()).thenReturn(3L); when(user.getRole()).thenReturn(role); }
    private void passwordReady(String role) { ready(role); when(user.getPassword()).thenReturn(HASH); when(encoder.matches(OLD,HASH)).thenReturn(true); }
    private void successReady(String role) { passwordReady(role); when(encoder.encode(NEW)).thenReturn("newHash"); }
    private void change() { service.changePassword(1L,3L,new ChangePasswordRequest(OLD,NEW)); }
    private void invalid(String code, ChangePasswordRequest request) {
        assertEquals(code, assertThrows(BadRequestException.class, () -> service.changePassword(1L,3L,request)).getCode());
        verifyNoInteractions(users,encoder,sessions);
    }
    private void noMutation() { verify(user,never()).setPassword(anyString()); verify(encoder,never()).encode(any()); verifyNoInteractions(sessions); }
    @Test void shouldChangePasswordForCUSTOMER() {
        successReady("CUSTOMER");
        assertEquals("Sifre basariyla degistirildi",service.changePassword(1L,3L,new ChangePasswordRequest(OLD,NEW)).getMessage());
        InOrder order = inOrder(users,user,encoder,sessions);
        order.verify(users).findByIdForUpdate(1L);
        order.verify(encoder).matches(OLD,HASH);
        order.verify(encoder).matches(NEW,HASH);
        order.verify(encoder).encode(NEW);
        order.verify(user).setPassword("newHash");
        order.verify(sessions).revokeAfterPasswordChange(user);
        verify(user,never()).incrementTokenVersion();
    }
    @Test void shouldChangePasswordForADMIN() {
        successReady("ADMIN");
        assertEquals("Sifre basariyla degistirildi",service.changePassword(1L,3L,new ChangePasswordRequest(OLD,NEW)).getMessage());
        InOrder order = inOrder(users,user,encoder,sessions);
        order.verify(users).findByIdForUpdate(1L);
        order.verify(encoder).matches(OLD,HASH);
        order.verify(encoder).matches(NEW,HASH);
        order.verify(encoder).encode(NEW);
        order.verify(user).setPassword("newHash");
        order.verify(sessions).revokeAfterPasswordChange(user);
        verify(user,never()).incrementTokenVersion();
    }
    @Test void shouldChangePasswordForBARBEROWNER() {
        successReady("BARBER_OWNER");
        assertEquals("Sifre basariyla degistirildi",service.changePassword(1L,3L,new ChangePasswordRequest(OLD,NEW)).getMessage());
        InOrder order = inOrder(users,user,encoder,sessions);
        order.verify(users).findByIdForUpdate(1L);
        order.verify(encoder).matches(OLD,HASH);
        order.verify(encoder).matches(NEW,HASH);
        order.verify(encoder).encode(NEW);
        order.verify(user).setPassword("newHash");
        order.verify(sessions).revokeAfterPasswordChange(user);
        verify(user,never()).incrementTokenVersion();
    }
    @Test void shouldRejectNullRequest() {
        invalid("INVALID_REQUEST",null);
    }
    @Test void shouldRejectNullCurrent() {
        invalid("CURRENT_PASSWORD_REQUIRED",new ChangePasswordRequest(null,NEW));
    }
    @Test void shouldRejectBlankCurrent() {
        invalid("CURRENT_PASSWORD_REQUIRED",new ChangePasswordRequest("  ",NEW));
    }
    @Test void shouldRejectNullNew() {
        invalid("NEW_PASSWORD_REQUIRED",new ChangePasswordRequest(OLD,null));
    }
    @Test void shouldRejectBlankNew() {
        invalid("NEW_PASSWORD_REQUIRED",new ChangePasswordRequest(OLD," "));
    }
    @Test void shouldRejectShortNew() {
        invalid("PASSWORD_TOO_SHORT",new ChangePasswordRequest(OLD,"1234567"));
    }
    @Test void shouldRejectLongCurrent() {
        invalid("PASSWORD_TOO_LONG",new ChangePasswordRequest("a".repeat(73),NEW));
    }
    @Test void shouldRejectLongNew() {
        invalid("PASSWORD_TOO_LONG",new ChangePasswordRequest(OLD,"a".repeat(73)));
    }
    @Test void shouldRejectUnicodeCurrent() {
        invalid("PASSWORD_TOO_LONG",new ChangePasswordRequest("ş".repeat(37),NEW));
    }
    @Test void shouldRejectUnicodeNew() {
        invalid("PASSWORD_TOO_LONG",new ChangePasswordRequest(OLD,"ş".repeat(37)));
    }
    @Test void shouldRejectNullUser() {
        assertEquals("INVALID_ACCESS_TOKEN",assertThrows(UnauthorizedException.class,()->service.changePassword(null,3L,new ChangePasswordRequest(OLD,NEW))).getCode()); verifyNoInteractions(users,encoder,sessions);
    }
    @Test void shouldRejectMissingUser() {
        when(users.findByIdForUpdate(1L)).thenReturn(Optional.empty());
        assertEquals("INVALID_ACCESS_TOKEN",assertThrows(UnauthorizedException.class,this::change).getCode()); noMutation();
    }
    @Test void shouldRejectInactiveUser() {
        locked();
        assertEquals("INVALID_ACCESS_TOKEN",assertThrows(UnauthorizedException.class,this::change).getCode()); noMutation();
    }
    @Test void shouldRejectStaleVersion() {
        active(); when(user.getTokenVersion()).thenReturn(4L);
        assertEquals("INVALID_ACCESS_TOKEN",assertThrows(UnauthorizedException.class,this::change).getCode()); noMutation();
    }
    @Test void shouldRejectEmployee() {
        ready("EMPLOYEE");
        assertEquals("EMPLOYEE_PASSWORD_CHANGE_REQUIRED",assertThrows(BadRequestException.class,this::change).getCode()); noMutation();
    }
    @Test void shouldRejectWrongPassword() {
        ready("CUSTOMER"); when(user.getPassword()).thenReturn(HASH);
        assertEquals("INVALID_CURRENT_PASSWORD",assertThrows(BadRequestException.class,this::change).getCode()); noMutation();
    }
    @Test void shouldRejectSamePassword() {
        passwordReady("CUSTOMER"); when(encoder.matches(NEW,HASH)).thenReturn(true);
        assertEquals("SAME_PASSWORD",assertThrows(BadRequestException.class,this::change).getCode()); noMutation();
    }
    @Test void shouldAcceptExactly72Bytes() {
        passwordReady("CUSTOMER"); String boundary="ş".repeat(36); when(encoder.encode(boundary)).thenReturn("newHash"); service.changePassword(1L,3L,new ChangePasswordRequest(OLD,boundary)); verify(sessions).revokeAfterPasswordChange(user);
    }
    @Test void shouldPropagateRevocationFailure() {
        successReady("CUSTOMER"); doThrow(new IllegalStateException("failure")).when(sessions).revokeAfterPasswordChange(user); assertThrows(IllegalStateException.class,this::change);
    }
}
