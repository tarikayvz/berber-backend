package com.berberapp.service;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.berberapp.dto.LoginRequest;
import com.berberapp.dto.RegisterRequest;

import com.berberapp.entity.User;

import com.berberapp.repository.UserRepository;

import com.berberapp.security.CustomUserDetailsService;
import com.berberapp.security.JwtService;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;
import com.berberapp.exception.UnauthorizedException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String EMAIL =
            "test@example.com";

    private static final String PASSWORD =
            "TestPassword123";

    private static final String PHONE =
            "05551234567";

    @Mock
    private UserRepository userRepository;

    @Mock
    private CustomUserDetailsService
            customUserDetailsService;

    @Mock
    private RefreshTokenService refreshTokenService;

    @Mock
    private JwtService jwtService;

    private static final long ACCESS_TOKEN_EXPIRATION =
            86400000L;

    private final Clock clock = Clock.fixed(
            Instant.parse("2026-11-27T10:00:00Z"),
            ZoneId.of("Europe/Istanbul"));

    private PasswordEncoder passwordEncoder;

    private AuthService authService;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        // Gercek BCrypt kullanilir.
        // Dusuk maliyet sadece test ortamindadir.

        passwordEncoder =
                new BCryptPasswordEncoder(4);

        authService = new AuthService(
                userRepository,
                passwordEncoder,
                customUserDetailsService,
                refreshTokenService,
                jwtService,
                clock,
                ACCESS_TOKEN_EXPIRATION);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private RegisterRequest createRegisterRequest() {

        RegisterRequest request =
                new RegisterRequest();

        request.setName("Test User");

        request.setEmail(EMAIL);

        request.setPassword(PASSWORD);

        request.setPhone(PHONE);

        return request;
    }

    private LoginRequest createLoginRequest() {

        LoginRequest request =
                new LoginRequest();

        request.setEmail(EMAIL);

        request.setPassword(PASSWORD);

        return request;
    }

    private User createUser(String role) {

        User user = new User();

        user.setName("Test User");

        user.setEmail(EMAIL);

        user.setPassword(
                passwordEncoder.encode(PASSWORD));

        user.setPhone(PHONE);

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return user;
    }

    private void mockSuccessfulRegistration() {

        when(userRepository.existsByEmail(
                anyString()))
                .thenReturn(false);

        when(userRepository.saveAndFlush(
                any(User.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    private void mockSuccessfulUserLookup(
            User user) {

        when(customUserDetailsService
                .loadActiveUser(EMAIL))
                .thenReturn(user);
    }

    private void assertRegisterError(
            RegisterRequest request,
            String expectedCode) {

        BadRequestException exception =
                assertThrows(
                        BadRequestException.class,
                        () -> authService.register(request));

        assertEquals(
                expectedCode,
                exception.getCode());

        verifyNoInteractions(
                userRepository,
                customUserDetailsService);
    }

    private void assertLoginError(
            LoginRequest request,
            String expectedCode) {

        BadRequestException exception =
                assertThrows(
                        BadRequestException.class,
                        () -> authService.login(request));

        assertEquals(
                expectedCode,
                exception.getCode());

        verifyNoInteractions(
                userRepository,
                customUserDetailsService);
    }

    private void assertInvalidCredentials(
            LoginRequest request) {

        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> authService.login(request));

        assertEquals(
                "INVALID_CREDENTIALS",
                exception.getCode());

        assertEquals(
                "E-posta veya sifre hatali",
                exception.getMessage());
    }

    // ==========================================
    // REGISTER SUCCESS TESTS
    // ==========================================

    @Test
    void test01_register_shouldCreateCustomer() {

        RegisterRequest request =
                createRegisterRequest();

        mockSuccessfulRegistration();

        User result =
                authService.register(request);

        assertNotNull(result);

        assertEquals(
                "CUSTOMER",
                result.getRole());

        assertEquals(
                EMAIL,
                result.getEmail());

        assertEquals(
                "Test User",
                result.getName());

        assertEquals(
                PHONE,
                result.getPhone());

        verify(userRepository)
                .existsByEmail(EMAIL);

        verify(userRepository)
                .saveAndFlush(result);
    }

    @Test
    void test02_register_shouldNormalizeEmail() {

        RegisterRequest request =
                createRegisterRequest();

        request.setEmail(
                "  TEST@EXAMPLE.COM  ");

        mockSuccessfulRegistration();

        User result =
                authService.register(request);

        assertEquals(
                EMAIL,
                result.getEmail());

        verify(userRepository)
                .existsByEmail(EMAIL);
    }

    @Test
    void test03_register_shouldTrimNameAndPhone() {

        RegisterRequest request =
                createRegisterRequest();

        request.setName("  Test User  ");

        request.setPhone("  05551234567  ");

        mockSuccessfulRegistration();

        User result =
                authService.register(request);

        assertEquals(
                "Test User",
                result.getName());

        assertEquals(
                PHONE,
                result.getPhone());
    }

    @Test
    void test04_register_shouldEncodePassword() {

        RegisterRequest request =
                createRegisterRequest();

        mockSuccessfulRegistration();

        User result =
                authService.register(request);

        assertNotEquals(
                PASSWORD,
                result.getPassword());

        assertTrue(
                passwordEncoder.matches(
                        PASSWORD,
                        result.getPassword()));
    }

    @Test
    void test05_register_shouldCreateActiveAccount() {

        mockSuccessfulRegistration();

        User result =
                authService.register(
                        createRegisterRequest());

        assertTrue(result.isActive());
    }

    @Test
    void test06_register_shouldNotRequirePasswordChange() {

        mockSuccessfulRegistration();

        User result =
                authService.register(
                        createRegisterRequest());

        assertFalse(
                result.isPasswordChangeRequired());
    }

    @Test
    void test07_register_shouldInitializeTokenVersion() {

        mockSuccessfulRegistration();

        User result =
                authService.register(
                        createRegisterRequest());

        assertEquals(
                0L,
                result.getTokenVersion());
    }

    @Test
    void test08_register_shouldRejectDuplicateEmail() {

        RegisterRequest request =
                createRegisterRequest();

        request.setEmail(
                " TEST@EXAMPLE.COM ");

        when(userRepository.existsByEmail(EMAIL))
                .thenReturn(true);

        ConflictException exception =
                assertThrows(
                        ConflictException.class,
                        () -> authService.register(request));

        assertEquals(
                "EMAIL_ALREADY_EXISTS",
                exception.getCode());

        verify(userRepository)
                .existsByEmail(EMAIL);

        verify(userRepository, never())
                .saveAndFlush(any(User.class));
    }

    // ==========================================
    // REGISTER VALIDATION TESTS
    // ==========================================

    @Test
    void test09_register_shouldRejectNullRequest() {

        assertRegisterError(
                null,
                "INVALID_REQUEST");
    }

    @Test
    void test10_register_shouldRejectNullName() {

        RegisterRequest request =
                createRegisterRequest();

        request.setName(null);

        assertRegisterError(
                request,
                "NAME_REQUIRED");
    }

    @Test
    void test11_register_shouldRejectBlankName() {

        RegisterRequest request =
                createRegisterRequest();

        request.setName("   ");

        assertRegisterError(
                request,
                "NAME_REQUIRED");
    }

    @Test
    void test12_register_shouldRejectLongName() {

        RegisterRequest request =
                createRegisterRequest();

        request.setName("A".repeat(256));

        assertRegisterError(
                request,
                "INVALID_NAME");
    }

    @Test
    void test13_register_shouldRejectNullEmail() {

        RegisterRequest request =
                createRegisterRequest();

        request.setEmail(null);

        assertRegisterError(
                request,
                "EMAIL_REQUIRED");
    }

    @Test
    void test14_register_shouldRejectBlankEmail() {

        RegisterRequest request =
                createRegisterRequest();

        request.setEmail("   ");

        assertRegisterError(
                request,
                "EMAIL_REQUIRED");
    }

    @Test
    void test15_register_shouldRejectInvalidEmail() {

        RegisterRequest request =
                createRegisterRequest();

        request.setEmail("invalid-email");

        assertRegisterError(
                request,
                "INVALID_EMAIL");
    }

    @Test
    void test16_register_shouldRejectLongEmail() {

        RegisterRequest request =
                createRegisterRequest();

        request.setEmail(
                "a".repeat(256)
                        + "@example.com");

        assertRegisterError(
                request,
                "INVALID_EMAIL");
    }

    @Test
    void test17_register_shouldRejectNullPassword() {

        RegisterRequest request =
                createRegisterRequest();

        request.setPassword(null);

        assertRegisterError(
                request,
                "PASSWORD_REQUIRED");
    }

    @Test
    void test18_register_shouldRejectBlankPassword() {

        RegisterRequest request =
                createRegisterRequest();

        request.setPassword("   ");

        assertRegisterError(
                request,
                "PASSWORD_REQUIRED");
    }

    @Test
    void test19_register_shouldRejectShortPassword() {

        RegisterRequest request =
                createRegisterRequest();

        request.setPassword("1234567");

        assertRegisterError(
                request,
                "PASSWORD_TOO_SHORT");
    }

    @Test
    void test20_register_shouldRejectPasswordOver72Bytes() {

        RegisterRequest request =
                createRegisterRequest();

        request.setPassword("A".repeat(73));

        assertRegisterError(
                request,
                "PASSWORD_TOO_LONG");
    }

    @Test
    void test21_register_shouldRejectLongUnicodePassword() {

        RegisterRequest request =
                createRegisterRequest();

        String unicodePassword =
                "\u00E7".repeat(37);

        assertEquals(
                74,
                unicodePassword.getBytes(
                        StandardCharsets.UTF_8).length);

        request.setPassword(unicodePassword);

        assertRegisterError(
                request,
                "PASSWORD_TOO_LONG");
    }

    @Test
    void test22_register_shouldRejectNullPhone() {

        RegisterRequest request =
                createRegisterRequest();

        request.setPhone(null);

        assertRegisterError(
                request,
                "PHONE_REQUIRED");
    }

    @Test
    void test23_register_shouldRejectBlankPhone() {

        RegisterRequest request =
                createRegisterRequest();

        request.setPhone("   ");

        assertRegisterError(
                request,
                "PHONE_REQUIRED");
    }

    @Test
    void test24_register_shouldRejectLongPhone() {

        RegisterRequest request =
                createRegisterRequest();

        request.setPhone("1".repeat(31));

        assertRegisterError(
                request,
                "INVALID_PHONE");
    }

    // ==========================================
    // PASSWORD BOUNDARY TESTS
    // ==========================================

    @Test
    void test25_register_shouldAccept8CharacterPassword() {

        RegisterRequest request =
                createRegisterRequest();

        request.setPassword("12345678");

        mockSuccessfulRegistration();

        User result =
                authService.register(request);

        assertTrue(
                passwordEncoder.matches(
                        "12345678",
                        result.getPassword()));
    }

    @Test
    void test26_register_shouldAccept72BytePassword() {

        RegisterRequest request =
                createRegisterRequest();

        String validPassword =
                "A".repeat(72);

        request.setPassword(validPassword);

        mockSuccessfulRegistration();

        User result =
                authService.register(request);

        assertTrue(
                passwordEncoder.matches(
                        validPassword,
                        result.getPassword()));
    }

    // ==========================================
    // LOGIN SUCCESS TESTS
    // ==========================================

    @Test
    void test27_login_shouldAuthenticateCustomer() {

        User user = createUser("CUSTOMER");

        mockSuccessfulUserLookup(user);

        User result =
                authService.login(
                        createLoginRequest());

        assertSame(user, result);

        assertEquals(
                "CUSTOMER",
                result.getRole());

        verify(customUserDetailsService)
                .loadActiveUser(EMAIL);

        verifyNoInteractions(userRepository);
    }

    @Test
    void test28_login_shouldAuthenticateAdmin() {

        User user = createUser("ADMIN");

        mockSuccessfulUserLookup(user);

        User result =
                authService.login(
                        createLoginRequest());

        assertSame(user, result);

        assertEquals(
                "ADMIN",
                result.getRole());
    }

    @Test
    void test29_login_shouldAuthenticateBarberOwner() {

        User user = createUser("BARBER_OWNER");

        mockSuccessfulUserLookup(user);

        User result =
                authService.login(
                        createLoginRequest());

        assertSame(user, result);

        assertEquals(
                "BARBER_OWNER",
                result.getRole());
    }

    @Test
    void test30_login_shouldAuthenticateEmployee() {

        User user = createUser("EMPLOYEE");

        mockSuccessfulUserLookup(user);

        User result =
                authService.login(
                        createLoginRequest());

        assertSame(user, result);

        assertEquals(
                "EMPLOYEE",
                result.getRole());
    }

    @Test
    void test31_login_shouldAllowRequiredPasswordChange() {

        User user = createUser("EMPLOYEE");

        user.setPasswordChangeRequired(true);

        mockSuccessfulUserLookup(user);

        User result =
                authService.login(
                        createLoginRequest());

        assertSame(user, result);

        assertTrue(
                result.isPasswordChangeRequired());
    }

    @Test
    void test32_login_shouldNormalizeEmail() {

        User user = createUser("CUSTOMER");

        mockSuccessfulUserLookup(user);

        LoginRequest request =
                createLoginRequest();

        request.setEmail(
                "  TEST@EXAMPLE.COM  ");

        User result =
                authService.login(request);

        assertSame(user, result);

        verify(customUserDetailsService)
                .loadActiveUser(EMAIL);
    }

    // ==========================================
    // LOGIN VALIDATION TESTS
    // ==========================================

    @Test
    void test33_login_shouldRejectNullRequest() {

        assertLoginError(
                null,
                "LOGIN_FIELDS_REQUIRED");
    }

    @Test
    void test34_login_shouldRejectMissingEmail() {

        LoginRequest request =
                createLoginRequest();

        request.setEmail(null);

        assertLoginError(
                request,
                "LOGIN_FIELDS_REQUIRED");

        request.setEmail("   ");

        assertLoginError(
                request,
                "LOGIN_FIELDS_REQUIRED");
    }

    @Test
    void test35_login_shouldRejectMissingPassword() {

        LoginRequest request =
                createLoginRequest();

        request.setPassword(null);

        assertLoginError(
                request,
                "LOGIN_FIELDS_REQUIRED");

        request.setPassword("   ");

        assertLoginError(
                request,
                "LOGIN_FIELDS_REQUIRED");
    }

    @Test
    void test36_login_shouldRejectPasswordOver72Bytes() {

        LoginRequest request =
                createLoginRequest();

        request.setPassword("A".repeat(73));

        assertInvalidCredentials(request);

        request.setPassword(
                "\u00E7".repeat(37));

        assertInvalidCredentials(request);

        verifyNoInteractions(
                userRepository,
                customUserDetailsService);
    }

    @Test
    void test37_login_shouldRejectLongEmail() {

        LoginRequest request =
                createLoginRequest();

        request.setEmail(
                "a".repeat(256)
                        + "@example.com");

        assertInvalidCredentials(request);

        verifyNoInteractions(
                userRepository,
                customUserDetailsService);
    }

    @Test
    void test38_login_shouldRejectWrongPassword() {

        User user = createUser("CUSTOMER");

        mockSuccessfulUserLookup(user);

        LoginRequest request =
                createLoginRequest();

        request.setPassword("WrongPassword123");

        assertInvalidCredentials(request);

        verify(customUserDetailsService)
                .loadActiveUser(EMAIL);

        verifyNoInteractions(userRepository);
    }

    @Test
    void test39_login_shouldHideAccountFailureReasons() {

        String[] failureReasons = {

            "Kullanici bulunamadi",

            "Kullanici hesabi aktif degil",

            "Kullanici rolu gecersiz",

            "Calisan kaydi bulunamadi",

            "Calisan aktif durumda degil"
        };

        for (String reason : failureReasons) {

            doThrow(
                    new UsernameNotFoundException(reason))
                    .when(customUserDetailsService)
                    .loadActiveUser(EMAIL);

            assertInvalidCredentials(
                    createLoginRequest());
        }

        verify(customUserDetailsService, times(5))
                .loadActiveUser(EMAIL);

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TOKEN VERSION SECURITY TEST
    // ==========================================

    @Test
    void test40_login_shouldReturnSameAuthenticatedUser() {

        User user = createUser("EMPLOYEE");

        user.incrementTokenVersion();

        user.incrementTokenVersion();

        user.setPasswordChangeRequired(true);

        mockSuccessfulUserLookup(user);

        User result =
                authService.login(
                        createLoginRequest());

        // Sifresi dogrulanan nesnenin aynisi
        // JWT uretiminde kullanilmalidir.

        assertSame(user, result);

        assertEquals(
                2L,
                result.getTokenVersion());

        assertTrue(
                result.isPasswordChangeRequired());

        verify(customUserDetailsService, times(1))
                .loadActiveUser(EMAIL);

        // Kullanici ikinci kez veritabanindan
        // yuklenmemelidir.

        verifyNoInteractions(userRepository);
    }
}