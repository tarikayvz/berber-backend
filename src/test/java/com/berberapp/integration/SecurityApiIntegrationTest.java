
package com.berberapp.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import com.berberapp.security.JwtService;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.web.servlet.MockMvc;

import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;

import com.berberapp.repository.UserRepository;


@AutoConfigureMockMvc
@Transactional
class SecurityApiIntegrationTest
        extends BaseIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User customer;

    private User owner;

    private User admin;

    private String customerToken;

    private String ownerToken;

    private String adminToken;

    // ==========================================
    // TEST VERILERINI HAZIRLA
    // ==========================================

    @BeforeEach
    void setUp() {

        String unique =
            UUID.randomUUID().toString();

        customer = createUser(
            "Test Customer",
            "customer-" + unique + "@test.com",
            "CUSTOMER");

        owner = createUser(
            "Test Owner",
            "owner-" + unique + "@test.com",
            "BARBER_OWNER");

        admin = createUser(
            "Test Admin",
            "admin-" + unique + "@test.com",
            "ADMIN");

        customerToken =
            jwtService.generateToken(customer);

        ownerToken =
            jwtService.generateToken(owner);

        adminToken =
            jwtService.generateToken(admin);
    }

    // ==========================================
    // TEST KULLANICISI OLUSTUR
    // ==========================================

    private User createUser(
            String name,
            String email,
            String role) {

        User user = new User();

        user.setName(name);

        user.setEmail(email);

        user.setPassword(
            passwordEncoder.encode(
                "TestPassword123!"));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // TEST 1 - TOKEN OLMADAN ERISIM
    // ==========================================

    @Test
    void shouldReturn401WithoutToken()
            throws Exception {

        mockMvc.perform(
                get("/api/customer/appointments"))

            .andExpect(
                status().isUnauthorized())

            .andExpect(
                content().contentTypeCompatibleWith(
                    MediaType.APPLICATION_JSON))

            .andExpect(
                jsonPath("$.status").value(401))

            .andExpect(
                jsonPath("$.error")
                    .value("Unauthorized"))

            .andExpect(
                jsonPath("$.code")
                    .value("UNAUTHORIZED"))

            .andExpect(
                jsonPath("$.path")
                    .value("/api/customer/appointments"))

            .andExpect(
                jsonPath("$.timestamp").exists())

            .andExpect(
                jsonPath("$.message").isString())

            .andExpect(
                jsonPath("$.validationErrors").isMap())

            .andExpect(
                header().string(
                    HttpHeaders.WWW_AUTHENTICATE,
                    "Bearer"));
    }

    // ==========================================
    // TEST 2 - GECERSIZ TOKEN
    // ==========================================

    @Test
    void shouldReturn401WithInvalidToken()
            throws Exception {

        mockMvc.perform(
                get("/api/customer/appointments")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer invalid-token"))

            .andExpect(
                status().isUnauthorized())

            .andExpect(
                jsonPath("$.status").value(401))

            .andExpect(
                jsonPath("$.code")
                    .value("UNAUTHORIZED"));
    }

    // ==========================================
    // TEST 3 - MUSTERI ADMIN PANELINE GIREMEZ
    // ==========================================

    @Test
    void shouldReturn403WhenCustomerAccessesAdmin()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/applications")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + customerToken))

            .andExpect(
                status().isForbidden())

            .andExpect(
                content().contentTypeCompatibleWith(
                    MediaType.APPLICATION_JSON))

            .andExpect(
                jsonPath("$.status").value(403))

            .andExpect(
                jsonPath("$.error")
                    .value("Forbidden"))

            .andExpect(
                jsonPath("$.code")
                    .value("FORBIDDEN"))

            .andExpect(
                jsonPath("$.path")
                    .value("/api/admin/applications"))

            .andExpect(
                jsonPath("$.timestamp").exists())

            .andExpect(
                jsonPath("$.message").isString())

            .andExpect(
                jsonPath("$.validationErrors").isMap());
    }

    // ==========================================
    // TEST 4 - MUSTERI ISLETME PANELINE GIREMEZ
    // ==========================================

    @Test
    void shouldReturn403WhenCustomerAccessesOwner()
            throws Exception {

        mockMvc.perform(
                get("/api/owner/shops")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + customerToken))

            .andExpect(
                status().isForbidden())

            .andExpect(
                jsonPath("$.code")
                    .value("FORBIDDEN"));
    }

    // ==========================================
    // TEST 5 - ISLETME SAHIBI ADMIN PANELINE GIREMEZ
    // ==========================================

    @Test
    void shouldReturn403WhenOwnerAccessesAdmin()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/applications")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ownerToken))

            .andExpect(
                status().isForbidden())

            .andExpect(
                jsonPath("$.code")
                    .value("FORBIDDEN"));
    }

    // ==========================================
    // TEST 6 - MUSTERI KENDI PANELINE GIREBILIR
    // ==========================================

    @Test
    void shouldAllowCustomerAccessToOwnAppointments()
            throws Exception {

        mockMvc.perform(
                get("/api/customer/appointments")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + customerToken))

            .andExpect(
                status().isOk())

            .andExpect(
                jsonPath("$").isArray());
    }

    // ==========================================
    // TEST 7 - ISLETME SAHIBI KENDI PANELINE GIREBILIR
    // ==========================================

    @Test
    void shouldAllowOwnerAccessToOwnShops()
            throws Exception {

        mockMvc.perform(
                get("/api/owner/shops")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ownerToken))

            .andExpect(
                status().isOk())

            .andExpect(
                jsonPath("$").isArray());
    }

    // ==========================================
    // TEST 8 - ADMIN KENDI PANELINE GIREBILIR
    // ==========================================

    @Test
    void shouldAllowAdminAccessToApplications()
            throws Exception {

        mockMvc.perform(
                get("/api/admin/applications")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + adminToken))

            .andExpect(
                status().isOk())

            .andExpect(
                jsonPath("$").isArray());
    }

    // ==========================================
    // TEST 9 - HERKESE ACIK ISLETME LISTESI
    // ==========================================

    @Test
    void shouldAllowPublicAccessToBarberShops()
            throws Exception {

        mockMvc.perform(
                get("/api/barbershops"))

            .andExpect(
                status().isOk())

            .andExpect(
                jsonPath("$").isArray());
    }

    // ==========================================
    // TEST 10 - ISLETME SAHIBI MUSTERI PANELINE GIREMEZ
    // ==========================================

    @Test
    void shouldReturn403WhenOwnerAccessesCustomer()
            throws Exception {

        mockMvc.perform(
                get("/api/customer/appointments")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + ownerToken))

            .andExpect(
                status().isForbidden())

            .andExpect(
                jsonPath("$.code")
                    .value("FORBIDDEN"));
    }

    // ==========================================
    // TEST 11 - TANIMSIZ ENDPOINT ERISIMI
    // ==========================================

    @Test
    void shouldDenyUnconfiguredEndpoint()
            throws Exception {

        mockMvc.perform(
                get("/api/unknown-endpoint")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + adminToken))

            .andExpect(
                status().isForbidden())

            .andExpect(
                jsonPath("$.code")
                    .value("FORBIDDEN"));
    }

    // ==========================================
    // TEST 12 - JWT ROLU DEGIL GUNCEL DB ROLU
    // ==========================================

    @Test
    void shouldUseCurrentDatabaseRoleInsteadOfTokenRole()
            throws Exception {

        // Token olusturuldugunda kullanici CUSTOMER.

        String oldCustomerToken = customerToken;

        // Kullanicinin rolu veritabaninda degistiriliyor.

        customer.setRole("BARBER_OWNER");

        userRepository.saveAndFlush(customer);

        // Eski token ile musteri paneline girememeli.

        mockMvc.perform(
                get("/api/customer/appointments")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + oldCustomerToken))

            .andExpect(
                status().isForbidden())

            .andExpect(
                jsonPath("$.code")
                    .value("FORBIDDEN"));

        // Guncel DB rolune gore owner paneline girebilmeli.

        mockMvc.perform(
                get("/api/owner/shops")

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        "Bearer " + oldCustomerToken))

            .andExpect(
                status().isOk());
    }
}
