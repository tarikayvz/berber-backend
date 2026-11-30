package com.berberapp.integration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Timeout;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import com.jayway.jsonpath.JsonPath;
import com.berberapp.entity.RefreshToken;
import com.berberapp.enums.RefreshTokenRevocationReason;
import com.berberapp.repository.RefreshTokenRepository;
import com.berberapp.repository.UserRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@Timeout(value = 120, unit = TimeUnit.SECONDS)
class AuthLogoutConcurrencyIntegrationTest extends BaseIntegrationTest {
    private static final String PASSWORD = "TestPassword123!";
    private static final String LOGOUT = "/api/auth/logout";
    private static final String ALL = "/api/auth/logout-all";
    @Autowired private MockMvc mvc;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private UserRepository users;

    @Test void shouldLogoutTwice() throws Exception { repeatedLogout(2); }
    @Test void shouldLogoutTenTimes() throws Exception { repeatedLogout(10); }
    @Test void shouldLogoutAllTwice() throws Exception { repeatedAll(2); }
    @Test void shouldLogoutAllTenTimes() throws Exception { repeatedAll(10); }

    private void repeatedLogout(int n) throws Exception {
        String email = register(); var p = login(email); long v = version(email);
        var results = race(Collections.nCopies(n, () -> result(logout(p.refresh()))));
        counts(results, n, 0);
        assertRevoked(p.refresh(), RefreshTokenRevocationReason.LOGOUT);
        assertEquals(v, version(email)); rejectedRefresh(p.refresh());
    }
    private void repeatedAll(int n) throws Exception {
        String email = register(); var p = login(email); var q = login(email); long v = version(email);
        var results = race(Collections.nCopies(n, () -> result(all(p.access()))));
        counts(results, 1, n - 1);
        assertEquals(v + 1, version(email));
        assertRevoked(p.refresh(), RefreshTokenRevocationReason.LOGOUT_ALL);
        assertRevoked(q.refresh(), RefreshTokenRevocationReason.LOGOUT_ALL);
        notifications(p.access()).andExpect(status().isUnauthorized());
    }
    @Test void shouldSerializeLogoutAndRefresh() throws Exception {
        String email = register(); var p = login(email); long v = version(email);
        var r = race(List.of(() -> result(logout(p.refresh())), () -> result(refresh(p.refresh()))));
        assertEquals(200, r.get(0).status()); assertRotationOutcome(r.get(1));
        assertFamilyClosed(p, r.get(1), RefreshTokenRevocationReason.LOGOUT);
        assertEquals(v, version(email));
    }
    @Test void shouldSerializeLogoutAllAndRefresh() throws Exception {
        String email = register(); var p = login(email); long v = version(email);
        var r = race(List.of(() -> result(all(p.access())), () -> result(refresh(p.refresh()))));
        assertEquals(200, r.get(0).status()); assertRotationOutcome(r.get(1));
        assertFamilyClosed(p, r.get(1), RefreshTokenRevocationReason.LOGOUT_ALL);
        assertEquals(v + 1, version(email));
        if (r.get(1).status() == 200) notifications(parse(r.get(1)).access()).andExpect(status().isUnauthorized());
    }
    @Test void shouldSerializeLogoutAllAndLogin() throws Exception {
        String email = register(); var p = login(email); long v = version(email);
        var r = race(List.of(() -> result(all(p.access())), () -> result(loginRequest(email))));
        counts(r, 2, 0); assertEquals(v + 1, version(email));
        var q = parse(r.get(1)); var row = token(q.refresh());
        assertRevoked(p.refresh(), RefreshTokenRevocationReason.LOGOUT_ALL);
        if (row.getTokenVersion() == v) {
            assertRevoked(row, RefreshTokenRevocationReason.LOGOUT_ALL);
            rejectedRefresh(q.refresh()); notifications(q.access()).andExpect(status().isUnauthorized());
        } else {
            assertEquals(v + 1, row.getTokenVersion()); assertFalse(row.isRevoked());
            notifications(q.access()).andExpect(status().isOk()); rotate(q.refresh());
        }
    }
    @Test void shouldSerializeLogoutAndLogoutAll() throws Exception {
        String email = register(); var p = login(email); var q = login(email); long v = version(email);
        counts(race(List.of(() -> result(logout(p.refresh())), () -> result(all(p.access())))), 2, 0);
        var row = token(p.refresh()); assertTrue(row.isRevoked());
        assertTrue(Set.of(RefreshTokenRevocationReason.LOGOUT, RefreshTokenRevocationReason.LOGOUT_ALL).contains(row.getRevocationReason()));
        assertRevoked(q.refresh(), RefreshTokenRevocationReason.LOGOUT_ALL); assertEquals(v + 1, version(email));
    }
    @Test void shouldLogoutAllForDifferentUsers() throws Exception {
        String a = register(), b = register(); var p = login(a); var q = login(b); long va = version(a), vb = version(b);
        counts(race(List.of(() -> result(all(p.access())), () -> result(all(q.access())))), 2, 0);
        assertEquals(va + 1, version(a)); assertEquals(vb + 1, version(b));
        assertRevoked(p.refresh(), RefreshTokenRevocationReason.LOGOUT_ALL); assertRevoked(q.refresh(), RefreshTokenRevocationReason.LOGOUT_ALL);
    }
    @Test void shouldLogoutDifferentFamilies() throws Exception {
        String email = register(); var p = login(email); var q = login(email); var survivor = login(email); long v = version(email);
        counts(race(List.of(() -> result(logout(p.refresh())), () -> result(logout(q.refresh())))), 2, 0);
        assertRevoked(p.refresh(), RefreshTokenRevocationReason.LOGOUT); assertRevoked(q.refresh(), RefreshTokenRevocationReason.LOGOUT);
        assertEquals(v, version(email)); assertFalse(token(survivor.refresh()).isRevoked()); rotate(survivor.refresh());
    }
    private ResultActions loginRequest(String email) throws Exception {
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
            {"email":"%s","password":"%s"}
            """.formatted(email, PASSWORD)));
    }
    private void assertRotationOutcome(HttpResult r) {
        assertTrue(r.status() == 200 || r.status() == 401, "Unexpected status: " + r.status());
        if (r.status() == 401) assertEquals("INVALID_REFRESH_TOKEN", JsonPath.<String>read(r.body(), "$.code"));
    }
    private void assertFamilyClosed(Pair p, HttpResult r, RefreshTokenRevocationReason reason) throws Exception {
        var rows = tokens.findAllByFamilyIdOrderByIdAsc(token(p.refresh()).getFamilyId());
        assertEquals(r.status() == 200 ? 2 : 1, rows.size()); rows.forEach(t -> assertRevoked(t, reason));
        rejectedRefresh(p.refresh()); if (r.status() == 200) rejectedRefresh(parse(r).refresh());
    }
    private HttpResult result(ResultActions actions) throws Exception {
        var response = actions.andReturn().getResponse(); return new HttpResult(response.getStatus(), response.getContentAsString());
    }
    private Pair parse(HttpResult r) { assertEquals(200, r.status()); return new Pair(JsonPath.read(r.body(), "$.token"), JsonPath.read(r.body(), "$.refreshToken")); }
    private void counts(List<HttpResult> results, int ok, int unauthorized) {
        var statuses = results.stream().map(HttpResult::status).toList();
        assertEquals(ok, statuses.stream().filter(s -> s == 200).count(), statuses.toString());
        assertEquals(unauthorized, statuses.stream().filter(s -> s == 401).count(), statuses.toString());
        assertEquals(ok + unauthorized, results.size());
    }
    private List<HttpResult> race(List<Callable<HttpResult>> tasks) throws Exception {
        var executor = Executors.newFixedThreadPool(tasks.size());
        var ready = new CountDownLatch(tasks.size()); var start = new CountDownLatch(1);
        var futures = new ArrayList<Future<HttpResult>>();
        try {
            for (var task : tasks) futures.add(executor.submit(() -> {
                ready.countDown(); if (!start.await(30, TimeUnit.SECONDS)) throw new TimeoutException("Start timeout"); return task.call();
            }));
            assertTrue(ready.await(15, TimeUnit.SECONDS)); start.countDown();
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
            var results = new ArrayList<HttpResult>();
            for (var f : futures) results.add(f.get(Math.max(1, deadline - System.nanoTime()), TimeUnit.NANOSECONDS));
            return results;
        } finally {
            start.countDown(); futures.forEach(f -> f.cancel(true)); executor.shutdownNow();
            assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        }
    }
    private record HttpResult(int status, String body) {}

    private String register() throws Exception {
        String email = "logout-" + UUID.randomUUID() + "@example.com";
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("""
            {"name":"Logout Test User","email":"%s","password":"%s","phone":"05551234567"}
            """.formatted(email, PASSWORD))).andExpect(status().isCreated());
        return email;
    }
    private Pair login(String email) throws Exception {
        return pair(mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("""
            {"email":"%s","password":"%s"}
            """.formatted(email, PASSWORD))));
    }
    private Pair rotate(String raw) throws Exception { return pair(refresh(raw)); }
    private Pair pair(ResultActions result) throws Exception {
        String json = result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String access = JsonPath.read(json, "$.token"); String refresh = JsonPath.read(json, "$.refreshToken");
        assertNotNull(access); assertNotNull(refresh); assertFalse(access.isBlank()); assertFalse(refresh.isBlank());
        return new Pair(access, refresh);
    }
    private ResultActions logout(String raw) throws Exception {
        return mvc.perform(post(LOGOUT).contentType(MediaType.APPLICATION_JSON).content(body(raw)));
    }
    private ResultActions all(String access) throws Exception {
        return mvc.perform(post(ALL).header(HttpHeaders.AUTHORIZATION, "Bearer " + access));
    }
    private ResultActions refresh(String raw) throws Exception {
        return mvc.perform(post("/api/auth/refresh").contentType(MediaType.APPLICATION_JSON).content(body(raw)));
    }
    private ResultActions notifications(String access) throws Exception {
        return mvc.perform(get("/api/notifications").header(HttpHeaders.AUTHORIZATION, "Bearer " + access));
    }
    private void rejectedRefresh(String raw) throws Exception {
        refresh(raw).andExpect(status().isUnauthorized()).andExpect(jsonPath("$.code").value("INVALID_REFRESH_TOKEN"));
    }
    private String body(String raw) { return "{\"refreshToken\":\"" + raw + "\"}"; }
    private long version(String email) { return users.findByEmail(email).orElseThrow().getTokenVersion(); }
    private String hash(String raw) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(raw.getBytes(StandardCharsets.UTF_8)));
    }
    private RefreshToken token(String raw) throws Exception { return tokens.findByTokenHash(hash(raw)).orElseThrow(); }
    private void assertRevoked(String raw, RefreshTokenRevocationReason reason) throws Exception { assertRevoked(token(raw), reason); }
    private void assertRevoked(RefreshToken token, RefreshTokenRevocationReason reason) {
        assertTrue(token.isRevoked()); assertNotNull(token.getRevokedAt()); assertEquals(reason, token.getRevocationReason());
    }
    private record Pair(String access, String refresh) {}
}
