package com.berberapp.integration;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import com.jayway.jsonpath.JsonPath;
import com.berberapp.entity.RefreshToken;
import com.berberapp.enums.RefreshTokenRevocationReason;
import com.berberapp.repository.RefreshTokenRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@AutoConfigureMockMvc
@Timeout(value = 120, unit = TimeUnit.SECONDS)
class AuthRefreshFamilyIsolationIntegrationTest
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
    private static final int READY_TIMEOUT_SECONDS =
            15;
    private static final int START_TIMEOUT_SECONDS =
            30;
    private static final int REQUEST_TIMEOUT_SECONDS =
            60;
    private static final int SHUTDOWN_TIMEOUT_SECONDS =
            10;
    // ==========================================
    // DEPENDENCIES
    // ==========================================
    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private RefreshTokenRepository
            refreshTokenRepository;
    // ==========================================
    // 1. AYNI TOKEN ILE 2 PARALEL ISTEK
    // ==========================================
    @Test
    void shouldIsolateConcurrentReuseFromOtherFamily() throws Exception {
        String email = registerUser();
        verifyIsolation(login(email), login(email));
    }

    @Test
    void shouldIsolateConcurrentReuseFromOtherUser() throws Exception {
        verifyIsolation(registerAndLogin(), registerAndLogin());
    }

    @Test
    void shouldIsolateReuseOfOldestTokenInLongerChain() throws Exception {
        String email = registerUser();
        TokenPair a1 = login(email);
        TokenPair b1 = login(email);
        TokenPair a2 = rotateSuccessfully(a1);
        TokenPair a3 = rotateSuccessfully(a2);
        UUID familyA = findToken(a1.refreshToken()).getFamilyId();
        UUID familyB = findToken(b1.refreshToken()).getFamilyId();
        List<HttpResult> results = executeConcurrently(List.of(
            () -> refresh(a1.refreshToken()),
            () -> refresh(b1.refreshToken())
        ));
        assertInvalidRefreshResult(results.get(0));
        assertEquals(200, results.get(1).status());
        TokenPair b2 = parseTokenPair(results.get(1).body());
        assertSuccessfulRotation(b1.refreshToken(), b2.refreshToken());
        assertRevokedFamily(familyA, 3);
        assertInvalidRefreshResult(refresh(a3.refreshToken()));
        assertRevokedFamily(familyA, 3);
        assertHealthyFamily(familyB, 3, rotateSuccessfully(b2));
    }

    @Test
    void shouldRevokeTwoFamiliesIndependentlyAndPreserveThird() throws Exception {
        String email = registerUser();
        TokenPair a1 = login(email);
        TokenPair b1 = login(email);
        TokenPair c1 = login(email);
        TokenPair a2 = rotateSuccessfully(a1);
        TokenPair b2 = rotateSuccessfully(b1);
        UUID familyA = findToken(a1.refreshToken()).getFamilyId();
        UUID familyB = findToken(b1.refreshToken()).getFamilyId();
        UUID familyC = findToken(c1.refreshToken()).getFamilyId();
        assertEquals(3, java.util.Set.of(familyA, familyB, familyC).size());
        List<HttpResult> results = executeConcurrently(List.of(
            () -> refresh(a1.refreshToken()),
            () -> refresh(b1.refreshToken()),
            () -> refresh(c1.refreshToken())
        ));
        assertStatusCounts(results, 1, 2);
        assertInvalidRefreshResult(results.get(0));
        assertInvalidRefreshResult(results.get(1));
        assertEquals(200, results.get(2).status());
        TokenPair c2 = parseTokenPair(results.get(2).body());
        assertSuccessfulRotation(c1.refreshToken(), c2.refreshToken());
        assertRevokedFamily(familyA, 2);
        assertRevokedFamily(familyB, 2);
        assertInvalidRefreshResult(refresh(a2.refreshToken()));
        assertInvalidRefreshResult(refresh(b2.refreshToken()));
        assertHealthyFamily(familyC, 3, rotateSuccessfully(c2));
        assertRevokedFamily(familyA, 2);
        assertRevokedFamily(familyB, 2);
    }

    private void verifyIsolation(TokenPair a1, TokenPair b1) throws Exception {
        UUID familyA = findToken(a1.refreshToken()).getFamilyId();
        UUID familyB = findToken(b1.refreshToken()).getFamilyId();
        assertNotEquals(familyA, familyB);
        List<HttpResult> results = executeConcurrently(List.of(
            () -> refresh(a1.refreshToken()),
            () -> refresh(a1.refreshToken()),
            () -> refresh(b1.refreshToken())
        ));
        assertStatusCounts(results, 2, 1);
        List<HttpResult> aResults = results.subList(0, 2);
        assertStatusCounts(aResults, 1, 1);
        for (HttpResult result : aResults) {
            if (result.status() == 401) assertInvalidRefreshResult(result);
        }
        TokenPair a2 = parseTokenPair(findSuccessfulResult(aResults).body());
        assertEquals(200, results.get(2).status());
        TokenPair b2 = parseTokenPair(results.get(2).body());
        assertSuccessfulRotation(b1.refreshToken(), b2.refreshToken());
        assertRevokedFamily(familyA, 2);
        assertEquals(familyA, findToken(a2.refreshToken()).getFamilyId());
        assertInvalidRefreshResult(refresh(a2.refreshToken()));
        assertHealthyFamily(familyB, 3, rotateSuccessfully(b2));
        assertRevokedFamily(familyA, 2);
    }

    private TokenPair rotateSuccessfully(TokenPair previous) throws Exception {
        HttpResult result = refresh(previous.refreshToken());
        assertEquals(200, result.status());
        return parseTokenPair(result.body());
    }

    private void assertRevokedFamily(UUID familyId, int expectedSize) {
        List<RefreshToken> family = findFamily(familyId);
        assertEquals(expectedSize, family.size());
        assertFamilyRevoked(family);
    }

    private void assertHealthyFamily(UUID familyId, int expectedSize,
                                     TokenPair latest) throws Exception {
        List<RefreshToken> family = findFamily(familyId);
        assertEquals(expectedSize, family.size());
        assertTrue(family.stream().noneMatch(RefreshToken::isRevoked));
        assertEquals(1L, family.stream().filter(t -> !t.isUsed()).count());
        RefreshToken token = findToken(latest.refreshToken());
        assertEquals(familyId, token.getFamilyId());
        assertFalse(token.isUsed());
        assertFalse(token.isRevoked());
    }

    private List<HttpResult> executeConcurrently(
            List<Callable<HttpResult>> tasks)
            throws Exception {
        int taskCount =
                tasks.size();
        assertTrue(taskCount > 0);
        ExecutorService executor =
                Executors.newFixedThreadPool(
                    taskCount
                );
        CountDownLatch readyLatch =
                new CountDownLatch(taskCount);
        CountDownLatch startLatch =
                new CountDownLatch(1);
        List<Future<HttpResult>> futures =
                new ArrayList<>();
        try {
            // Tum worker thread'leri hazirla.
            for (Callable<HttpResult> task : tasks) {
                Future<HttpResult> future =
                        executor.submit(() -> {
                            readyLatch.countDown();
                            boolean started =
                                    startLatch.await(
                                        START_TIMEOUT_SECONDS,
                                        TimeUnit.SECONDS
                                    );
                            if (!started) {
                                throw new IllegalStateException(
                                    "Concurrent start timeout"
                                );
                            }
                            return task.call();
                        });
                futures.add(future);
            }
            // Butun worker'larin hazir olmasini bekle.
            boolean allWorkersReady =
                    readyLatch.await(
                        READY_TIMEOUT_SECONDS,
                        TimeUnit.SECONDS
                    );
            assertTrue(
                allWorkersReady,
                "Concurrent workers could not start"
            );
            // Butun isteklere ayni anda izin ver.
            startLatch.countDown();
            List<HttpResult> results =
                    new ArrayList<>();
            // Tum istekler icin ortak timeout.
            long deadline =
                    System.nanoTime()
                    + TimeUnit.SECONDS.toNanos(
                        REQUEST_TIMEOUT_SECONDS
                    );
            for (Future<HttpResult> future : futures) {
                long remainingNanos =
                        deadline - System.nanoTime();
                assertTrue(
                    remainingNanos > 0,
                    "Concurrent request deadline exceeded"
                );
                HttpResult result =
                        future.get(
                            remainingNanos,
                            TimeUnit.NANOSECONDS
                        );
                results.add(result);
            }
            return results;
        } finally {
            // Basarisiz test durumunda da
            // bekleyen thread'leri serbest birak.
            startLatch.countDown();
            for (Future<HttpResult> future : futures) {
                if (!future.isDone()) {
                    future.cancel(true);
                }
            }
            executor.shutdownNow();
            boolean terminated =
                    executor.awaitTermination(
                        SHUTDOWN_TIMEOUT_SECONDS,
                        TimeUnit.SECONDS
                    );
            assertTrue(
                terminated,
                "Concurrent executor did not terminate"
            );
        }
    }
    // ==========================================
    // HELPER - STATUS COUNTS
    // ==========================================
    private void assertStatusCounts(
            List<HttpResult> results,
            long expectedSuccessCount,
            long expectedUnauthorizedCount) {
        long successCount =
                results.stream()
                    .filter(result ->
                        result.status() == 200)
                    .count();
        long unauthorizedCount =
                results.stream()
                    .filter(result ->
                        result.status() == 401)
                    .count();
        List<Integer> statuses =
                results.stream()
                    .map(HttpResult::status)
                    .toList();
        assertEquals(
            expectedSuccessCount,
            successCount,
            "Unexpected success count. Statuses: "
                + statuses
        );
        assertEquals(
            expectedUnauthorizedCount,
            unauthorizedCount,
            "Unexpected unauthorized count. Statuses: "
                + statuses
        );
        assertEquals(
            (long) results.size(),
            successCount + unauthorizedCount,
            "Unexpected HTTP status. Statuses: "
                + statuses
        );
    }
    // ==========================================
    // HELPER - SUCCESSFUL RESULT
    // ==========================================
    private HttpResult findSuccessfulResult(
            List<HttpResult> results) {
        return results.stream()
            .filter(result ->
                result.status() == 200)
            .findFirst()
            .orElseThrow(() ->
                new AssertionError(
                    "Successful rotation not found"
                )
            );
    }
    // ==========================================
    // HELPER - FAMILY REVOCATION
    // ==========================================
    private void assertFamilyRevoked(
            List<RefreshToken> family) {
        assertFalse(family.isEmpty());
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
    // HELPER - SUCCESSFUL ROTATION
    // ==========================================
    private void assertSuccessfulRotation(
            String previousRawToken,
            String replacementRawToken)
            throws Exception {
        RefreshToken previousToken =
                findToken(previousRawToken);
        RefreshToken replacementToken =
                findToken(replacementRawToken);
        assertNotEquals(
            previousRawToken,
            replacementRawToken
        );
        assertTrue(previousToken.isUsed());
        assertNotNull(previousToken.getUsedAt());
        assertFalse(previousToken.isRevoked());
        assertTrue(previousToken.hasReplacement());
        assertFalse(replacementToken.isUsed());
        assertFalse(replacementToken.isRevoked());
        assertFalse(replacementToken.hasReplacement());
        assertEquals(
            previousToken.getFamilyId(),
            replacementToken.getFamilyId()
        );
        assertEquals(
            previousToken.getExpiresAt(),
            replacementToken.getExpiresAt()
        );
        assertEquals(
            previousToken.getTokenVersion(),
            replacementToken.getTokenVersion()
        );
        assertEquals(
            replacementToken.getId(),
            previousToken.getReplacedBy().getId()
        );
        List<RefreshToken> family =
                findFamily(
                    previousToken.getFamilyId()
                );
        assertEquals(2, family.size());
        long activeTokenCount =
                family.stream()
                    .filter(token ->
                        !token.isUsed()
                        && !token.isRevoked())
                    .count();
        assertEquals(1L, activeTokenCount);
    }
    // ==========================================
    // HELPER - INVALID REFRESH RESULT
    // ==========================================
    private void assertInvalidRefreshResult(
            HttpResult result) {
        assertEquals(
            401,
            result.status()
        );
        String errorCode =
                JsonPath.read(
                    result.body(),
                    "$.code"
                );
        assertEquals(
            INVALID_REFRESH_CODE,
            errorCode
        );
    }
    // ==========================================
    // HELPER - REGISTER AND LOGIN
    // ==========================================
    private TokenPair registerAndLogin()
            throws Exception {
        return login(registerUser());
    }
    // ==========================================
    // HELPER - REGISTER USER
    // ==========================================
    private String registerUser()
            throws Exception {
        String email =
                "concurrency-"
                + UUID.randomUUID()
                + "@example.com";
        String request = """
            {
                "name": "Concurrency Test User",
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
        HttpResult result =
                performLogin(email);
        assertEquals(
            200,
            result.status()
        );
        return parseTokenPair(
            result.body()
        );
    }
    // ==========================================
    // HELPER - PERFORM LOGIN
    // ==========================================
    private HttpResult performLogin(String email)
            throws Exception {
        String request = """
            {
                "email": "%s",
                "password": "%s"
            }
            """.formatted(email, PASSWORD);
        MvcResult result =
                mockMvc.perform(
                    post(LOGIN_PATH)
                        .contentType(
                            MediaType.APPLICATION_JSON)
                        .content(request))
                    .andReturn();
        if (result.getResponse().getStatus() >= 500) {
            Exception failure = result.getResolvedException();
            System.err.println("HTTP STATUS: " + result.getResponse().getStatus());
            if (failure != null) {
                failure.printStackTrace(System.err);
            } else {
                System.err.println("No resolved MVC exception; inspect server logs.");
            }
        }
        return new HttpResult(
            result.getResponse().getStatus(),
            result.getResponse().getContentAsString()
        );
    }
    // ==========================================
    // HELPER - REFRESH REQUEST
    // ==========================================
    private HttpResult refresh(String rawToken)
            throws Exception {
        String request = """
            {
                "refreshToken": "%s"
            }
            """.formatted(rawToken);
        MvcResult result =
                mockMvc.perform(
                    post(REFRESH_PATH)
                        .contentType(
                            MediaType.APPLICATION_JSON)
                        .content(request))
                    .andReturn();
        if (result.getResponse().getStatus() >= 500) {
            Exception failure = result.getResolvedException();
            System.err.println("HTTP STATUS: " + result.getResponse().getStatus());
            if (failure != null) {
                failure.printStackTrace(System.err);
            } else {
                System.err.println("No resolved MVC exception; inspect server logs.");
            }
        }
        return new HttpResult(
            result.getResponse().getStatus(),
            result.getResponse().getContentAsString()
        );
    }
    // ==========================================
    // HELPER - PARSE TOKEN PAIR
    // ==========================================
    private TokenPair parseTokenPair(
            String response) {
        String accessToken =
                JsonPath.read(
                    response,
                    "$.token"
                );
        String refreshToken =
                JsonPath.read(
                    response,
                    "$.refreshToken"
                );
        assertNotNull(accessToken);
        assertNotNull(refreshToken);
        assertFalse(accessToken.isBlank());
        assertFalse(refreshToken.isBlank());
        assertEquals(
            43,
            refreshToken.length()
        );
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
                    "Refresh token record not found"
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
                MessageDigest.getInstance(
                    "SHA-256"
                );
        byte[] hash =
                digest.digest(
                    rawToken.getBytes(
                        StandardCharsets.UTF_8)
                );
        return HexFormat.of()
                .formatHex(hash);
    }
    // ==========================================
    // INTERNAL HTTP RESULT
    // ==========================================
    private record HttpResult(
        int status,
        String body
    ) {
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
