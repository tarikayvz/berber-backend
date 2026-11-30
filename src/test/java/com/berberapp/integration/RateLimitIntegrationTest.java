package com.berberapp.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

@AutoConfigureMockMvc
@TestPropertySource(properties = "app.security.rate-limit.enabled=true")
class RateLimitIntegrationTest extends BaseIntegrationTest {
    @Autowired private MockMvc mvc;

    @Test void loginLimitAndSpoofedForwardedHeader() throws Exception {
        for (int i=0;i<5;i++) {
            mvc.perform(post("/api/auth/login").with(r -> {r.setRemoteAddr("192.0.2.11"); return r;})
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
        }
        mvc.perform(post("/api/auth/login").with(r -> {r.setRemoteAddr("192.0.2.11"); return r;})
            .header("X-Forwarded-For", "198.51.100.5")
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isTooManyRequests())
            .andExpect(jsonPath("$.code").value("RATE_LIMIT_EXCEEDED"))
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(result -> assertTrue(Long.parseLong(result.getResponse().getHeader("Retry-After")) > 0));
        mvc.perform(post("/api/auth/login").with(r -> {r.setRemoteAddr("192.0.2.12"); return r;})
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
    }
    @Test void registerHasSeparateLimit() throws Exception {
        for (int i=0;i<3;i++) mvc.perform(post("/api/auth/register")
            .with(r -> {r.setRemoteAddr("192.0.2.21"); return r;})
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post("/api/auth/register").with(r -> {r.setRemoteAddr("192.0.2.21"); return r;})
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isTooManyRequests());
        mvc.perform(post("/api/auth/login").with(r -> {r.setRemoteAddr("192.0.2.21"); return r;})
            .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest());
    }
}
