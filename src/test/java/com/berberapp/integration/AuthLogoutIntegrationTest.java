package com.berberapp.integration;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;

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
class AuthLogoutIntegrationTest extends BaseIntegrationTest {
    private static final String PASSWORD = "TestPassword123!";
    private static final String LOGOUT = "/api/auth/logout";
    private static final String ALL = "/api/auth/logout-all";
    @Autowired private MockMvc mvc;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private UserRepository users;

    // Single-session logout (10 tests)
    @Test void shouldLogoutWithoutJwt() throws Exception {
        var p = login(register());
        logout(p.refresh()).andExpect(status().isOk())
            .andExpect(jsonPath("$.message").value("Cikis basarili"));
        assertRevoked(p.refresh(), RefreshTokenRevocationReason.LOGOUT);
    }
    @Test void shouldIgnoreInvalidJwtOnLogout() throws Exception {
        var p = login(register());
        mvc.perform(post(LOGOUT).header(HttpHeaders.AUTHORIZATION, "Bearer invalid")
            .contentType(MediaType.APPLICATION_JSON).content(body(p.refresh())))
            .andExpect(status().isOk());
        assertRevoked(p.refresh(), RefreshTokenRevocationReason.LOGOUT);
    }
    @Test void shouldRevokeEntireRotatedFamily() throws Exception {
        var p = login(register()); var q = rotate(p.refresh()); var r = rotate(q.refresh());
        UUID family = token(p.refresh()).getFamilyId();
        logout(r.refresh()).andExpect(status().isOk());
        var rows = tokens.findAllByFamilyIdOrderByIdAsc(family);
        assertEquals(3, rows.size());
        rows.forEach(t -> assertRevoked(t, RefreshTokenRevocationReason.LOGOUT));
    }
    @Test void shouldRejectRefreshAfterLogout() throws Exception {
        var p = login(register()); logout(p.refresh()).andExpect(status().isOk());
        rejectedRefresh(p.refresh());
        assertEquals(1, tokens.findAllByFamilyIdOrderByIdAsc(token(p.refresh()).getFamilyId()).size());
    }
    @Test void shouldPreserveOtherFamily() throws Exception {
        String email = register(); var a = login(email); var b = login(email);
        logout(a.refresh()).andExpect(status().isOk());
        assertFalse(token(b.refresh()).isRevoked()); rotate(b.refresh());
    }
    @Test void shouldPreserveOtherUserOnLogout() throws Exception {
        var a = login(register()); var b = login(register());
        logout(a.refresh()).andExpect(status().isOk());
        assertFalse(token(b.refresh()).isRevoked()); rotate(b.refresh());
    }
    @Test void shouldBeIdempotent() throws Exception {
        var p = login(register()); logout(p.refresh()).andExpect(status().isOk());
        var before = token(p.refresh()).getRevokedAt();
        logout(p.refresh()).andExpect(status().isOk());
        assertEquals(before, token(p.refresh()).getRevokedAt());
        assertRevoked(p.refresh(), RefreshTokenRevocationReason.LOGOUT);
    }
    @Test void shouldIgnoreUnknownToken() throws Exception {
        String raw = "A".repeat(43);
        assertTrue(tokens.findByTokenHash(hash(raw)).isEmpty());
        logout(raw).andExpect(status().isOk()).andExpect(jsonPath("$.message").value("Cikis basarili"));
    }
    @Test void shouldPreserveAccessTokenAndVersion() throws Exception {
        String email = register(); var p = login(email); long v = version(email);
        logout(p.refresh()).andExpect(status().isOk());
        assertEquals(v, version(email)); notifications(p.access()).andExpect(status().isOk());
    }
    @Test void shouldRevokeFamilyUsingPreviouslyUsedToken() throws Exception {
        var p = login(register()); var q = rotate(p.refresh());
        logout(p.refresh()).andExpect(status().isOk());
        assertRevoked(q.refresh(), RefreshTokenRevocationReason.LOGOUT);
        rejectedRefresh(q.refresh());
    }

    // All-session logout (10 tests)
    @Test void shouldLogoutAllFamilies() throws Exception {
        String email = register(); var a = login(email); var b = login(email); var c = rotate(b.refresh());
        all(a.access()).andExpect(status().isOk()).andExpect(jsonPath("$.message").value("Tum oturumlardan cikis yapildi"));
        var rows = tokens.findAllByUser_IdOrderByIdAsc(users.findByEmail(email).orElseThrow().getId());
        assertEquals(3, rows.size()); rows.forEach(t -> assertRevoked(t, RefreshTokenRevocationReason.LOGOUT_ALL));
    }
    @Test void shouldIncrementVersionExactlyOnce() throws Exception {
        String email = register(); var p = login(email); long v = version(email);
        all(p.access()).andExpect(status().isOk()); assertEquals(v + 1, version(email));
        all(p.access()).andExpect(status().isUnauthorized()); assertEquals(v + 1, version(email));
    }
    @Test void shouldRejectAllOldAccessTokens() throws Exception {
        String email = register(); var a = login(email); var b = login(email);
        all(a.access()).andExpect(status().isOk());
        notifications(a.access()).andExpect(status().isUnauthorized());
        notifications(b.access()).andExpect(status().isUnauthorized());
    }
    @Test void shouldRejectAllOldRefreshTokens() throws Exception {
        String email = register(); var a = login(email); var b = login(email);
        all(a.access()).andExpect(status().isOk()); rejectedRefresh(a.refresh()); rejectedRefresh(b.refresh());
    }
    @Test void shouldPreservePreviousLogoutReason() throws Exception {
        String email = register(); var a = login(email); var b = login(email);
        logout(a.refresh()).andExpect(status().isOk()); var at = token(a.refresh()).getRevokedAt();
        all(b.access()).andExpect(status().isOk());
        assertRevoked(a.refresh(), RefreshTokenRevocationReason.LOGOUT);
        assertEquals(at, token(a.refresh()).getRevokedAt());
        assertRevoked(b.refresh(), RefreshTokenRevocationReason.LOGOUT_ALL);
    }
    @Test void shouldPreserveOtherUserOnLogoutAll() throws Exception {
        var a = login(register()); String email = register(); var b = login(email); long v = version(email);
        all(a.access()).andExpect(status().isOk()); assertEquals(v, version(email));
        notifications(b.access()).andExpect(status().isOk()); rotate(b.refresh());
    }
    @Test void shouldAllowNewLoginAfterLogoutAll() throws Exception {
        String email = register(); var a = login(email); all(a.access()).andExpect(status().isOk());
        var b = login(email); assertNotEquals(a.refresh(), b.refresh());
        assertEquals(version(email), token(b.refresh()).getTokenVersion());
        notifications(b.access()).andExpect(status().isOk()); rotate(b.refresh());
    }
    @Test void shouldRequireJwtForLogoutAll() throws Exception {
        mvc.perform(post(ALL)).andExpect(status().isUnauthorized());
    }
    @Test void shouldRejectInvalidJwtForLogoutAll() throws Exception {
        all("invalid").andExpect(status().isUnauthorized());
    }
    @Test void shouldReturnNoCacheHeaders() throws Exception {
        var p = login(register());
        logout(p.refresh()).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
            .andExpect(header().string(HttpHeaders.PRAGMA, "no-cache"));
        all(p.access()).andExpect(status().isOk()).andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-store"))
            .andExpect(header().string(HttpHeaders.PRAGMA, "no-cache"));
    }

    // Request validation (4 tests)
    @Test void shouldRejectMissingToken() throws Exception { invalidBody("{}"); }
    @Test void shouldRejectBlankToken() throws Exception { invalidBody(body("")); }
    @Test void shouldRejectShortToken() throws Exception { invalidBody(body("abc")); }
    @Test void shouldRejectIllegalCharacters() throws Exception { invalidBody(body("!".repeat(43))); }

    private void invalidBody(String json) throws Exception {
        mvc.perform(post(LOGOUT).contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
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
