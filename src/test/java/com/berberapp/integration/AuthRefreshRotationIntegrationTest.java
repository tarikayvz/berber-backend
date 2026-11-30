package com.berberapp.integration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

import com.berberapp.entity.RefreshToken;

import com.berberapp.enums.RefreshTokenRevocationReason;

import com.berberapp.repository.RefreshTokenRepository;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class AuthRefreshRotationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String REGISTER_PATH =
            "/api/auth/register";

    private static final String LOGIN_PATH =
            "/api/auth/login";

    private static final String REFRESH_PATH =
            "/api/auth/refresh";

    private static final String PASSWORD =
            "TestPassword123!";

    private static final String INVALID_REFRESH_CODE =
            "INVALID_REFRESH_TOKEN";

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private RefreshTokenRepository
            refreshTokenRepository;

    @Value("${jwt.expiration}")
    private long accessTokenExpiration;

    // ==========================================
    // 1. ACCESS TOKEN OLMADAN REFRESH
    // ==========================================

    @Test
    void shouldRefreshWithoutAccessToken()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        refresh(initialTokens.refreshToken())

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.token").isNotEmpty())

            .andExpect(
                jsonPath("$.refreshToken").isNotEmpty());
    }

    // ==========================================
    // 2. GECERSIZ ACCESS TOKEN ILE REFRESH
    // ==========================================

    @Test
    void shouldRefreshWithInvalidAccessTokenHeader()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        mockMvc.perform(

            post(REFRESH_PATH)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer invalid-access-token")

                .contentType(
                    MediaType.APPLICATION_JSON)

                .content(refreshJson(
                    initialTokens.refreshToken())))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.token").isNotEmpty())

            .andExpect(
                jsonPath("$.refreshToken").isNotEmpty());
    }

    // ==========================================
    // 3. RESPONSE ALANLARI
    // ==========================================

    @Test
    void shouldReturnExpectedRefreshResponse()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        refresh(initialTokens.refreshToken())

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.message")
                .value("Token yenilendi"))

            .andExpect(jsonPath("$.token")
                .isNotEmpty())

            .andExpect(jsonPath("$.refreshToken")
                .isNotEmpty())

            .andExpect(jsonPath("$.tokenType")
                .value("Bearer"))

            .andExpect(jsonPath("$.expiresIn")
                .value((int)
                    (accessTokenExpiration / 1000L)))

            .andExpect(jsonPath("$.refreshExpiresIn")
                .isNumber())

            .andExpect(jsonPath(
                "$.passwordChangeRequired")
                .value(false))

            .andExpect(jsonPath("$.password")
                .doesNotExist())

            .andExpect(jsonPath("$.tokenHash")
                .doesNotExist());
    }

    // ==========================================
    // 4. YENI REFRESH TOKEN URETIMI
    // ==========================================

    @Test
    void shouldGenerateDifferentRefreshToken()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        TokenPair rotatedTokens =
                rotate(initialTokens.refreshToken());

        assertNotEquals(

            initialTokens.refreshToken(),

            rotatedTokens.refreshToken()
        );

        assertEquals(
            43,
            rotatedTokens.refreshToken().length()
        );

        assertTrue(

            rotatedTokens.refreshToken()

                .matches("^[A-Za-z0-9_-]+$")
        );
    }

    // ==========================================
    // 5. ESKI TOKEN KULLANILDI OLARAK ISARETLENIR
    // ==========================================

    @Test
    void shouldMarkPreviousTokenAsUsed()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        rotate(initialTokens.refreshToken());

        RefreshToken previousToken =
                findToken(initialTokens.refreshToken());

        assertTrue(previousToken.isUsed());

        assertNotNull(previousToken.getUsedAt());

        assertFalse(previousToken.isRevoked());

        assertNull(previousToken.getRevokedAt());
    }

    // ==========================================
    // 6. REPLACEMENT ILISKISI
    // ==========================================

    @Test
    void shouldLinkPreviousTokenToReplacement()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        TokenPair rotatedTokens =
                rotate(initialTokens.refreshToken());

        RefreshToken previousToken =
                findToken(initialTokens.refreshToken());

        RefreshToken replacementToken =
                findToken(rotatedTokens.refreshToken());

        assertTrue(previousToken.hasReplacement());

        assertNotNull(previousToken.getReplacedBy());

        assertEquals(

            replacementToken.getId(),

            previousToken.getReplacedBy().getId()
        );

        assertFalse(replacementToken.hasReplacement());

        assertFalse(replacementToken.isUsed());

        assertFalse(replacementToken.isRevoked());
    }

    // ==========================================
    // 7. FAMILY ID KORUNUR
    // ==========================================

    @Test
    void shouldPreserveTokenFamily()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        TokenPair rotatedTokens =
                rotate(initialTokens.refreshToken());

        RefreshToken previousToken =
                findToken(initialTokens.refreshToken());

        RefreshToken replacementToken =
                findToken(rotatedTokens.refreshToken());

        assertEquals(

            previousToken.getFamilyId(),

            replacementToken.getFamilyId()
        );

        List<RefreshToken> family =
                findFamily(previousToken.getFamilyId());

        assertEquals(2, family.size());
    }

    // ==========================================
    // 8. MUTLAK EXPIRATION TARIHI KORUNUR
    // ==========================================

    @Test
    void shouldPreserveAbsoluteExpiration()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        TokenPair rotatedTokens =
                rotate(initialTokens.refreshToken());

        RefreshToken previousToken =
                findToken(initialTokens.refreshToken());

        RefreshToken replacementToken =
                findToken(rotatedTokens.refreshToken());

        assertEquals(

            previousToken.getExpiresAt(),

            replacementToken.getExpiresAt()
        );

        assertFalse(

            replacementToken.getCreatedAt()

                .isBefore(previousToken.getCreatedAt())
        );
    }

    // ==========================================
    // 9. TOKEN VERSION KORUNUR
    // ==========================================

    @Test
    void shouldPreserveTokenVersion()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        TokenPair rotatedTokens =
                rotate(initialTokens.refreshToken());

        RefreshToken previousToken =
                findToken(initialTokens.refreshToken());

        RefreshToken replacementToken =
                findToken(rotatedTokens.refreshToken());

        assertEquals(

            previousToken.getTokenVersion(),

            replacementToken.getTokenVersion()
        );
    }

    // ==========================================
    // 10. ARKA ARKAYA ROTATION
    // ==========================================

    @Test
    void shouldSupportSequentialRotations()
            throws Exception {

        TokenPair first =
                registerAndLogin();

        TokenPair second =
                rotate(first.refreshToken());

        TokenPair third =
                rotate(second.refreshToken());

        RefreshToken firstToken =
                findToken(first.refreshToken());

        RefreshToken secondToken =
                findToken(second.refreshToken());

        RefreshToken thirdToken =
                findToken(third.refreshToken());

        assertTrue(firstToken.isUsed());

        assertTrue(secondToken.isUsed());

        assertFalse(thirdToken.isUsed());

        assertFalse(thirdToken.isRevoked());

        assertEquals(

            firstToken.getFamilyId(),

            secondToken.getFamilyId()
        );

        assertEquals(

            secondToken.getFamilyId(),

            thirdToken.getFamilyId()
        );

        assertEquals(

            firstToken.getExpiresAt(),

            thirdToken.getExpiresAt()
        );

        List<RefreshToken> family =
                findFamily(firstToken.getFamilyId());

        assertEquals(3, family.size());

        long unusedAndUnrevokedCount =
                family.stream()

                    .filter(token ->
                        !token.isUsed()
                        && !token.isRevoked())

                    .count();

        assertEquals(1L, unusedAndUnrevokedCount);
    }

    // ==========================================
    // 11. TOKEN REUSE TESPITI
    // ==========================================

    @Test
    void shouldRejectPreviouslyUsedToken()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        rotate(initialTokens.refreshToken());

        assertInvalidRefreshToken(
            initialTokens.refreshToken()
        );
    }

    // ==========================================
    // 12. REUSE REVOCATION COMMIT KONTROLU
    // ==========================================

    @Test
    void shouldCommitFamilyRevocationOnTokenReuse()
            throws Exception {

        TokenPair first =
                registerAndLogin();

        TokenPair second =
                rotate(first.refreshToken());

        rotate(second.refreshToken());

        UUID familyId =
                findToken(first.refreshToken())
                    .getFamilyId();

        assertInvalidRefreshToken(
            first.refreshToken()
        );

        // HTTP 401 sonrasinda veritabani
        // yeniden sorgulaniyor.
        //
        // Revocation islemleri rollback
        // olmamis olmalidir.

        List<RefreshToken> family =
                findFamily(familyId);

        assertEquals(3, family.size());

        for (RefreshToken token : family) {

            assertTrue(token.isRevoked());

            assertNotNull(token.getRevokedAt());

            assertEquals(

                RefreshTokenRevocationReason.TOKEN_REUSE,

                token.getRevocationReason()
            );
        }
    }

    // ==========================================
    // 13. REVOKED TOKEN REDDEDILIR
    // ==========================================

    @Test
    void shouldRejectRevokedReplacementToken()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        TokenPair rotatedTokens =
                rotate(initialTokens.refreshToken());

        UUID familyId =
                findToken(initialTokens.refreshToken())
                    .getFamilyId();

        assertInvalidRefreshToken(
            initialTokens.refreshToken()
        );

        assertInvalidRefreshToken(
            rotatedTokens.refreshToken()
        );

        RefreshToken replacementToken =
                findToken(rotatedTokens.refreshToken());

        assertTrue(replacementToken.isRevoked());

        assertFalse(replacementToken.isUsed());

        assertEquals(

            2,

            findFamily(familyId).size()
        );
    }

    // ==========================================
    // 14. DIGER TOKEN AILELERI KORUNUR
    // ==========================================

    @Test
    void shouldNotRevokeOtherTokenFamilies()
            throws Exception {

        String email =
                registerUser();

        // Ayni kullanici iki farkli
        // cihazdan login oluyor.

        TokenPair firstDevice =
                login(email);

        TokenPair secondDevice =
                login(email);

        RefreshToken firstDeviceToken =
                findToken(firstDevice.refreshToken());

        RefreshToken secondDeviceToken =
                findToken(secondDevice.refreshToken());

        assertNotEquals(

            firstDeviceToken.getFamilyId(),

            secondDeviceToken.getFamilyId()
        );

        rotate(firstDevice.refreshToken());

        // Birinci cihazda token reuse.

        assertInvalidRefreshToken(
            firstDevice.refreshToken()
        );

        // Ikinci cihazin tokeni etkilenmemeli.

        RefreshToken unaffectedToken =
                findToken(secondDevice.refreshToken());

        assertFalse(unaffectedToken.isRevoked());

        assertFalse(unaffectedToken.isUsed());

        // Ikinci cihaz refresh yapabilmeli.

        TokenPair secondDeviceReplacement =
                rotate(secondDevice.refreshToken());

        RefreshToken replacementToken =
                findToken(
                    secondDeviceReplacement.refreshToken()
                );

        assertEquals(

            secondDeviceToken.getFamilyId(),

            replacementToken.getFamilyId()
        );

        assertFalse(replacementToken.isRevoked());
    }

    // ==========================================
    // 15. BOS REFRESH TOKEN
    // ==========================================

    @Test
    void shouldRejectBlankRefreshToken()
            throws Exception {

        refresh("")

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("VALIDATION_ERROR"));
    }

    // ==========================================
    // 16. EKSIK REFRESH TOKEN
    // ==========================================

    @Test
    void shouldRejectMissingRefreshToken()
            throws Exception {

        mockMvc.perform(

            post(REFRESH_PATH)

                .contentType(
                    MediaType.APPLICATION_JSON)

                .content("{}"))

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("VALIDATION_ERROR"));
    }

    // ==========================================
    // 17. HATALI TOKEN FORMATI
    // ==========================================

    @Test
    void shouldRejectInvalidTokenFormat()
            throws Exception {

        refresh("abc123")

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("VALIDATION_ERROR"));
    }

    // ==========================================
    // 18. KAYITLI OLMAYAN TOKEN
    // ==========================================

    @Test
    void shouldRejectUnknownRefreshToken()
            throws Exception {

        String unknownToken =
                "A".repeat(43);

        assertInvalidRefreshToken(unknownToken);
    }

    // ==========================================
    // 19. HASH TOKEN OLARAK KULLANILAMAZ
    // ==========================================

    @Test
    void shouldRejectStoredHashAsRefreshToken()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        RefreshToken storedToken =
                findToken(initialTokens.refreshToken());

        String storedHash =
                storedToken.getTokenHash();

        assertEquals(64, storedHash.length());

        assertInvalidRefreshToken(storedHash);

        // Hash ile yapilan gecersiz istek,
        // gercek refresh tokeni etkilememeli.

        RefreshToken unchangedToken =
                findToken(initialTokens.refreshToken());

        assertFalse(unchangedToken.isUsed());

        assertFalse(unchangedToken.isRevoked());

        // Gercek token halen kullanilabilir.

        rotate(initialTokens.refreshToken());
    }

    // ==========================================
    // 20. CACHE CONTROL VE PRAGMA
    // ==========================================

    @Test
    void shouldPreventCachingOfRefreshResponse()
            throws Exception {

        TokenPair initialTokens =
                registerAndLogin();

        refresh(initialTokens.refreshToken())

            .andExpect(status().isOk())

            .andExpect(header().string(

                HttpHeaders.CACHE_CONTROL,

                "no-store"
            ))

            .andExpect(header().string(

                HttpHeaders.PRAGMA,

                "no-cache"
            ));
    }

    // ==========================================
    // HELPER - REGISTER AND LOGIN
    // ==========================================

    private TokenPair registerAndLogin()
            throws Exception {

        String email =
                registerUser();

        return login(email);
    }

    // ==========================================
    // HELPER - REGISTER
    // ==========================================

    private String registerUser()
            throws Exception {

        String email =

            "rotation-" + UUID.randomUUID()

            + "@example.com";

        String request = """
            {
                "name": "Rotation Test User",
                "email": "%s",
                "password": "%s",
                "phone": "05551234567"
            }
            """.formatted(email, PASSWORD);

        mockMvc.perform(

            post(REGISTER_PATH)

                .contentType(
                    MediaType.APPLICATION_JSON)

                .content(request))

            .andExpect(status().isCreated());

        return email;
    }

    // ==========================================
    // HELPER - LOGIN
    // ==========================================

    private TokenPair login(String email)
            throws Exception {

        String request = """
            {
                "email": "%s",
                "password": "%s"
            }
            """.formatted(email, PASSWORD);

        String response = mockMvc.perform(

            post(LOGIN_PATH)

                .contentType(
                    MediaType.APPLICATION_JSON)

                .content(request))

            .andExpect(status().isOk())

            .andReturn()

            .getResponse()

            .getContentAsString();

        return parseTokenPair(response);
    }

    // ==========================================
    // HELPER - REFRESH REQUEST
    // ==========================================

    private ResultActions refresh(String rawToken)
            throws Exception {

        return mockMvc.perform(

            post(REFRESH_PATH)

                .contentType(
                    MediaType.APPLICATION_JSON)

                .content(refreshJson(rawToken))
        );
    }

    // ==========================================
    // HELPER - ROTATE
    // ==========================================

    private TokenPair rotate(String rawToken)
            throws Exception {

        String response = refresh(rawToken)

            .andExpect(status().isOk())

            .andReturn()

            .getResponse()

            .getContentAsString();

        return parseTokenPair(response);
    }

    // ==========================================
    // HELPER - INVALID REFRESH TOKEN
    // ==========================================

    private void assertInvalidRefreshToken(
            String rawToken)
            throws Exception {

        refresh(rawToken)

            .andExpect(status().isUnauthorized())

            .andExpect(jsonPath("$.code")
                .value(INVALID_REFRESH_CODE))

            .andExpect(jsonPath("$.token")
                .doesNotExist())

            .andExpect(jsonPath("$.refreshToken")
                .doesNotExist());
    }

    // ==========================================
    // HELPER - REFRESH JSON
    // ==========================================

    private String refreshJson(String rawToken) {

        return """
            {
                "refreshToken": "%s"
            }
            """.formatted(rawToken);
    }

    // ==========================================
    // HELPER - PARSE TOKEN PAIR
    // ==========================================

    private TokenPair parseTokenPair(
            String response) {

        String accessToken =
                JsonPath.read(response, "$.token");

        String refreshToken =
                JsonPath.read(
                    response,
                    "$.refreshToken"
                );

        assertNotNull(accessToken);

        assertNotNull(refreshToken);

        assertFalse(accessToken.isBlank());

        assertFalse(refreshToken.isBlank());

        return new TokenPair(
            accessToken,
            refreshToken
        );
    }

    // ==========================================
    // HELPER - FIND TOKEN
    // ==========================================

    private RefreshToken findToken(
            String rawToken)
            throws Exception {

        String tokenHash =
                sha256(rawToken);

        return refreshTokenRepository

            .findByTokenHash(tokenHash)

            .orElseThrow(() ->

                new AssertionError(
                    "Refresh token kaydi bulunamadi"
                )
            );
    }

    // ==========================================
    // HELPER - FIND FAMILY
    // ==========================================

    private List<RefreshToken> findFamily(
            UUID familyId) {

        return refreshTokenRepository

            .findAllByFamilyIdOrderByIdAsc(
                familyId
            );
    }

    // ==========================================
    // HELPER - SHA256
    // ==========================================

    private String sha256(String rawToken)
            throws Exception {

        MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

        byte[] hash = digest.digest(

            rawToken.getBytes(
                StandardCharsets.UTF_8)
        );

        return HexFormat.of().formatHex(hash);
    }

    // ==========================================
    // INTERNAL TOKEN PAIR
    // ==========================================

    private record TokenPair(

        String accessToken,

        String refreshToken

    ) {
    }
}