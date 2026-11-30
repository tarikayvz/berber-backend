package com.berberapp.service;

import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.Duration;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.berberapp.dto.LoginRequest;
import com.berberapp.dto.LoginResponse;
import com.berberapp.dto.IssuedRefreshToken;

import com.berberapp.entity.User;

import com.berberapp.repository.UserRepository;

import com.berberapp.security.CustomUserDetailsService;
import com.berberapp.security.JwtService;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.UnauthorizedException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTokenTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long USER_ID = 1L;

    private static final String EMAIL =
            "test@example.com";

    private static final String PASSWORD =
            "TestPassword123";

    private static final String ENCODED_PASSWORD =
            "encoded-password";

    private static final String ACCESS_TOKEN =
            "test-access-token";

    private static final String REFRESH_TOKEN =
            "A".repeat(43);

    private static final long TOKEN_VERSION = 2L;

    // Temporary: 24 hours.
    // Refresh endpoint tamamlandiginda
    // 900000L olarak guncellenecek.

    private static final long ACCESS_TOKEN_EXPIRATION =
    		900000L;

    private static final Instant NOW =
            Instant.parse("2026-11-27T10:00:00Z");

    private static final Instant REFRESH_EXPIRES_AT =
            NOW.plus(Duration.ofDays(30));

    // ==========================================
    // MOCK DEPENDENCIES
    // ==========================================

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private CustomUserDetailsService
            customUserDetailsService;

    @Mock
    private RefreshTokenService
            refreshTokenService;

    @Mock
    private JwtService jwtService;

    private Clock clock;

    private AuthService authService;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        clock = Clock.fixed(
            NOW,
            ZoneId.of("Europe/Istanbul")
        );

        authService = new AuthService(
            userRepository,
            passwordEncoder,
            customUserDetailsService,
            refreshTokenService,
            jwtService,
            clock,
            ACCESS_TOKEN_EXPIRATION
        );
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private LoginRequest createLoginRequest() {

        LoginRequest request =
                new LoginRequest();

        request.setEmail(EMAIL);

        request.setPassword(PASSWORD);

        return request;
    }

    private User createUser() {

        User user = new User();

        ReflectionTestUtils.setField(user, "id", USER_ID);

        user.setName("Test User");

        user.setEmail(EMAIL);

        user.setPassword(ENCODED_PASSWORD);

        user.setPhone("05551234567");

        user.setRole("CUSTOMER");

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        user.incrementTokenVersion();

        user.incrementTokenVersion();

        return user;
    }

    private void mockUserLookup(User user) {

        when(userRepository
                .findByEmailForUpdate(EMAIL))
                .thenReturn(Optional.of(user));

        when(customUserDetailsService
                .loadActiveUser(EMAIL))
                .thenReturn(user);
    }

    private void mockSuccessfulAuthentication(
            User user) {

        mockUserLookup(user);

        when(passwordEncoder.matches(
                PASSWORD,
                ENCODED_PASSWORD))
                .thenReturn(true);
    }

    private void mockTokenGeneration(User user) {

        when(refreshTokenService.issueInitialToken(
                USER_ID,
                TOKEN_VERSION))
                .thenReturn(
                    new IssuedRefreshToken(
                        REFRESH_TOKEN,
                        REFRESH_EXPIRES_AT
                    )
                );

        when(jwtService.generateToken(user))
                .thenReturn(ACCESS_TOKEN);
    }

    private void mockSuccessfulLogin(User user) {

        mockSuccessfulAuthentication(user);

        mockTokenGeneration(user);
    }

    // ==========================================
    // TEST 01 - SUCCESSFUL LOGIN
    // ==========================================

    @Test
    void test01_loginWithTokens_shouldReturnBothTokens() {

        User user = createUser();

        mockSuccessfulLogin(user);

        LoginResponse response =
                authService.loginWithTokens(
                    createLoginRequest()
                );

        assertNotNull(response);

        assertEquals(
            ACCESS_TOKEN,
            response.getToken()
        );

        assertEquals(
            REFRESH_TOKEN,
            response.getRefreshToken()
        );

        assertEquals(
            "Bearer",
            response.getTokenType()
        );

        assertEquals(
            "Giris basarili",
            response.getMessage()
        );

        verify(refreshTokenService)
                .issueInitialToken(
                    USER_ID,
                    TOKEN_VERSION
                );

        verify(jwtService)
                .generateToken(user);
    }

    // ==========================================
    // TEST 02 - USER INFORMATION
    // ==========================================

    @Test
    void test02_loginWithTokens_shouldReturnUserInformation() {

        User user = createUser();

        mockSuccessfulLogin(user);

        LoginResponse response =
                authService.loginWithTokens(
                    createLoginRequest()
                );

        assertEquals(
            USER_ID,
            response.getId()
        );

        assertEquals(
            "Test User",
            response.getName()
        );

        assertEquals(
            EMAIL,
            response.getEmail()
        );

        assertEquals(
            "CUSTOMER",
            response.getRole()
        );
    }

    // ==========================================
    // TEST 03 - TOKEN EXPIRATION
    // ==========================================

    @Test
    void test03_loginWithTokens_shouldReturnCorrectExpiration() {

        User user = createUser();

        mockSuccessfulLogin(user);

        LoginResponse response =
                authService.loginWithTokens(
                    createLoginRequest()
                );

        assertEquals(
            ACCESS_TOKEN_EXPIRATION / 1000L,
            response.getExpiresIn()
        );

        assertEquals(
            Duration.ofDays(30).getSeconds(),
            response.getRefreshExpiresIn()
        );
    }

    // ==========================================
    // TEST 04 - TOKEN VERSION
    // ==========================================

    @Test
    void test04_loginWithTokens_shouldUseAuthenticatedTokenVersion() {

        User user = createUser();

        mockSuccessfulLogin(user);

        authService.loginWithTokens(
            createLoginRequest()
        );

        verify(refreshTokenService)
                .issueInitialToken(
                    USER_ID,
                    TOKEN_VERSION
                );

        verify(jwtService)
                .generateToken(same(user));

        assertEquals(
            TOKEN_VERSION,
            user.getTokenVersion()
        );
    }

    // ==========================================
    // TEST 05 - EXECUTION ORDER
    // ==========================================

    @Test
    void test05_loginWithTokens_shouldLockUserBeforeAuthentication() {

        User user = createUser();

        mockSuccessfulLogin(user);

        authService.loginWithTokens(
            createLoginRequest()
        );

        InOrder order = inOrder(
            userRepository,
            customUserDetailsService,
            passwordEncoder,
            refreshTokenService,
            jwtService
        );

        order.verify(userRepository)
                .findByEmailForUpdate(EMAIL);

        order.verify(customUserDetailsService)
                .loadActiveUser(EMAIL);

        order.verify(passwordEncoder)
                .matches(
                    PASSWORD,
                    ENCODED_PASSWORD
                );

        order.verify(refreshTokenService)
                .issueInitialToken(
                    USER_ID,
                    TOKEN_VERSION
                );

        order.verify(jwtService)
                .generateToken(user);

        order.verifyNoMoreInteractions();
    }

    // ==========================================
    // TEST 06 - EMAIL NORMALIZATION
    // ==========================================

    @Test
    void test06_loginWithTokens_shouldNormalizeEmail() {

        User user = createUser();

        mockSuccessfulLogin(user);

        LoginRequest request =
                createLoginRequest();

        request.setEmail(
            "  TEST@EXAMPLE.COM  "
        );

        LoginResponse response =
                authService.loginWithTokens(request);

        assertEquals(
            EMAIL,
            response.getEmail()
        );

        verify(userRepository)
                .findByEmailForUpdate(EMAIL);

        verify(customUserDetailsService)
                .loadActiveUser(EMAIL);
    }

    // ==========================================
    // TEST 07 - PASSWORD CHANGE REQUIRED
    // ==========================================

    @Test
    void test07_loginWithTokens_shouldPreservePasswordChangeRequired() {

        User user = createUser();

        user.setRole("EMPLOYEE");

        user.setPasswordChangeRequired(true);

        mockSuccessfulLogin(user);

        LoginResponse response =
                authService.loginWithTokens(
                    createLoginRequest()
                );

        assertTrue(
            response.isPasswordChangeRequired()
        );

        assertEquals(
            "EMPLOYEE",
            response.getRole()
        );

        assertNotNull(response.getToken());

        assertNotNull(response.getRefreshToken());
    }

    // ==========================================
    // TEST 08 - WRONG PASSWORD
    // ==========================================

    @Test
    void test08_loginWithTokens_shouldRejectWrongPassword() {

        User user = createUser();

        mockUserLookup(user);

        when(passwordEncoder.matches(
                "WrongPassword",
                ENCODED_PASSWORD))
                .thenReturn(false);

        LoginRequest request =
                createLoginRequest();

        request.setPassword("WrongPassword");

        UnauthorizedException exception =
                assertThrows(
                    UnauthorizedException.class,
                    () -> authService.loginWithTokens(
                        request
                    )
                );

        assertEquals(
            "INVALID_CREDENTIALS",
            exception.getCode()
        );

        verifyNoInteractions(
            refreshTokenService,
            jwtService
        );
    }

    // ==========================================
    // TEST 09 - USER NOT FOUND
    // ==========================================

    @Test
    void test09_loginWithTokens_shouldRejectUnknownUser() {

        when(userRepository
                .findByEmailForUpdate(EMAIL))
                .thenReturn(Optional.empty());

        UnauthorizedException exception =
                assertThrows(
                    UnauthorizedException.class,
                    () -> authService.loginWithTokens(
                        createLoginRequest()
                    )
                );

        assertEquals(
            "INVALID_CREDENTIALS",
            exception.getCode()
        );

        verifyNoInteractions(
            customUserDetailsService,
            passwordEncoder,
            refreshTokenService,
            jwtService
        );
    }

    // ==========================================
    // TEST 10 - INACTIVE ACCOUNT
    // ==========================================

    @Test
    void test10_loginWithTokens_shouldRejectInactiveAccount() {

        User user = createUser();

        user.setActive(false);

        when(userRepository
                .findByEmailForUpdate(EMAIL))
                .thenReturn(Optional.of(user));

        when(customUserDetailsService
                .loadActiveUser(EMAIL))
                .thenThrow(
                    new UsernameNotFoundException(
                        "Kullanici hesabi aktif degil"
                    )
                );

        UnauthorizedException exception =
                assertThrows(
                    UnauthorizedException.class,
                    () -> authService.loginWithTokens(
                        createLoginRequest()
                    )
                );

        assertEquals(
            "INVALID_CREDENTIALS",
            exception.getCode()
        );

        assertEquals(
            "E-posta veya sifre hatali",
            exception.getMessage()
        );

        verifyNoInteractions(
            passwordEncoder,
            refreshTokenService,
            jwtService
        );
    }

    // ==========================================
    // TEST 11 - NULL REQUEST
    // ==========================================

    @Test
    void test11_loginWithTokens_shouldRejectNullRequest() {

        BadRequestException exception =
                assertThrows(
                    BadRequestException.class,
                    () -> authService.loginWithTokens(null)
                );

        assertEquals(
            "LOGIN_FIELDS_REQUIRED",
            exception.getCode()
        );

        verifyNoInteractions(
            userRepository,
            customUserDetailsService,
            passwordEncoder,
            refreshTokenService,
            jwtService
        );
    }

    // ==========================================
    // TEST 12 - MISSING PASSWORD
    // ==========================================

    @Test
    void test12_loginWithTokens_shouldRejectMissingPassword() {

        LoginRequest request =
                createLoginRequest();

        request.setPassword(" ");

        BadRequestException exception =
                assertThrows(
                    BadRequestException.class,
                    () -> authService.loginWithTokens(
                        request
                    )
                );

        assertEquals(
            "LOGIN_FIELDS_REQUIRED",
            exception.getCode()
        );

        verifyNoInteractions(
            userRepository,
            customUserDetailsService,
            passwordEncoder,
            refreshTokenService,
            jwtService
        );
    }

    // ==========================================
    // TEST 13 - PASSWORD BYTE LIMIT
    // ==========================================

    @Test
    void test13_loginWithTokens_shouldRejectPasswordOver72Bytes() {

        LoginRequest request =
                createLoginRequest();

        request.setPassword(
            "\u00E7".repeat(37)
        );

        UnauthorizedException exception =
                assertThrows(
                    UnauthorizedException.class,
                    () -> authService.loginWithTokens(
                        request
                    )
                );

        assertEquals(
            "INVALID_CREDENTIALS",
            exception.getCode()
        );

        verifyNoInteractions(
            userRepository,
            customUserDetailsService,
            passwordEncoder,
            refreshTokenService,
            jwtService
        );
    }

    // ==========================================
    // TEST 14 - USER ID MISMATCH
    // ==========================================

    @Test
    void test14_loginWithTokens_shouldRejectDifferentUserIdentity() {

        User lockedUser = createUser();

        User activeUser = createUser();

        ReflectionTestUtils.setField(activeUser, "id", 2L);

        when(userRepository
                .findByEmailForUpdate(EMAIL))
                .thenReturn(
                    Optional.of(lockedUser)
                );

        when(customUserDetailsService
                .loadActiveUser(EMAIL))
                .thenReturn(activeUser);

        UnauthorizedException exception =
                assertThrows(
                    UnauthorizedException.class,
                    () -> authService.loginWithTokens(
                        createLoginRequest()
                    )
                );

        assertEquals(
            "INVALID_CREDENTIALS",
            exception.getCode()
        );

        verifyNoInteractions(
            passwordEncoder,
            refreshTokenService,
            jwtService
        );
    }

    // ==========================================
    // TEST 15 - REFRESH TOKEN GENERATION FAILURE
    // ==========================================

    @Test
    void test15_loginWithTokens_shouldNotGenerateJwtWhenRefreshFails() {

        User user = createUser();

        mockSuccessfulAuthentication(user);

        when(refreshTokenService.issueInitialToken(
                USER_ID,
                TOKEN_VERSION))
                .thenThrow(
                    new UnauthorizedException(
                        "INVALID_REFRESH_TOKEN",
                        "Refresh token gecersiz"
                    )
                );

        assertThrows(
            UnauthorizedException.class,
            () -> authService.loginWithTokens(
                createLoginRequest()
            )
        );

        verifyNoInteractions(jwtService);
    }
}