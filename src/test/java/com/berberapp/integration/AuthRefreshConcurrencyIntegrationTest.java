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
class AuthRefreshConcurrencyIntegrationTest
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
    void shouldAllowOnlyOneRotationWithTwoRequests()
            throws Exception {
        assertConcurrentReuseScenario(2);
    }
    // ==========================================
    // 2. AYNI TOKEN ILE 5 PARALEL ISTEK
    // ==========================================
    @Test
    void shouldAllowOnlyOneRotationWithFiveRequests()
            throws Exception {
        assertConcurrentReuseScenario(5);
    }
    // ==========================================
    // 3. AYNI TOKEN ILE 10 PARALEL ISTEK
    // ==========================================
    @Test
    void shouldAllowOnlyOneRotationWithTenRequests()
            throws Exception {
        assertConcurrentReuseScenario(10);
    }
    // ==========================================
    // 4. PARALEL REUSE SONRASI AILE IPTALI
    // ==========================================
    @Test
    void shouldRevokeEntireFamilyAfterConcurrentReuse()
            throws Exception {
        TokenPair initialTokens =
                registerAndLogin();
        UUID familyId =
                findToken(initialTokens.refreshToken())
                    .getFamilyId();
        List<HttpResult> results =
                executeConcurrentRefreshes(
                    initialTokens.refreshToken(),
                    2
                );
        assertStatusCounts(results, 1, 1);
        List<RefreshToken> family =
                findFamily(familyId);
        assertEquals(2, family.size());
        assertFamilyRevoked(family);
        RefreshToken previousToken =
                findToken(initialTokens.refreshToken());
        assertTrue(previousToken.isUsed());
        assertNotNull(previousToken.getUsedAt());
        assertTrue(previousToken.hasReplacement());
        assertNotNull(previousToken.getReplacedBy());
        HttpResult successfulResult =
                findSuccessfulResult(results);
        TokenPair rotatedTokens =
                parseTokenPair(successfulResult.body());
        RefreshToken replacementToken =
                findToken(rotatedTokens.refreshToken());
        assertEquals(
            replacementToken.getId(),
            previousToken.getReplacedBy().getId()
        );
        assertFalse(replacementToken.isUsed());
        assertTrue(replacementToken.isRevoked());
    }
    // ==========================================
    // 5. PARALEL REUSE SONRASI YENI TOKEN
    //    KULLANILAMAMALI
    // ==========================================
    @Test
    void shouldRejectReplacementAfterConcurrentReuse()
            throws Exception {
        TokenPair initialTokens =
                registerAndLogin();
        UUID familyId =
                findToken(initialTokens.refreshToken())
                    .getFamilyId();
        List<HttpResult> results =
                executeConcurrentRefreshes(
                    initialTokens.refreshToken(),
                    2
                );
        assertStatusCounts(results, 1, 1);
        HttpResult successfulResult =
                findSuccessfulResult(results);
        TokenPair rotatedTokens =
                parseTokenPair(successfulResult.body());
        HttpResult replacementAttempt =
                refresh(rotatedTokens.refreshToken());
        assertInvalidRefreshResult(
            replacementAttempt
        );
        HttpResult originalAttempt =
                refresh(initialTokens.refreshToken());
        assertInvalidRefreshResult(
            originalAttempt
        );
        List<RefreshToken> family =
                findFamily(familyId);
        // Yeni bir token olusturulmamali.
        assertEquals(2, family.size());
        assertFamilyRevoked(family);
    }
    // ==========================================
    // 6. AYNI KULLANICI FARKLI TOKEN AILELERI
    // ==========================================
    @Test
    void shouldRefreshDifferentFamiliesOfSameUser()
            throws Exception {
        String email =
                registerUser();
        TokenPair firstDevice =
                login(email);
        TokenPair secondDevice =
                login(email);
        UUID firstFamilyId =
                findToken(firstDevice.refreshToken())
                    .getFamilyId();
        UUID secondFamilyId =
                findToken(secondDevice.refreshToken())
                    .getFamilyId();
        assertNotEquals(
            firstFamilyId,
            secondFamilyId
        );
        List<Callable<HttpResult>> tasks =
                List.of(
                    () -> refresh(
                        firstDevice.refreshToken()),
                    () -> refresh(
                        secondDevice.refreshToken())
                );
        List<HttpResult> results =
                executeConcurrently(tasks);
        assertStatusCounts(results, 2, 0);
        TokenPair firstReplacement =
                parseTokenPair(
                    results.get(0).body()
                );
        TokenPair secondReplacement =
                parseTokenPair(
                    results.get(1).body()
                );
        assertSuccessfulRotation(
            firstDevice.refreshToken(),
            firstReplacement.refreshToken()
        );
        assertSuccessfulRotation(
            secondDevice.refreshToken(),
            secondReplacement.refreshToken()
        );
        assertEquals(
            firstFamilyId,
            findToken(
                firstReplacement.refreshToken()
            ).getFamilyId()
        );
        assertEquals(
            secondFamilyId,
            findToken(
                secondReplacement.refreshToken()
            ).getFamilyId()
        );
        assertNotEquals(
            firstReplacement.refreshToken(),
            secondReplacement.refreshToken()
        );
    }
    // ==========================================
    // 7. FARKLI KULLANICILAR PARALEL REFRESH
    // ==========================================
    @Test
    void shouldRefreshDifferentUsersConcurrently()
            throws Exception {
        TokenPair firstUser =
                registerAndLogin();
        TokenPair secondUser =
                registerAndLogin();
        UUID firstFamilyId =
                findToken(firstUser.refreshToken())
                    .getFamilyId();
        UUID secondFamilyId =
                findToken(secondUser.refreshToken())
                    .getFamilyId();
        assertNotEquals(
            firstFamilyId,
            secondFamilyId
        );
        List<Callable<HttpResult>> tasks =
                List.of(
                    () -> refresh(
                        firstUser.refreshToken()),
                    () -> refresh(
                        secondUser.refreshToken())
                );
        List<HttpResult> results =
                executeConcurrently(tasks);
        assertStatusCounts(results, 2, 0);
        TokenPair firstReplacement =
                parseTokenPair(
                    results.get(0).body()
                );
        TokenPair secondReplacement =
                parseTokenPair(
                    results.get(1).body()
                );
        assertSuccessfulRotation(
            firstUser.refreshToken(),
            firstReplacement.refreshToken()
        );
        assertSuccessfulRotation(
            secondUser.refreshToken(),
            secondReplacement.refreshToken()
        );
        assertNotEquals(
            firstReplacement.refreshToken(),
            secondReplacement.refreshToken()
        );
        assertEquals(
            firstFamilyId,
            findToken(
                firstReplacement.refreshToken()
            ).getFamilyId()
        );
        assertEquals(
            secondFamilyId,
            findToken(
                secondReplacement.refreshToken()
            ).getFamilyId()
        );
    }
    // ==========================================
    // 8. AYNI KULLANICI PARALEL LOGIN VE REFRESH
    // ==========================================
    @Test
    void shouldSupportConcurrentLoginAndRefresh()
            throws Exception {
        String email =
                registerUser();
        TokenPair initialTokens =
                login(email);
        UUID originalFamilyId =
                findToken(initialTokens.refreshToken())
                    .getFamilyId();
        List<Callable<HttpResult>> tasks =
                List.of(
                    () -> performLogin(email),
                    () -> refresh(
                        initialTokens.refreshToken())
                );
        List<HttpResult> results =
                executeConcurrently(tasks);
        assertStatusCounts(results, 2, 0);
        TokenPair newLoginTokens =
                parseTokenPair(
                    results.get(0).body()
                );
        TokenPair rotatedTokens =
                parseTokenPair(
                    results.get(1).body()
                );
        RefreshToken newLoginToken =
                findToken(
                    newLoginTokens.refreshToken()
                );
        RefreshToken rotatedToken =
                findToken(
                    rotatedTokens.refreshToken()
                );
        // Yeni login yeni bir aile olusturmali.
        assertNotEquals(
            originalFamilyId,
            newLoginToken.getFamilyId()
        );
        // Refresh mevcut aileyi korumali.
        assertEquals(
            originalFamilyId,
            rotatedToken.getFamilyId()
        );
        assertFalse(newLoginToken.isUsed());
        assertFalse(newLoginToken.isRevoked());
        assertFalse(rotatedToken.isUsed());
        assertFalse(rotatedToken.isRevoked());
        assertNotEquals(
            newLoginTokens.refreshToken(),
            rotatedTokens.refreshToken()
        );
        assertSuccessfulRotation(
            initialTokens.refreshToken(),
            rotatedTokens.refreshToken()
        );
        assertEquals(
            1,
            findFamily(
                newLoginToken.getFamilyId()
            ).size()
        );
    }
    // ==========================================
    // HELPER - CONCURRENT REUSE SCENARIO
    // ==========================================
    private void assertConcurrentReuseScenario(
            int requestCount)
            throws Exception {
        TokenPair initialTokens =
                registerAndLogin();
        RefreshToken originalToken =
                findToken(
                    initialTokens.refreshToken()
                );
        UUID familyId =
                originalToken.getFamilyId();
        List<HttpResult> results =
                executeConcurrentRefreshes(
                    initialTokens.refreshToken(),
                    requestCount
                );
        assertEquals(
            requestCount,
            results.size()
        );
        // Yalnizca bir istek basarili olmali.
        assertStatusCounts(
            results,
            1,
            requestCount - 1
        );
        HttpResult successfulResult =
                findSuccessfulResult(results);
        TokenPair replacementTokens =
                parseTokenPair(
                    successfulResult.body()
                );
        assertNotEquals(
            initialTokens.refreshToken(),
            replacementTokens.refreshToken()
        );
        for (HttpResult result : results) {
            if (result.status() == 401) {
                assertInvalidRefreshResult(
                    result
                );
            }
        }
        List<RefreshToken> family =
                findFamily(familyId);
        // Kac istek gelirse gelsin,
        // yalnizca iki token kaydi bulunmali.
        assertEquals(2, family.size());
        assertFamilyRevoked(family);
        RefreshToken usedToken =
                findToken(
                    initialTokens.refreshToken()
                );
        RefreshToken replacementToken =
                findToken(
                    replacementTokens.refreshToken()
                );
        assertTrue(usedToken.isUsed());
        assertTrue(usedToken.hasReplacement());
        assertFalse(replacementToken.isUsed());
        assertTrue(replacementToken.isRevoked());
        assertEquals(
            familyId,
            replacementToken.getFamilyId()
        );
        assertEquals(
            originalToken.getExpiresAt(),
            replacementToken.getExpiresAt()
        );
        assertEquals(
            originalToken.getTokenVersion(),
            replacementToken.getTokenVersion()
        );
        assertEquals(
            replacementToken.getId(),
            usedToken.getReplacedBy().getId()
        );
        long activeTokenCount =
                family.stream()
                    .filter(token ->
                        !token.isUsed()
                        && !token.isRevoked())
                    .count();
        assertEquals(0L, activeTokenCount);
    }
    // ==========================================
    // HELPER - CONCURRENT REFRESH REQUESTS
    // ==========================================
    private List<HttpResult> executeConcurrentRefreshes(
            String rawToken,
            int requestCount)
            throws Exception {
        assertTrue(requestCount >= 2);
        List<Callable<HttpResult>> tasks =
                new ArrayList<>();
        for (int i = 0; i < requestCount; i++) {
            tasks.add(() -> refresh(rawToken));
        }
        return executeConcurrently(tasks);
    }
    // ==========================================
    // HELPER - CONCURRENCY EXECUTOR
    // ==========================================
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
