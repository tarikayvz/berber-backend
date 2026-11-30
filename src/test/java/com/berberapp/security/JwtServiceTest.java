package com.berberapp.security;

import java.util.Base64;
import java.util.Date;
import java.util.Arrays;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.test.util.ReflectionTestUtils;

import com.berberapp.entity.User;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final long EXPIRATION =
    		900000L;

    private static final String EMAIL =
            "test@example.com";

    private static final String SECRET =
            createSecret((byte) 1);

    private static final String DIFFERENT_SECRET =
            createSecret((byte) 2);

    private JwtService jwtService;

    private User user;

    // ==========================================
    // TEST SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        jwtService = createJwtService(
                SECRET,
                EXPIRATION);

        user = createUser(
                EMAIL,
                "CUSTOMER");
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private static String createSecret(byte value) {

        byte[] keyBytes = new byte[32];

        Arrays.fill(keyBytes, value);

        return Base64.getEncoder()
                .encodeToString(keyBytes);
    }

    private JwtService createJwtService(
            String secret,
            long expiration) {

        JwtService service = new JwtService();

        ReflectionTestUtils.setField(
                service,
                "secretKey",
                secret);

        ReflectionTestUtils.setField(
                service,
                "expiration",
                expiration);

        return service;
    }

    private User createUser(
            String email,
            String role) {

        User testUser = new User();

        testUser.setName("Test User");

        testUser.setEmail(email);

        testUser.setPassword("encoded-password");

        testUser.setPhone("05551234567");

        testUser.setRole(role);

        testUser.setActive(true);

        testUser.setPasswordChangeRequired(false);

        return testUser;
    }

    private SecretKey getSigningKey() {

        return Keys.hmacShaKeyFor(
                Base64.getDecoder().decode(SECRET));
    }

    private String createTokenWithoutVersion() {

        long now = System.currentTimeMillis();

        return Jwts.builder()
                .subject(EMAIL)
                .claim("role", "CUSTOMER")
                .issuedAt(new Date(now))
                .expiration(new Date(
                        now + EXPIRATION))
                .signWith(getSigningKey())
                .compact();
    }

    private String createTokenWithVersion(
            long tokenVersion) {

        long now = System.currentTimeMillis();

        return Jwts.builder()
                .subject(EMAIL)
                .claim("role", "CUSTOMER")
                .claim("tokenVersion", tokenVersion)
                .issuedAt(new Date(now))
                .expiration(new Date(
                        now + EXPIRATION))
                .signWith(getSigningKey())
                .compact();
    }

    private String createTokenWithoutExpiration() {

        return Jwts.builder()
                .subject(EMAIL)
                .claim("role", "CUSTOMER")
                .claim("tokenVersion", 0L)
                .issuedAt(new Date())
                .signWith(getSigningKey())
                .compact();
    }

    private String createTokenWithoutSubject() {

        long now = System.currentTimeMillis();

        return Jwts.builder()
                .claim("role", "CUSTOMER")
                .claim("tokenVersion", 0L)
                .issuedAt(new Date(now))
                .expiration(new Date(
                        now + EXPIRATION))
                .signWith(getSigningKey())
                .compact();
    }

    private String tamperToken(String token) {

        String[] parts = token.split("\\.");

        char firstCharacter =
                parts[2].charAt(0);

        char replacement =
                firstCharacter == 'A' ? 'B' : 'A';

        parts[2] = replacement
                + parts[2].substring(1);

        return String.join(".", parts);
    }

    // ==========================================
    // TOKEN GENERATION TESTS
    // ==========================================

    @Test
    void test01_generateToken_shouldReturnToken() {

        String token =
                jwtService.generateToken(user);

        assertNotNull(token);

        assertFalse(token.isBlank());

        assertEquals(
                3,
                token.split("\\.").length);
    }

    @Test
    void test02_extractEmail_shouldReturnEmail() {

        String token =
                jwtService.generateToken(user);

        assertEquals(
                EMAIL,
                jwtService.extractEmail(token));
    }

    @Test
    void test03_extractRole_shouldReturnCustomer() {

        String token =
                jwtService.generateToken(user);

        assertEquals(
                "CUSTOMER",
                jwtService.extractRole(token));
    }

    @Test
    void test04_extractRole_shouldReturnAdmin() {

        user.setRole("ADMIN");

        String token =
                jwtService.generateToken(user);

        assertEquals(
                "ADMIN",
                jwtService.extractRole(token));
    }

    @Test
    void test05_extractRole_shouldReturnBarberOwner() {

        user.setRole("BARBER_OWNER");

        String token =
                jwtService.generateToken(user);

        assertEquals(
                "BARBER_OWNER",
                jwtService.extractRole(token));
    }

    @Test
    void test06_extractRole_shouldReturnEmployee() {

        user.setRole("EMPLOYEE");

        String token =
                jwtService.generateToken(user);

        assertEquals(
                "EMPLOYEE",
                jwtService.extractRole(token));
    }

    @Test
    void test07_extractTokenVersion_shouldReturnZero() {

        String token =
                jwtService.generateToken(user);

        assertEquals(
                0L,
                jwtService.extractTokenVersion(token));
    }

    @Test
    void test08_extractTokenVersion_shouldReturnUpdatedVersion() {

        user.incrementTokenVersion();

        user.incrementTokenVersion();

        String token =
                jwtService.generateToken(user);

        assertEquals(
                2L,
                jwtService.extractTokenVersion(token));
    }

    // ==========================================
    // BASIC TOKEN VALIDATION TESTS
    // ==========================================

    @Test
    void test09_isTokenValid_shouldAcceptValidToken() {

        String token =
                jwtService.generateToken(user);

        assertTrue(
                jwtService.isTokenValid(token));
    }

    @Test
    void test10_isTokenValid_shouldRejectNullToken() {

        assertFalse(
                jwtService.isTokenValid(null));
    }

    @Test
    void test11_isTokenValid_shouldRejectEmptyToken() {

        assertFalse(
                jwtService.isTokenValid(""));
    }

    @Test
    void test12_isTokenValid_shouldRejectBlankToken() {

        assertFalse(
                jwtService.isTokenValid("   "));
    }

    @Test
    void test13_isTokenValid_shouldRejectMalformedToken() {

        assertFalse(
                jwtService.isTokenValid(
                        "invalid.jwt.token"));
    }

    @Test
    void test14_isTokenValid_shouldRejectExpiredToken() {

        JwtService expiredJwtService =
                createJwtService(
                        SECRET,
                        -60000L);

        String token =
                expiredJwtService.generateToken(user);

        assertFalse(
                jwtService.isTokenValid(token));
    }

    @Test
    void test15_isTokenValid_shouldRejectDifferentSignature() {

        JwtService differentJwtService =
                createJwtService(
                        DIFFERENT_SECRET,
                        EXPIRATION);

        String token =
                differentJwtService.generateToken(user);

        assertFalse(
                jwtService.isTokenValid(token));
    }

    @Test
    void test16_isTokenValid_shouldRejectTamperedToken() {

        String token =
                jwtService.generateToken(user);

        String tamperedToken =
                tamperToken(token);

        assertFalse(
                jwtService.isTokenValid(
                        tamperedToken));
    }

    @Test
    void test17_isTokenValid_shouldRejectMissingTokenVersion() {

        String token =
                createTokenWithoutVersion();

        assertFalse(
                jwtService.isTokenValid(token));
    }

    @Test
    void test18_isTokenValid_shouldRejectNegativeTokenVersion() {

        String token =
                createTokenWithVersion(-1L);

        assertFalse(
                jwtService.isTokenValid(token));
    }

    @Test
    void test19_isTokenValid_shouldRejectMissingExpiration() {

        String token =
                createTokenWithoutExpiration();

        assertFalse(
                jwtService.isTokenValid(token));
    }

    @Test
    void test20_isTokenValid_shouldRejectMissingSubject() {

        String token =
                createTokenWithoutSubject();

        assertFalse(
                jwtService.isTokenValid(token));
    }

    // ==========================================
    // USER BASED TOKEN VALIDATION TESTS
    // ==========================================

    @Test
    void test21_userValidation_shouldAcceptValidToken() {

        String token =
                jwtService.generateToken(user);

        assertTrue(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test22_userValidation_shouldRejectNullUser() {

        String token =
                jwtService.generateToken(user);

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        null));
    }

    @Test
    void test23_userValidation_shouldRejectInactiveUser() {

        String token =
                jwtService.generateToken(user);

        user.setActive(false);

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test24_userValidation_shouldRejectDifferentEmail() {

        String token =
                jwtService.generateToken(user);

        User differentUser =
                createUser(
                        "different@example.com",
                        "CUSTOMER");

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        differentUser));
    }

    @Test
    void test25_userValidation_shouldRejectOldTokenVersion() {

        String token =
                jwtService.generateToken(user);

        user.incrementTokenVersion();

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test26_userValidation_shouldAcceptNewTokenVersion() {

        user.incrementTokenVersion();

        String token =
                jwtService.generateToken(user);

        assertTrue(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test27_userValidation_shouldRejectFutureTokenVersion() {

        String token =
                createTokenWithVersion(5L);

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test28_userValidation_shouldRejectMissingTokenVersion() {

        String token =
                createTokenWithoutVersion();

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test29_userValidation_shouldRejectExpiredToken() {

        JwtService expiredJwtService =
                createJwtService(
                        SECRET,
                        -60000L);

        String token =
                expiredJwtService.generateToken(user);

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test30_userValidation_shouldRejectDifferentSignature() {

        JwtService differentJwtService =
                createJwtService(
                        DIFFERENT_SECRET,
                        EXPIRATION);

        String token =
                differentJwtService.generateToken(user);

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test31_userValidation_shouldRejectTamperedToken() {

        String token =
                jwtService.generateToken(user);

        assertFalse(
                jwtService.isTokenValid(
                        tamperToken(token),
                        user));
    }

    @Test
    void test32_userValidation_shouldRejectMissingExpiration() {

        String token =
                createTokenWithoutExpiration();

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test33_userValidation_shouldRejectNegativeVersion() {

        String token =
                createTokenWithVersion(-1L);

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test34_userValidation_shouldRejectMissingSubject() {

        String token =
                createTokenWithoutSubject();

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    // ==========================================
    // TOKEN REVOCATION TESTS
    // ==========================================

    @Test
    void test35_oldTokenShouldRemainInvalidAfterReactivation() {

        String oldToken =
                jwtService.generateToken(user);

        user.setActive(false);

        user.incrementTokenVersion();

        assertFalse(
                jwtService.isTokenValid(
                        oldToken,
                        user));

        user.setActive(true);

        assertFalse(
                jwtService.isTokenValid(
                        oldToken,
                        user));
    }

    @Test
    void test36_newTokenShouldBeValidAfterReactivation() {

        user.setActive(false);

        user.incrementTokenVersion();

        user.setActive(true);

        String newToken =
                jwtService.generateToken(user);

        assertTrue(
                jwtService.isTokenValid(
                        newToken,
                        user));
    }

    @Test
    void test37_passwordResetShouldInvalidateOldToken() {

        user.setRole("EMPLOYEE");

        String oldToken =
                jwtService.generateToken(user);

        user.setPassword("new-encoded-password");

        user.setPasswordChangeRequired(true);

        user.incrementTokenVersion();

        assertFalse(
                jwtService.isTokenValid(
                        oldToken,
                        user));
    }

    @Test
    void test38_passwordChangeShouldInvalidateOldToken() {

        user.setRole("EMPLOYEE");

        user.setPasswordChangeRequired(true);

        String oldToken =
                jwtService.generateToken(user);

        user.setPassword("changed-encoded-password");

        user.setPasswordChangeRequired(false);

        user.incrementTokenVersion();

        assertFalse(
                jwtService.isTokenValid(
                        oldToken,
                        user));
    }

    @Test
    void test39_passwordChangeRequiredShouldNotInvalidateToken() {

        user.setRole("EMPLOYEE");

        user.setPasswordChangeRequired(true);

        String token =
                jwtService.generateToken(user);

        assertTrue(
                jwtService.isTokenValid(
                        token,
                        user));
    }

    @Test
    void test40_roleChangeShouldNotInvalidateToken() {

        String token =
                jwtService.generateToken(user);

        user.setRole("BARBER_OWNER");

        assertTrue(
                jwtService.isTokenValid(
                        token,
                        user));

        assertEquals(
                "CUSTOMER",
                jwtService.extractRole(token));

        assertEquals(
                "BARBER_OWNER",
                user.getRole());
    }

    // ==========================================
    // CLAIM EXTRACTION EXCEPTION TESTS
    // ==========================================

    @Test
    void test41_extractTokenVersion_shouldThrowForMissingVersion() {

        String token =
                createTokenWithoutVersion();

        assertThrows(
                JwtException.class,
                () -> jwtService
                        .extractTokenVersion(token));
    }

    @Test
    void test42_extractTokenVersion_shouldThrowForNegativeVersion() {

        String token =
                createTokenWithVersion(-1L);

        assertThrows(
                JwtException.class,
                () -> jwtService
                        .extractTokenVersion(token));
    }

    @Test
    void test43_extractEmail_shouldThrowForInvalidSignature() {

        JwtService differentJwtService =
                createJwtService(
                        DIFFERENT_SECRET,
                        EXPIRATION);

        String token =
                differentJwtService.generateToken(user);

        assertThrows(
                JwtException.class,
                () -> jwtService.extractEmail(token));
    }

    @Test
    void test44_extractEmail_shouldThrowForExpiredToken() {

        JwtService expiredJwtService =
                createJwtService(
                        SECRET,
                        -60000L);

        String token =
                expiredJwtService.generateToken(user);

        assertThrows(
                JwtException.class,
                () -> jwtService.extractEmail(token));
    }

    // ==========================================
    // BASIC VS USER BASED VALIDATION TESTS
    // ==========================================

    @Test
    void test45_basicValidationShouldNotCheckDatabaseVersion() {

        String token =
                jwtService.generateToken(user);

        user.incrementTokenVersion();

        assertTrue(
                jwtService.isTokenValid(token));

        assertFalse(
                jwtService.isTokenValid(
                        token,
                        user));
    }
}