package com.berberapp.integration;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import com.jayway.jsonpath.JsonPath;
import com.berberapp.enums.*;
import com.berberapp.repository.AuditLogRepository;
import com.berberapp.repository.UserRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
class AuthAuditIntegrationTest extends BaseIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired AuditLogRepository audit;
    @Autowired UserRepository users;
    private static final String PASSWORD = "TestPassword123!";
    private record Account(String email, Long id) {}
    private record Tokens(String access, String refresh) {}

    @Test void registrationIsAudited() throws Exception {
        Account a = register();
        assertEvent(a, AuditAction.USER_REGISTERED, AuditOutcome.SUCCESS, "REGISTERED");
    }
    @Test void loginIsAudited() throws Exception {
        Account a = register(); login(a);
        assertEvent(a, AuditAction.LOGIN_SUCCESS, AuditOutcome.SUCCESS, "AUTHENTICATED");
    }
    @Test void refreshIsAudited() throws Exception {
        Account a = register(); Tokens t = login(a); rotate(t.refresh());
        assertEvent(a, AuditAction.REFRESH_SUCCESS, AuditOutcome.SUCCESS, "TOKEN_ROTATED");
    }
    @Test void reuseIsAuditedDespiteUnauthorizedResponse() throws Exception {
        Account a = register(); Tokens t = login(a); Tokens next = rotate(t.refresh());
        refresh(t.refresh()).andExpect(status().isUnauthorized());
        assertEvent(a, AuditAction.TOKEN_REUSE_DETECTED, AuditOutcome.FAILURE, "TOKEN_REUSE");
        refresh(next.refresh()).andExpect(status().isUnauthorized());
    }
    @Test void repeatedLogoutDoesNotDuplicateAudit() throws Exception {
        Account a = register(); Tokens t = login(a);
        for (int i = 0; i < 2; i++) postJson("/api/auth/logout", body(t.refresh())).andExpect(status().isOk());
        assertEvent(a, AuditAction.LOGOUT, AuditOutcome.SUCCESS, "SESSION_REVOKED");
    }
    @Test void logoutAllIsAudited() throws Exception {
        Account a = register(); Tokens t = login(a);
        mvc.perform(post("/api/auth/logout-all").header("Authorization", "Bearer " + t.access())).andExpect(status().isOk());
        assertEvent(a, AuditAction.LOGOUT_ALL, AuditOutcome.SUCCESS, "SESSIONS_REVOKED");
    }
    @Test void passwordChangeIsAudited() throws Exception {
        Account a = register(); Tokens t = login(a);
        mvc.perform(patch("/api/auth/change-password").header("Authorization", "Bearer " + t.access())
            .contentType(MediaType.APPLICATION_JSON).content("{\"currentPassword\":\"" + PASSWORD + "\",\"newPassword\":\"NewPassword456!\"}"))
            .andExpect(status().isOk());
        assertEvent(a, AuditAction.PASSWORD_CHANGED, AuditOutcome.SUCCESS, "PASSWORD_CHANGED");
    }
    private void assertEvent(Account a, AuditAction action, AuditOutcome outcome, String reason) {
        var rows = audit.findAll((root, query, cb) -> cb.and(cb.equal(root.get("actorUserId"), a.id()), cb.equal(root.get("action"), action)));
        assertEquals(1, rows.size());
        var row = rows.getFirst();
        assertEquals(outcome, row.getOutcome()); assertEquals("CUSTOMER", row.getActorRole());
        assertEquals("USER", row.getTargetType()); assertEquals(a.id(), row.getTargetId());
        assertEquals(reason, row.getReasonCode()); assertNotNull(row.getCreatedAt());
    }
    private Account register() throws Exception {
        String email = "audit-" + UUID.randomUUID() + "@example.com";
        postJson("/api/auth/register", """
            {"name":"Audit Test User","email":"%s","password":"%s","phone":"05551234567"}
            """.formatted(email, PASSWORD)).andExpect(status().isCreated());
        return new Account(email, users.findByEmail(email).orElseThrow().getId());
    }
    private Tokens login(Account a) throws Exception {
        return tokens(postJson("/api/auth/login", """
            {"email":"%s","password":"%s"}
            """.formatted(a.email(), PASSWORD)));
    }
    private Tokens rotate(String raw) throws Exception { return tokens(refresh(raw)); }
    private ResultActions refresh(String raw) throws Exception { return postJson("/api/auth/refresh", body(raw)); }
    private String body(String raw) { return "{\"refreshToken\":\"" + raw + "\"}"; }
    private ResultActions postJson(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
    private Tokens tokens(ResultActions result) throws Exception {
        String json = result.andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return new Tokens(JsonPath.read(json, "$.token"), JsonPath.read(json, "$.refreshToken"));
    }
}
