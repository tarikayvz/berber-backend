package com.berberapp.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.entity.User;
import com.berberapp.repository.UserRepository;
import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = "app.swagger.enabled=true")
class SwaggerEnabledIntegrationTest extends BaseIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;
    @Autowired JwtService jwt;

    private String customerToken() {
        User user = new User();
        user.setName("Swagger Test Customer");
        user.setEmail(UUID.randomUUID() + "@test.com");
        user.setPassword(encoder.encode("TestPassword123!"));
        user.setPhone("05551234567");
        user.setRole("CUSTOMER");
        return jwt.generateToken(users.saveAndFlush(user));
    }

    @Test void publicEndpointsRemainAccessible() throws Exception {
        mvc.perform(get("/api/hello")).andExpect(status().isOk());
        mvc.perform(get("/api/barbershops")).andExpect(status().isOk());
    }

    @Test void protectedEndpointRequiresToken() throws Exception {
        mvc.perform(get("/api/customer/appointments"))
            .andExpect(status().isUnauthorized())
            .andExpect(header().string("WWW-Authenticate", "Bearer"))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
            .andExpect(jsonPath("$.path").value("/api/customer/appointments"));
    }

    @Test void wrongRoleRemainsForbidden() throws Exception {
        mvc.perform(get("/api/admin/applications")
                .header("Authorization", "Bearer " + customerToken()))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test void validCustomerCanAccessOwnAppointments() throws Exception {
        mvc.perform(get("/api/customer/appointments")
                .header("Authorization", "Bearer " + customerToken()))
            .andExpect(status().isOk());
    }

    @Test void swaggerDocumentsAndUiAreAccessible() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
            .andExpect(jsonPath("$.openapi").isString());
        mvc.perform(get("/v3/api-docs/swagger-config")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
    }

    @Test void invalidAppointmentReturnsValidationError() throws Exception {
        mvc.perform(post("/api/customer/appointments")
                .header("Authorization", "Bearer " + customerToken())
                .contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.validationErrors.employeeId").isString());
    }
}
