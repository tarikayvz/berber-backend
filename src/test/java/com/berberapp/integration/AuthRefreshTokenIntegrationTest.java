package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import com.jayway.jsonpath.JsonPath;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.RefreshToken;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.RefreshTokenRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@AutoConfigureMockMvc
@Transactional
class AuthRefreshTokenIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final String PHONE =
            "05551234567";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RefreshTokenRepository
            refreshTokenRepository;

    @Value("${jwt.expiration}")
    private long accessTokenExpiration;

    @Value("${app.security.refresh-token.expiration}")
    private Duration refreshTokenExpiration;

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String uniqueEmail() {

        return UUID.randomUUID()
                + "@example.com";
    }

    private String registerJson(String email) {

        return """
                {
                    "name": "Test Kullanici",
                    "email": "%s",
                    "password": "%s",
                    "phone": "%s"
                }
                """.formatted(
                    email,
                    PASSWORD,
                    PHONE
                );
    }

    private String loginJson(
            String email,
            String password) {

        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(
                    email,
                    password
                );
    }

    private User registerUser() throws Exception {

        String email = uniqueEmail();

        mockMvc.perform(
                post("/api/auth/register")
                    .contentType(
                        MediaType.APPLICATION_JSON
                    )
                    .content(registerJson(email))
                )
                .andExpect(status().isCreated());

        return userRepository
                .findByEmail(email)
                .orElseThrow();
    }

    private MvcResult login(User user)
            throws Exception {

        return mockMvc.perform(
                post("/api/auth/login")
                    .contentType(
                        MediaType.APPLICATION_JSON
                    )
                    .content(
                        loginJson(
                            user.getEmail(),
                            PASSWORD
                        )
                    )
                )
                .andExpect(status().isOk())
                .andReturn();
    }

    private String readRefreshToken(
            MvcResult result) throws Exception {

        return JsonPath.read(
            result.getResponse()
                .getContentAsString(),
            "$.refreshToken"
        );
    }

    private String readAccessToken(
            MvcResult result) throws Exception {

        return JsonPath.read(
            result.getResponse()
                .getContentAsString(),
            "$.token"
        );
    }

    private String sha256(String rawToken)
            throws Exception {

        MessageDigest digest =
                MessageDigest.getInstance(
                    "SHA-256"
                );

        byte[] hash = digest.digest(
            rawToken.getBytes(
                StandardCharsets.UTF_8
            )
        );

        return HexFormat.of()
                .formatHex(hash);
    }

    private List<RefreshToken> findUserTokens(
            User user) {

        return refreshTokenRepository
                .findAllByUser_IdOrderByIdAsc(
                    user.getId()
                );
    }

    // ==========================================
    // TEST 01 - LOGIN RESPONSE
    // ==========================================

    @Test
    void test01_login_shouldReturnAccessAndRefreshToken()
            throws Exception {

        User user = registerUser();

        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(
                        MediaType.APPLICATION_JSON
                    )
                    .content(
                        loginJson(
                            user.getEmail(),
                            PASSWORD
                        )
                    )
                )
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$.message")
                        .value("Giris basarili")
                )
                .andExpect(
                    jsonPath("$.token").isNotEmpty()
                )
                .andExpect(
                    jsonPath("$.refreshToken")
                        .isNotEmpty()
                )
                .andExpect(
                    jsonPath("$.tokenType")
                        .value("Bearer")
                )
                .andExpect(
                    jsonPath("$.email")
                        .value(user.getEmail())
                )
                .andExpect(
                    jsonPath("$.role")
                        .value("CUSTOMER")
                )
                .andExpect(
                    jsonPath("$.passwordChangeRequired")
                        .value(false)
                )
                .andExpect(
                    jsonPath("$.password")
                        .doesNotExist()
                )
                .andExpect(
                    jsonPath("$.tokenHash")
                        .doesNotExist()
                );
    }

    // ==========================================
    // TEST 02 - REFRESH TOKEN PERSISTENCE
    // ==========================================

    @Test
    void test02_login_shouldPersistRefreshToken()
            throws Exception {

        User user = registerUser();

        login(user);

        List<RefreshToken> tokens =
                findUserTokens(user);

        assertEquals(1, tokens.size());

        RefreshToken token = tokens.get(0);

        assertNotNull(token.getId());

        assertEquals(
            user.getId(),
            token.getUser().getId()
        );

        assertNotNull(token.getFamilyId());

        assertNotNull(token.getCreatedAt());

        assertNotNull(token.getExpiresAt());
    }

    // ==========================================
    // TEST 03 - SHA-256 HASH
    // ==========================================

    @Test
    void test03_login_shouldStoreSha256Hash()
            throws Exception {

        User user = registerUser();

        MvcResult result = login(user);

        String rawToken =
                readRefreshToken(result);

        String expectedHash =
                sha256(rawToken);

        RefreshToken storedToken =
                refreshTokenRepository
                    .findByTokenHash(expectedHash)
                    .orElseThrow();

        assertEquals(
            expectedHash,
            storedToken.getTokenHash()
        );

        assertEquals(
            64,
            storedToken.getTokenHash().length()
        );

        assertTrue(
            storedToken.getTokenHash()
                .matches("^[a-f0-9]{64}$")
        );
    }

    // ==========================================
    // TEST 04 - RAW TOKEN SECURITY
    // ==========================================

    @Test
    void test04_login_shouldNotStoreRawRefreshToken()
            throws Exception {

        User user = registerUser();

        MvcResult result = login(user);

        String rawToken =
                readRefreshToken(result);

        RefreshToken storedToken =
                findUserTokens(user).get(0);

        assertNotEquals(
            rawToken,
            storedToken.getTokenHash()
        );

        assertFalse(
            refreshTokenRepository
                .findByTokenHash(rawToken)
                .isPresent()
        );
    }

    // ==========================================
    // TEST 05 - TOKEN FORMAT
    // ==========================================

    @Test
    void test05_login_shouldGenerateValidTokenFormat()
            throws Exception {

        User user = registerUser();

        MvcResult result = login(user);

        String accessToken =
                readAccessToken(result);

        String refreshToken =
                readRefreshToken(result);

        assertEquals(
            3,
            accessToken.split("\\.").length
        );

        assertEquals(
            43,
            refreshToken.length()
        );

        assertTrue(
            refreshToken.matches(
                "^[A-Za-z0-9_-]{43}$"
            )
        );

        assertNotEquals(
            accessToken,
            refreshToken
        );
    }

    // ==========================================
    // TEST 06 - MULTIPLE LOGIN SESSIONS
    // ==========================================

    @Test
    void test06_login_shouldCreateIndependentTokenFamilies()
            throws Exception {

        User user = registerUser();

        MvcResult firstLogin = login(user);

        MvcResult secondLogin = login(user);

        String firstRawToken =
                readRefreshToken(firstLogin);

        String secondRawToken =
                readRefreshToken(secondLogin);

        assertNotEquals(
            firstRawToken,
            secondRawToken
        );

        List<RefreshToken> tokens =
                findUserTokens(user);

        assertEquals(2, tokens.size());

        RefreshToken firstToken =
                tokens.get(0);

        RefreshToken secondToken =
                tokens.get(1);

        assertNotEquals(
            firstToken.getFamilyId(),
            secondToken.getFamilyId()
        );

        assertNotEquals(
            firstToken.getTokenHash(),
            secondToken.getTokenHash()
        );

        assertNull(firstToken.getRevokedAt());

        assertNull(secondToken.getRevokedAt());

        assertNull(firstToken.getUsedAt());

        assertNull(secondToken.getUsedAt());
    }

    // ==========================================
    // TEST 07 - INITIAL TOKEN STATE
    // ==========================================

    @Test
    void test07_login_shouldCreateUnusedAndUnrevokedToken()
            throws Exception {

        User user = registerUser();

        login(user);

        RefreshToken token =
                findUserTokens(user).get(0);

        assertNull(token.getUsedAt());

        assertNull(token.getRevokedAt());

        assertNull(token.getReplacedBy());

        assertNull(token.getRevocationReason());

        assertFalse(token.isUsed());

        assertFalse(token.isRevoked());

        assertFalse(token.hasReplacement());
    }

    // ==========================================
    // TEST 08 - TOKEN VERSION
    // ==========================================

    @Test
    void test08_login_shouldPersistCurrentTokenVersion()
            throws Exception {

        User user = registerUser();

        user.incrementTokenVersion();

        user.incrementTokenVersion();

        userRepository.saveAndFlush(user);

        login(user);

        RefreshToken token =
                findUserTokens(user).get(0);

        assertEquals(
            2L,
            user.getTokenVersion()
        );

        assertEquals(
            user.getTokenVersion(),
            token.getTokenVersion()
        );
    }

    // ==========================================
    // TEST 09 - EXPIRATION DURATIONS
    // ==========================================

    @Test
    void test09_login_shouldReturnCorrectExpiration()
            throws Exception {

        User user = registerUser();

        MvcResult result = login(user);

        Number expiresIn = JsonPath.read(
            result.getResponse()
                .getContentAsString(),
            "$.expiresIn"
        );

        Number refreshExpiresIn = JsonPath.read(
            result.getResponse()
                .getContentAsString(),
            "$.refreshExpiresIn"
        );

        assertEquals(
            accessTokenExpiration / 1000L,
            expiresIn.longValue()
        );

        long expectedRefreshSeconds =
                refreshTokenExpiration
                    .getSeconds();

        assertTrue(
            refreshExpiresIn.longValue()
                <= expectedRefreshSeconds
        );

        assertTrue(
            refreshExpiresIn.longValue()
                >= expectedRefreshSeconds - 10
        );

        RefreshToken token =
                findUserTokens(user).get(0);

        assertEquals(
            refreshTokenExpiration,
            Duration.between(
                token.getCreatedAt(),
                token.getExpiresAt()
            )
        );
    }

    // ==========================================
    // TEST 10 - WRONG PASSWORD
    // ==========================================

    @Test
    void test10_login_shouldNotCreateTokenForWrongPassword()
            throws Exception {

        User user = registerUser();

        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(
                        MediaType.APPLICATION_JSON
                    )
                    .content(
                        loginJson(
                            user.getEmail(),
                            "WrongPassword123!"
                        )
                    )
                )
                .andExpect(
                    status().isUnauthorized()
                )
                .andExpect(
                    jsonPath("$.code")
                        .value("INVALID_CREDENTIALS")
                )
                .andExpect(
                    jsonPath("$.token")
                        .doesNotExist()
                )
                .andExpect(
                    jsonPath("$.refreshToken")
                        .doesNotExist()
                );

        assertTrue(
            findUserTokens(user).isEmpty()
        );
    }

    // ==========================================
    // TEST 11 - INACTIVE ACCOUNT
    // ==========================================

    @Test
    void test11_login_shouldNotCreateTokenForInactiveUser()
            throws Exception {

        User user = registerUser();

        user.setActive(false);

        userRepository.saveAndFlush(user);

        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(
                        MediaType.APPLICATION_JSON
                    )
                    .content(
                        loginJson(
                            user.getEmail(),
                            PASSWORD
                        )
                    )
                )
                .andExpect(
                    status().isUnauthorized()
                )
                .andExpect(
                    jsonPath("$.code")
                        .value("INVALID_CREDENTIALS")
                );

        assertTrue(
            findUserTokens(user).isEmpty()
        );
    }

    // ==========================================
    // TEST 12 - PASSWORD CHANGE REQUIRED
    // ==========================================

    @Test
    void test12_login_shouldPreservePasswordChangeRequired()
            throws Exception {

        User user = registerUser();

        user.setPasswordChangeRequired(true);

        userRepository.saveAndFlush(user);

        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(
                        MediaType.APPLICATION_JSON
                    )
                    .content(
                        loginJson(
                            user.getEmail(),
                            PASSWORD
                        )
                    )
                )
                .andExpect(status().isOk())
                .andExpect(
                    jsonPath("$.passwordChangeRequired")
                        .value(true)
                )
                .andExpect(
                    jsonPath("$.token")
                        .isNotEmpty()
                )
                .andExpect(
                    jsonPath("$.refreshToken")
                        .isNotEmpty()
                );

        assertEquals(
            1,
            findUserTokens(user).size()
        );
    }

    // ==========================================
    // TEST 13 - CACHE CONTROL
    // ==========================================

    @Test
    void test13_login_shouldReturnNoStoreHeader()
            throws Exception {

        User user = registerUser();

        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(
                        MediaType.APPLICATION_JSON
                    )
                    .content(
                        loginJson(
                            user.getEmail(),
                            PASSWORD
                        )
                    )
                )
                .andExpect(status().isOk())
                .andExpect(
                    header().string(
                        HttpHeaders.CACHE_CONTROL,
                        "no-store"
                    )
                );
    }

    // ==========================================
    // TEST 14 - PRAGMA HEADER
    // ==========================================

    @Test
    void test14_login_shouldReturnNoCachePragmaHeader()
            throws Exception {

        User user = registerUser();

        mockMvc.perform(
                post("/api/auth/login")
                    .contentType(
                        MediaType.APPLICATION_JSON
                    )
                    .content(
                        loginJson(
                            user.getEmail(),
                            PASSWORD
                        )
                    )
                )
                .andExpect(status().isOk())
                .andExpect(
                    header().string(
                        HttpHeaders.PRAGMA,
                        "no-cache"
                    )
                );
    }
}