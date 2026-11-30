package com.berberapp.integration;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "app.swagger.enabled=true",
    "app.security.rate-limit.enabled=false"
})
class RateLimitOpenApiIntegrationTest
        extends BaseIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void shouldDocumentLoginRateLimit() throws Exception {

        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath(
                "$.paths['/api/auth/login']"
                + ".post.responses['429']"
            ).exists())
            .andExpect(jsonPath(
                "$.paths['/api/auth/login']"
                + ".post.responses['429']"
                + ".headers['Retry-After']"
            ).exists())
            .andExpect(jsonPath(
                "$.paths['/api/auth/login']"
                + ".post.responses['429']"
                + ".headers['Cache-Control']"
            ).exists());
    }

    @Test
    void shouldDocumentRefreshRateLimit() throws Exception {

        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath(
                "$.paths['/api/auth/refresh']"
                + ".post.responses['429']"
            ).exists());
    }

    @Test
    void shouldDocumentRegisterRateLimit() throws Exception {

        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath(
                "$.paths['/api/auth/register']"
                + ".post.responses['429']"
            ).exists());
    }

    @Test
    void shouldDocumentAppointmentRateLimit()
            throws Exception {

        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath(
                "$.paths['/api/customer/appointments']"
                + ".post.responses['429']"
            ).exists());
    }

    @Test
    void shouldPreserveExistingSecurityResponses()
            throws Exception {

        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath(
                "$.paths['/api/auth/logout-all']"
                + ".post.responses['401']"
            ).exists())
            .andExpect(jsonPath(
                "$.paths['/api/auth/logout-all']"
                + ".post.responses['429']"
            ).exists())
            .andExpect(jsonPath(
                "$.security[0].bearerAuth"
            ).isArray());
    }
}