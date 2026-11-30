package com.berberapp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import java.time.*;
import java.util.List;
import com.berberapp.entity.User;
import com.berberapp.entity.RefreshToken;
import com.berberapp.enums.RefreshTokenRevocationReason;
import com.berberapp.repository.RefreshTokenRepository;

@ExtendWith(MockitoExtension.class)
class SessionRevocationServiceTest {
    @Mock RefreshTokenRepository tokens;
    @Mock User user;
    @Mock RefreshToken first;
    @Mock RefreshToken second;
    private static final Instant NOW = Instant.parse("2026-11-27T10:00:00.123456789Z");
    private static final Instant EXPECTED = Instant.parse("2026-11-27T10:00:00.123456Z");
    private SessionRevocationService service;
    @BeforeEach void setup() { service = new SessionRevocationService(tokens,Clock.fixed(NOW,ZoneOffset.UTC)); }
    private void prepare(List<RefreshToken> list) { when(user.getId()).thenReturn(1L); when(tokens.findUnrevokedUserTokensForUpdate(1L)).thenReturn(list); }
    @Test void shouldRevokeAfterPasswordChange() {
        prepare(List.of(first,second)); service.revokeAfterPasswordChange(user);
        InOrder order = inOrder(user,tokens,first,second);
        order.verify(user).incrementTokenVersion();
        order.verify(tokens).findUnrevokedUserTokensForUpdate(1L);
        order.verify(first).revoke(RefreshTokenRevocationReason.PASSWORD_CHANGED,EXPECTED);
        order.verify(second).revoke(RefreshTokenRevocationReason.PASSWORD_CHANGED,EXPECTED);
        order.verify(tokens).flush(); verify(user,times(1)).incrementTokenVersion();
    }
    @Test void shouldRevokeAfterAccountDisabled() {
        prepare(List.of(first,second)); service.revokeAfterAccountDisabled(user);
        InOrder order = inOrder(user,tokens,first,second);
        order.verify(user).incrementTokenVersion();
        order.verify(tokens).findUnrevokedUserTokensForUpdate(1L);
        order.verify(first).revoke(RefreshTokenRevocationReason.ACCOUNT_DISABLED,EXPECTED);
        order.verify(second).revoke(RefreshTokenRevocationReason.ACCOUNT_DISABLED,EXPECTED);
        order.verify(tokens).flush(); verify(user,times(1)).incrementTokenVersion();
    }
    @Test void shouldRevokeByAdmin() {
        prepare(List.of(first,second)); service.revokeByAdmin(user);
        InOrder order = inOrder(user,tokens,first,second);
        order.verify(user).incrementTokenVersion();
        order.verify(tokens).findUnrevokedUserTokensForUpdate(1L);
        order.verify(first).revoke(RefreshTokenRevocationReason.ADMIN_REVOKED,EXPECTED);
        order.verify(second).revoke(RefreshTokenRevocationReason.ADMIN_REVOKED,EXPECTED);
        order.verify(tokens).flush(); verify(user,times(1)).incrementTokenVersion();
    }
    @Test void shouldIncrementVersionWithoutTokens() {
        prepare(List.of()); service.revokeAfterPasswordChange(user); verify(user).incrementTokenVersion(); verify(tokens).flush();
    }
    @Test void shouldPreserveRevokedToken() {
        prepare(List.of(first,second)); when(first.isRevoked()).thenReturn(true); service.revokeAfterPasswordChange(user); verify(first,never()).revoke(any(),any()); verify(second).revoke(RefreshTokenRevocationReason.PASSWORD_CHANGED,EXPECTED); verify(tokens).flush();
    }
    @Test void shouldRejectNullUser() {
        assertThrows(NullPointerException.class,()->service.revokeAfterPasswordChange(null)); verifyNoInteractions(tokens);
    }
    @Test void shouldRejectMissingId() {
        when(user.getId()).thenReturn(null);
        assertThrows(NullPointerException.class,()->service.revokeAfterPasswordChange(user)); verify(user,never()).incrementTokenVersion(); verifyNoInteractions(tokens);
    }
    @Test void shouldPropagateFlushFailure() {
        prepare(List.of(first)); doThrow(new IllegalStateException("failure")).when(tokens).flush(); assertThrows(IllegalStateException.class,()->service.revokeAfterPasswordChange(user));
    }
    @Test
    void shouldRevokeBeforeAccountActivation() {
        prepare(List.of(first, second));

        service.revokeBeforeAccountActivation(user);

        InOrder order = inOrder(user, tokens, first, second);
        order.verify(user).incrementTokenVersion();
        order.verify(tokens).findUnrevokedUserTokensForUpdate(1L);
        order.verify(first).revoke(RefreshTokenRevocationReason.ACCOUNT_DISABLED, EXPECTED);
        order.verify(second).revoke(RefreshTokenRevocationReason.ACCOUNT_DISABLED, EXPECTED);
        order.verify(tokens).flush();
        verify(user, times(1)).incrementTokenVersion();
    }

    @Test
    void shouldPreserveRevokedTokenBeforeActivation() {
        prepare(List.of(first, second));
        when(first.isRevoked()).thenReturn(true);

        service.revokeBeforeAccountActivation(user);

        verify(first, never()).revoke(any(), any());
        verify(second).revoke(RefreshTokenRevocationReason.ACCOUNT_DISABLED, EXPECTED);
        verify(user, times(1)).incrementTokenVersion();
        verify(tokens).flush();
    }

    @Test
    void shouldIncrementVersionBeforeActivationWithoutTokens() {
        prepare(List.of());

        service.revokeBeforeAccountActivation(user);

        verify(user, times(1)).incrementTokenVersion();
        verify(tokens).findUnrevokedUserTokensForUpdate(1L);
        verify(tokens).flush();
        verifyNoInteractions(first, second);
    }

    @Test
    void shouldPropagateFlushFailureBeforeActivation() {
        prepare(List.of(first));
        IllegalStateException failure = new IllegalStateException("failure");
        doThrow(failure).when(tokens).flush();

        assertSame(failure, assertThrows(IllegalStateException.class,
                () -> service.revokeBeforeAccountActivation(user)));

        verify(user, times(1)).incrementTokenVersion();
        verify(first).revoke(RefreshTokenRevocationReason.ACCOUNT_DISABLED, EXPECTED);
        verify(tokens).flush();
    }
}
