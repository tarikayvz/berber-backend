package com.berberapp.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.hamcrest.Matchers.containsString;

@AutoConfigureMockMvc
@TestPropertySource(properties = "app.swagger.enabled=true")
class AuthSecurityContractIntegrationTest extends BaseIntegrationTest {
    @Autowired MockMvc mvc;

    @Test void logoutAllRequiresJwtAndIsNotCacheable() throws Exception {
        mvc.perform(post("/api/auth/logout-all"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string("Cache-Control", containsString("no-store")))
            .andExpect(header().string("WWW-Authenticate", "Bearer"));
    }

    @Test void passwordChangeRequiresJwt() throws Exception {
        mvc.perform(patch("/api/auth/change-password")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isUnauthorized());
    }

    @Test void refreshRejectsEmptyBodyObject() throws Exception {
        mvc.perform(post("/api/auth/refresh")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test void logoutRejectsEmptyBodyObject() throws Exception {
        mvc.perform(post("/api/auth/logout")
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }

    @Test void swaggerDocumentsPublicTokenOperations() throws Exception {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.paths['/api/auth/refresh'].post.security").isEmpty())
            .andExpect(jsonPath("$.paths['/api/auth/logout'].post.security").isEmpty())
            .andExpect(jsonPath("$.paths['/api/auth/refresh'].post.responses['401']").exists());
    }

    @Test void swaggerDocumentsProtectedOperations() throws Exception {
        mvc.perform(get("/v3/api-docs"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
            .andExpect(jsonPath("$.paths['/api/auth/logout-all'].post.responses['401']").exists())
            .andExpect(jsonPath("$.paths['/api/auth/change-password'].patch.responses['403']").exists());
    }
}
