
package com.berberapp.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.userdetails
        .UsernameNotFoundException;

import com.berberapp.config.RefreshTokenProperties;

import com.berberapp.entity.RefreshToken;
import com.berberapp.entity.User;

import com.berberapp.enums.RefreshTokenRevocationReason;

import com.berberapp.exception.UnauthorizedException;

import com.berberapp.repository.RefreshTokenRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.security.CustomUserDetailsService;
import com.berberapp.security.JwtService;
import com.berberapp.security.RefreshTokenGenerator;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenLogoutTransactionServiceTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long USER_ID = 1L;

    private static final String EMAIL =
            "logout@example.com";

    private static final String TOKEN_HASH =
            "a".repeat(64);

    private static final UUID FAMILY_ID =
            UUID.randomUUID();

    private static final long TOKEN_VERSION = 3L;

    private static final Instant NOW =
            Instant.parse("2026-11-27T10:00:00Z");

    // ==========================================
    // MOCKS
    // ==========================================

    @Mock
    private RefreshTokenRepository
            refreshTokenRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private RefreshTokenGenerator tokenGenerator;

    @Mock
    private RefreshTokenProperties properties;

    @Mock
    private CustomUserDetailsService
            customUserDetailsService;

    @Mock
    private JwtService jwtService;

    @Mock
    private User user;

    @Mock
    private RefreshToken token;

    private RefreshTokenTransactionService service;

    @BeforeEach
    void setUp() {

        Clock clock = Clock.fixed(
            NOW,
            ZoneOffset.UTC
        );

        service = new RefreshTokenTransactionService(
            refreshTokenRepository,
            userRepository,
            tokenGenerator,
            properties,
            customUserDetailsService,
            jwtService,
            clock,
            900000L
        );
    }

    // ==========================================
    // LOGOUT TESTS
    // ==========================================

    @Test
    void shouldRevokeTokenFamily() {

        prepareLogout();

        when(token.getFamilyId())
                .thenReturn(FAMILY_ID);

        RefreshToken previousToken =
                mock(RefreshToken.class);

        when(refreshTokenRepository
                .findFamilyForUpdate(FAMILY_ID))
                .thenReturn(List.of(
                    previousToken,
                    token
                ));

        service.logout(TOKEN_HASH);

        verify(previousToken).revoke(
            RefreshTokenRevocationReason.LOGOUT,
            NOW
        );

        verify(token).revoke(
            RefreshTokenRevocationReason.LOGOUT,
            NOW
        );

        verify(refreshTokenRepository).flush();

        verify(user, never())
                .incrementTokenVersion();
    }

    @Test
    void shouldIgnoreUnknownToken() {

        when(refreshTokenRepository
                .findUserIdByTokenHash(TOKEN_HASH))
                .thenReturn(Optional.empty());

        service.logout(TOKEN_HASH);

        verifyNoInteractions(userRepository);

        verify(refreshTokenRepository, never())
                .flush();
    }

    @Test
    void shouldIgnoreMissingUser() {

        when(refreshTokenRepository
                .findUserIdByTokenHash(TOKEN_HASH))
                .thenReturn(Optional.of(USER_ID));

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        service.logout(TOKEN_HASH);

        verify(refreshTokenRepository, never())
                .findByTokenHashForUpdate(TOKEN_HASH);

        verify(refreshTokenRepository, never())
                .flush();
    }

    @Test
    void shouldIgnoreMissingTokenAfterUserLock() {

        when(refreshTokenRepository
                .findUserIdByTokenHash(TOKEN_HASH))
                .thenReturn(Optional.of(USER_ID));

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(refreshTokenRepository
                .findByTokenHashForUpdate(TOKEN_HASH))
                .thenReturn(Optional.empty());

        service.logout(TOKEN_HASH);

        verify(refreshTokenRepository, never())
                .flush();
    }

    @Test
    void shouldIgnoreTokenOwnedByAnotherUser() {

        User anotherUser = mock(User.class);

        when(refreshTokenRepository
                .findUserIdByTokenHash(TOKEN_HASH))
                .thenReturn(Optional.of(USER_ID));

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(refreshTokenRepository
                .findByTokenHashForUpdate(TOKEN_HASH))
                .thenReturn(Optional.of(token));

        when(user.getId()).thenReturn(USER_ID);

        when(anotherUser.getId()).thenReturn(2L);

        when(token.getUser()).thenReturn(anotherUser);

        service.logout(TOKEN_HASH);

        verify(refreshTokenRepository, never())
                .findFamilyForUpdate(any(UUID.class));

        verify(refreshTokenRepository, never())
                .flush();
    }

    @Test
    void shouldIgnoreAlreadyRevokedToken() {

        prepareLogout();

        when(token.isRevoked()).thenReturn(true);

        service.logout(TOKEN_HASH);

        verify(refreshTokenRepository, never())
                .findFamilyForUpdate(any(UUID.class));

        verify(refreshTokenRepository, never())
                .flush();
    }

    @Test
    void shouldPreserveExistingRevocationReason() {

        prepareLogout();

        when(token.getFamilyId())
                .thenReturn(FAMILY_ID);

        RefreshToken revokedToken =
                mock(RefreshToken.class);

        when(revokedToken.isRevoked())
                .thenReturn(true);

        when(refreshTokenRepository
                .findFamilyForUpdate(FAMILY_ID))
                .thenReturn(List.of(
                    revokedToken,
                    token
                ));

        service.logout(TOKEN_HASH);

        verify(revokedToken, never())
                .revoke(
                    any(RefreshTokenRevocationReason.class),
                    any(Instant.class)
                );

        verify(token).revoke(
            RefreshTokenRevocationReason.LOGOUT,
            NOW
        );
    }

    @Test
    void shouldLockUserBeforeTokenAndFamily() {

        prepareLogout();

        when(token.getFamilyId())
                .thenReturn(FAMILY_ID);

        when(refreshTokenRepository
                .findFamilyForUpdate(FAMILY_ID))
                .thenReturn(List.of(token));

        service.logout(TOKEN_HASH);

        var order = inOrder(
            refreshTokenRepository,
            userRepository
        );

        order.verify(refreshTokenRepository)
                .findUserIdByTokenHash(TOKEN_HASH);

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(refreshTokenRepository)
                .findByTokenHashForUpdate(TOKEN_HASH);

        order.verify(refreshTokenRepository)
                .findFamilyForUpdate(FAMILY_ID);

        order.verify(refreshTokenRepository)
                .flush();
    }

    // ==========================================
    // LOGOUT ALL TESTS
    // ==========================================

    @Test
    void shouldRevokeAllUserTokens() {

        prepareLogoutAll();

        RefreshToken secondToken =
                mock(RefreshToken.class);

        when(refreshTokenRepository
                .findUnrevokedUserTokensForUpdate(USER_ID))
                .thenReturn(List.of(token, secondToken));

        service.logoutAll(USER_ID, TOKEN_VERSION);

        verify(user).incrementTokenVersion();

        verify(token).revoke(
            RefreshTokenRevocationReason.LOGOUT_ALL,
            NOW
        );

        verify(secondToken).revoke(
            RefreshTokenRevocationReason.LOGOUT_ALL,
            NOW
        );

        verify(refreshTokenRepository).flush();
    }

    @Test
    void shouldIncrementVersionWithoutRefreshTokens() {

        prepareLogoutAll();

        when(refreshTokenRepository
                .findUnrevokedUserTokensForUpdate(USER_ID))
                .thenReturn(List.of());

        service.logoutAll(USER_ID, TOKEN_VERSION);

        verify(user).incrementTokenVersion();

        verify(refreshTokenRepository).flush();
    }

    @Test
    void shouldRejectLogoutAllForMissingUser() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
            UnauthorizedException.class,
            () -> service.logoutAll(
                USER_ID,
                TOKEN_VERSION
            )
        );

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void shouldRejectLogoutAllForInactiveUser() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.isActive()).thenReturn(false);

        assertThrows(
            UnauthorizedException.class,
            () -> service.logoutAll(
                USER_ID,
                TOKEN_VERSION
            )
        );

        verify(user, never())
                .incrementTokenVersion();

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void shouldRejectLogoutAllForStaleVersion() {

        prepareActiveUser();

        when(user.getTokenVersion())
                .thenReturn(TOKEN_VERSION + 1);

        assertThrows(
            UnauthorizedException.class,
            () -> service.logoutAll(
                USER_ID,
                TOKEN_VERSION
            )
        );

        verify(user, never())
                .incrementTokenVersion();

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void shouldRejectUnavailableAccount() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.isActive()).thenReturn(true);

        when(user.getEmail()).thenReturn(EMAIL);

        when(customUserDetailsService
                .loadActiveUser(EMAIL))
                .thenThrow(new UsernameNotFoundException(
                    "Account unavailable"
                ));

        assertThrows(
            UnauthorizedException.class,
            () -> service.logoutAll(
                USER_ID,
                TOKEN_VERSION
            )
        );

        verify(user, never())
                .incrementTokenVersion();

        verifyNoInteractions(refreshTokenRepository);
    }

    @Test
    void shouldLockUserBeforeRevokingAllTokens() {

        prepareLogoutAll();

        when(refreshTokenRepository
                .findUnrevokedUserTokensForUpdate(USER_ID))
                .thenReturn(List.of(token));

        service.logoutAll(USER_ID, TOKEN_VERSION);

        var order = inOrder(
            userRepository,
            user,
            refreshTokenRepository,
            token
        );

        order.verify(userRepository)
                .findByIdForUpdate(USER_ID);

        order.verify(user)
                .getTokenVersion();

        order.verify(user)
                .incrementTokenVersion();

        order.verify(refreshTokenRepository)
                .findUnrevokedUserTokensForUpdate(USER_ID);

        order.verify(token).revoke(
            RefreshTokenRevocationReason.LOGOUT_ALL,
            NOW
        );

        order.verify(refreshTokenRepository)
                .flush();
    }

    @Test
    void shouldNotIssueNewTokensDuringLogoutAll() {

        prepareLogoutAll();

        when(refreshTokenRepository
                .findUnrevokedUserTokensForUpdate(USER_ID))
                .thenReturn(List.of(token));

        service.logoutAll(USER_ID, TOKEN_VERSION);

        verifyNoInteractions(
            tokenGenerator,
            jwtService
        );
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void prepareLogout() {

        when(refreshTokenRepository
                .findUserIdByTokenHash(TOKEN_HASH))
                .thenReturn(Optional.of(USER_ID));

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(refreshTokenRepository
                .findByTokenHashForUpdate(TOKEN_HASH))
                .thenReturn(Optional.of(token));

        when(user.getId()).thenReturn(USER_ID);

        when(token.getUser()).thenReturn(user);
    }

    private void prepareActiveUser() {

        when(userRepository.findByIdForUpdate(USER_ID))
                .thenReturn(Optional.of(user));

        when(user.isActive()).thenReturn(true);

        when(user.getId()).thenReturn(USER_ID);

        when(user.getEmail()).thenReturn(EMAIL);

        when(customUserDetailsService
                .loadActiveUser(EMAIL))
                .thenReturn(user);
    }

    private void prepareLogoutAll() {

        prepareActiveUser();

        when(user.getTokenVersion())
                .thenReturn(TOKEN_VERSION);
    }
}
