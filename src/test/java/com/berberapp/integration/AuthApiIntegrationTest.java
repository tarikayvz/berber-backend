package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.repository.UserRepository;

@AutoConfigureMockMvc
@Transactional
class AuthApiIntegrationTest extends BaseIntegrationTest {

    private static final String PASSWORD = "GucluSifre123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private String uniqueEmail() {
        return UUID.randomUUID() + "@example.com";
    }

    private String registerJson(
            String name,
            String email,
            String password,
            String phone) {

        return """
                {
                    "name": "%s",
                    "email": "%s",
                    "password": "%s",
                    "phone": "%s"
                }
                """.formatted(name, email, password, phone);
    }

    private String loginJson(String email, String password) {

        return """
                {
                    "email": "%s",
                    "password": "%s"
                }
                """.formatted(email, password);
    }

    private void registerUser(String email) throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(
                        "Test Kullanici",
                        email,
                        PASSWORD,
                        "05551234567")))
                .andExpect(status().isCreated());
    }

    // ==========================================
    // REGISTER TESTS
    // ==========================================

    @Test
    void shouldRegisterUserSuccessfully() throws Exception {

        String email = uniqueEmail();

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(
                        "Test Kullanici",
                        email,
                        PASSWORD,
                        "05551234567")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Test Kullanici"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist());

        assertTrue(userRepository.existsByEmail(email));
    }

    @Test
    void shouldRejectDuplicateEmail() throws Exception {

        String email = uniqueEmail();

        registerUser(email);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(
                        "Baska Kullanici",
                        email,
                        PASSWORD,
                        "05559876543")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code")
                        .value("EMAIL_ALREADY_EXISTS"))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path")
                        .value("/api/auth/register"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void shouldRejectInvalidEmail() throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(
                        "Test Kullanici",
                        "invalid-email",
                        PASSWORD,
                        "05551234567")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").isNotEmpty())
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void shouldRejectBlankName() throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(
                        "",
                        uniqueEmail(),
                        PASSWORD,
                        "05551234567")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").isNotEmpty());
    }

    @Test
    void shouldRejectShortPassword() throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(
                        "Test Kullanici",
                        uniqueEmail(),
                        "123",
                        "05551234567")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").isNotEmpty());
    }

    @Test
    void shouldRejectBlankPhone() throws Exception {

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(
                        "Test Kullanici",
                        uniqueEmail(),
                        PASSWORD,
                        "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").isNotEmpty());
    }

    // ==========================================
    // LOGIN TESTS
    // ==========================================

    @Test
    void shouldLoginSuccessfully() throws Exception {

        String email = uniqueEmail();

        registerUser(email);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(email, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.name").value("Test Kullanici"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void shouldRejectWrongPassword() throws Exception {

        String email = uniqueEmail();

        registerUser(email);

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(email, "YanlisSifre123!")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void shouldRejectUnknownUser() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(uniqueEmail(), PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.code")
                        .value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.token").doesNotExist());
    }

    @Test
    void shouldRejectBlankEmailOnLogin() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson("", PASSWORD)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").isNotEmpty());
    }

    @Test
    void shouldRejectBlankPasswordOnLogin() throws Exception {

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(uniqueEmail(), "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").isNotEmpty());
    }

    // ==========================================
    // DATABASE AND SECURITY TESTS
    // ==========================================

    @Test
    void shouldStorePasswordAsBCryptHash() throws Exception {

        String email = uniqueEmail();

        registerUser(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        String storedPassword = user.getPassword();

        assertNotNull(storedPassword);

        assertNotEquals(PASSWORD, storedPassword);

        assertTrue(
                passwordEncoder.matches(PASSWORD, storedPassword)
        );

        assertTrue(
                storedPassword.startsWith("$2a$")
                || storedPassword.startsWith("$2b$")
                || storedPassword.startsWith("$2y$")
        );
    }

    @Test
    void shouldAssignCustomerRoleByDefault() throws Exception {

        String email = uniqueEmail();

        registerUser(email);

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        assertEquals("CUSTOMER", user.getRole());
    }

    @Test
    void shouldNormalizeEmailBeforeSaving() throws Exception {

        String email = uniqueEmail();

        String uppercaseEmail =
                email.toUpperCase(java.util.Locale.ROOT);

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(registerJson(
                        "Test Kullanici",
                        uppercaseEmail,
                        PASSWORD,
                        "05551234567")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email));

        assertTrue(userRepository.existsByEmail(email));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(loginJson(uppercaseEmail, PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());
    }

    @Test
    void shouldPreventAdminRoleAssignmentDuringRegistration()
            throws Exception {

        String email = uniqueEmail();

        String request = """
                {
                    "name": "Test Kullanici",
                    "email": "%s",
                    "password": "%s",
                    "phone": "05551234567",
                    "role": "ADMIN"
                }
                """.formatted(email, PASSWORD);

        int statusCode = mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andReturn()
                .getResponse()
                .getStatus();

        assertTrue(statusCode == 201 || statusCode == 400);

        if (statusCode == 201) {

            User user = userRepository.findByEmail(email)
                    .orElseThrow();

            assertEquals("CUSTOMER", user.getRole());

        } else {

            assertFalse(userRepository.existsByEmail(email));
        }
    }
}