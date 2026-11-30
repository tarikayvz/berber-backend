
package com.berberapp.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.berberapp.dto.LogoutResponse;
import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.security.RefreshTokenGenerator;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RefreshTokenLogoutServiceTest {

    private static final String RAW_TOKEN =
            "A".repeat(43);

    private static final String TOKEN_HASH =
            "a".repeat(64);

    private static final Long USER_ID = 1L;

    private static final long TOKEN_VERSION = 3L;

    @Mock
    private RefreshTokenTransactionService
            transactionService;

    @Mock
    private RefreshTokenGenerator tokenGenerator;

    private RefreshTokenService service;

    @BeforeEach
    void setUp() {

        service = new RefreshTokenService(
            transactionService,
            tokenGenerator
        );
    }

    // ==========================================
    // LOGOUT TESTS
    // ==========================================

    @Test
    void shouldLogoutSuccessfully() {

        when(tokenGenerator.isValidTokenFormat(
                RAW_TOKEN)).thenReturn(true);

        when(tokenGenerator.hashToken(RAW_TOKEN))
                .thenReturn(TOKEN_HASH);

        LogoutResponse response =
                service.logout(RAW_TOKEN);

        assertNotNull(response);

        assertEquals(
            "Cikis basarili",
            response.getMessage()
        );

        verify(transactionService)
                .logout(TOKEN_HASH);
    }

    @Test
    void shouldHashTokenBeforeLogout() {

        when(tokenGenerator.isValidTokenFormat(
                RAW_TOKEN)).thenReturn(true);

        when(tokenGenerator.hashToken(RAW_TOKEN))
                .thenReturn(TOKEN_HASH);

        service.logout(RAW_TOKEN);

        var order = inOrder(
            tokenGenerator,
            transactionService
        );

        order.verify(tokenGenerator)
                .isValidTokenFormat(RAW_TOKEN);

        order.verify(tokenGenerator)
                .hashToken(RAW_TOKEN);

        order.verify(transactionService)
                .logout(TOKEN_HASH);

        verify(transactionService, never())
                .logout(RAW_TOKEN);
    }

    @Test
    void shouldRejectNullToken() {

        when(tokenGenerator.isValidTokenFormat(null))
                .thenReturn(false);

        assertThrows(
            BadRequestException.class,
            () -> service.logout(null)
        );

        verifyNoInteractions(transactionService);
    }

    @Test
    void shouldRejectBlankToken() {

        when(tokenGenerator.isValidTokenFormat(""))
                .thenReturn(false);

        assertThrows(
            BadRequestException.class,
            () -> service.logout("")
        );

        verifyNoInteractions(transactionService);
    }

    @Test
    void shouldRejectInvalidTokenFormat() {

        String invalidToken = "abc";

        when(tokenGenerator.isValidTokenFormat(
                invalidToken)).thenReturn(false);

        assertThrows(
            BadRequestException.class,
            () -> service.logout(invalidToken)
        );

        verify(tokenGenerator, never())
                .hashToken(invalidToken);

        verifyNoInteractions(transactionService);
    }

    @Test
    void shouldReturnSuccessOnRepeatedLogout() {

        when(tokenGenerator.isValidTokenFormat(
                RAW_TOKEN)).thenReturn(true);

        when(tokenGenerator.hashToken(RAW_TOKEN))
                .thenReturn(TOKEN_HASH);

        LogoutResponse first =
                service.logout(RAW_TOKEN);

        LogoutResponse second =
                service.logout(RAW_TOKEN);

        assertEquals(
            first.getMessage(),
            second.getMessage()
        );

        verify(transactionService, times(2))
                .logout(TOKEN_HASH);
    }

    @Test
    void shouldPropagateLogoutTransactionFailure() {

        when(tokenGenerator.isValidTokenFormat(
                RAW_TOKEN)).thenReturn(true);

        when(tokenGenerator.hashToken(RAW_TOKEN))
                .thenReturn(TOKEN_HASH);

        doThrow(new IllegalStateException(
                "Transaction failed"))
                .when(transactionService)
                .logout(TOKEN_HASH);

        assertThrows(
            IllegalStateException.class,
            () -> service.logout(RAW_TOKEN)
        );
    }

    // ==========================================
    // LOGOUT ALL TESTS
    // ==========================================

    @Test
    void shouldLogoutAllSuccessfully() {

        LogoutResponse response =
                service.logoutAll(
                    USER_ID,
                    TOKEN_VERSION
                );

        assertNotNull(response);

        assertEquals(
            "Tum oturumlardan cikis yapildi",
            response.getMessage()
        );

        verify(transactionService)
                .logoutAll(USER_ID, TOKEN_VERSION);
    }

    @Test
    void shouldNotGenerateTokenDuringLogoutAll() {

        service.logoutAll(
            USER_ID,
            TOKEN_VERSION
        );

        verifyNoInteractions(tokenGenerator);

        verify(transactionService)
                .logoutAll(USER_ID, TOKEN_VERSION);
    }

    @Test
    void shouldPropagateUnauthorizedLogoutAll() {

        doThrow(new UnauthorizedException(
                "INVALID_ACCESS_TOKEN",
                "Oturum gecersiz veya suresi dolmus"))
                .when(transactionService)
                .logoutAll(USER_ID, TOKEN_VERSION);

        assertThrows(
            UnauthorizedException.class,
            () -> service.logoutAll(
                USER_ID,
                TOKEN_VERSION
            )
        );
    }
}
