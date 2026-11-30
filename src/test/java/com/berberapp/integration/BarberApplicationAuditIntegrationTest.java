package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.BarberApplicationRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class BarberApplicationAuditIntegrationTest
        extends BaseIntegrationTest {

    private static final String PASSWORD = "GucluSifre123!";

    private static final String CUSTOMER_URL =
            "/api/customer/applications";

    private static final String ADMIN_URL =
            "/api/admin/applications";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private BarberApplicationRepository applicationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User customer;

    private User anotherCustomer;

    private User admin;

    private String customerToken;

    private String anotherCustomerToken;

    private String adminToken;

    // ==========================================
    // TEST VERILERINI HAZIRLA
    // ==========================================

    @BeforeEach
    void setUp() {

        customer = createUser(
                "Test Musteri",
                "CUSTOMER");

        anotherCustomer = createUser(
                "Diger Musteri",
                "CUSTOMER");

        admin = createUser(
                "Test Admin",
                "ADMIN");

        customerToken =
                jwtService.generateToken(customer);

        anotherCustomerToken =
                jwtService.generateToken(anotherCustomer);

        adminToken =
                jwtService.generateToken(admin);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private User createUser(String name, String role) {

        User user = new User();

        user.setName(name);

        user.setEmail(
                UUID.randomUUID() + "@example.com");

        user.setPassword(
                passwordEncoder.encode(PASSWORD));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String applicationJson(
            String shopName,
            String city,
            String district,
            String address,
            String phone) {

        return """
                {
                    "shopName": "%s",
                    "city": "%s",
                    "district": "%s",
                    "address": "%s",
                    "phone": "%s",
                    "description": "Test berber isletmesi"
                }
                """.formatted(
                        shopName,
                        city,
                        district,
                        address,
                        phone);
    }

    private String validApplicationJson() {

        return applicationJson(
                "Elite Test Barber",
                "Samsun",
                "Atakum",
                "Test Mahallesi No 10",
                "05551234567");
    }

    private Long createApplication(String token)
            throws Exception {

        mockMvc.perform(post(CUSTOMER_URL)
                .header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validApplicationJson()))
                .andExpect(status().isCreated());

        String email = jwtService.extractEmail(token);

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        return applicationRepository
                .findByUserId(user.getId())
                .get(0)
                .getId();
    }

    private void approveApplication(Long applicationId)
            throws Exception {

        mockMvc.perform(patch(
                ADMIN_URL + "/{id}/approve",
                applicationId)
                .header(
                        "Authorization",
                        bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("APPROVED"));
    }

    // ==========================================
    // 1. BASARILI BASVURU
    // ==========================================


    @Autowired private com.berberapp.repository.AuditLogRepository auditRepository;
    private void auditEvent(Long actor, String role, String action, String type, Long target, String reason, int count) {
        var rows = auditRepository.findAll((root, q, cb) -> cb.and(
            cb.equal(root.get("action"), com.berberapp.enums.AuditAction.valueOf(action)),
            cb.equal(root.get("targetType"), type), cb.equal(root.get("targetId"), target)));
        assertEquals(count, rows.size(), action);
        for (var row : rows) {
            assertEquals(actor, row.getActorUserId());
            assertEquals(role, row.getActorRole());
            assertEquals(com.berberapp.enums.AuditOutcome.SUCCESS, row.getOutcome());
            assertEquals(reason, row.getReasonCode());
            assertNotNull(row.getCreatedAt());
        }
    }

    @Test
    void shouldRejectApplication() throws Exception {

        Long applicationId =
                createApplication(customerToken);

        String request = """
                {
                    "reason": "Isletme bilgileri yetersiz"
                }
                """;

        mockMvc.perform(patch(
                ADMIN_URL + "/{id}/reject",
                applicationId)
                .header(
                        "Authorization",
                        bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"));

        var application = applicationRepository
                .findById(applicationId)
                .orElseThrow();

        assertEquals(
                "REJECTED",
                application.getStatus().name());

        assertEquals(
                "Isletme bilgileri yetersiz",
                application.getRejectionReason());

        assertNotNull(application.getReviewedAt());

        User updatedUser = userRepository
                .findById(customer.getId())
                .orElseThrow();

        assertEquals("CUSTOMER", updatedUser.getRole());

        assertTrue(
                barberShopRepository
                        .findByOwnerId(customer.getId())
                        .isEmpty());
        auditEvent(admin.getId(), "ADMIN", "APPLICATION_REJECTED", "BARBER_APPLICATION", applicationId, null, 1);
    }

    @Test void creationAndApprovalAudited() throws Exception {
        Long id = createApplication(customerToken);
        auditEvent(customer.getId(), "CUSTOMER", "APPLICATION_CREATED", "BARBER_APPLICATION", id, null, 1);
        approveApplication(id);
        auditEvent(admin.getId(), "ADMIN", "APPLICATION_APPROVED", "BARBER_APPLICATION", id, null, 1);
    }
}
