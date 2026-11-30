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
class BarberApplicationApiIntegrationTest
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

    @Test
    void shouldCreateApplicationSuccessfully()
            throws Exception {

        mockMvc.perform(post(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validApplicationJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.shopName")
                        .value("Elite Test Barber"))
                .andExpect(jsonPath("$.city")
                        .value("Samsun"))
                .andExpect(jsonPath("$.district")
                        .value("Atakum"))
                .andExpect(jsonPath("$.status")
                        .value("PENDING"));

        assertEquals(
                1,
                applicationRepository
                        .findByUserId(customer.getId())
                        .size());
    }

    // ==========================================
    // 2. TEKRAR BASVURU
    // ==========================================

    @Test
    void shouldRejectDuplicatePendingApplication()
            throws Exception {

        createApplication(customerToken);

        mockMvc.perform(post(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(validApplicationJson()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.code").isNotEmpty());

        assertEquals(
                1,
                applicationRepository
                        .findByUserId(customer.getId())
                        .size());
    }

    // ==========================================
    // 3. BOS ISLETME ADI
    // ==========================================

    @Test
    void shouldRejectBlankShopName() throws Exception {

        mockMvc.perform(post(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson(
                        "",
                        "Samsun",
                        "Atakum",
                        "Test Adres",
                        "05551234567")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.code").isNotEmpty());
    }

    // ==========================================
    // 4. BOS SEHIR
    // ==========================================

    @Test
    void shouldRejectBlankCity() throws Exception {

        mockMvc.perform(post(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson(
                        "Test Barber",
                        "",
                        "Atakum",
                        "Test Adres",
                        "05551234567")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 5. BOS ILCE
    // ==========================================

    @Test
    void shouldRejectBlankDistrict() throws Exception {

        mockMvc.perform(post(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson(
                        "Test Barber",
                        "Samsun",
                        "",
                        "Test Adres",
                        "05551234567")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 6. BOS ADRES
    // ==========================================

    @Test
    void shouldRejectBlankAddress() throws Exception {

        mockMvc.perform(post(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson(
                        "Test Barber",
                        "Samsun",
                        "Atakum",
                        "",
                        "05551234567")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 7. BOS TELEFON
    // ==========================================

    @Test
    void shouldRejectBlankPhone() throws Exception {

        mockMvc.perform(post(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(applicationJson(
                        "Test Barber",
                        "Samsun",
                        "Atakum",
                        "Test Adres",
                        "")))
                .andExpect(status().isBadRequest());
    }

    // ==========================================
    // 8. KENDI BASVURULARINI LISTELE
    // ==========================================

    @Test
    void shouldListOwnApplications() throws Exception {

        createApplication(customerToken);

        mockMvc.perform(get(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].shopName")
                        .value("Elite Test Barber"))
                .andExpect(jsonPath("$[0].status")
                        .value("PENDING"));
    }

    // ==========================================
    // 9. BASKA MUSTERININ BASVURULARINI GOREMEME
    // ==========================================

    @Test
    void shouldNotExposeOtherCustomerApplications()
            throws Exception {

        createApplication(customerToken);

        mockMvc.perform(get(CUSTOMER_URL)
                .header(
                        "Authorization",
                        bearer(anotherCustomerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    // ==========================================
    // 10. ADMIN TUM BASVURULARI LISTELE
    // ==========================================

    @Test
    void shouldAllowAdminToListAllApplications()
            throws Exception {

        createApplication(customerToken);

        createApplication(anotherCustomerToken);

        mockMvc.perform(get(ADMIN_URL)
                .header(
                        "Authorization",
                        bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()")
                        .value(org.hamcrest.Matchers
                                .greaterThanOrEqualTo(2)));
    }

    // ==========================================
    // 11. ADMIN BEKLEYEN BASVURULARI LISTELE
    // ==========================================

    @Test
    void shouldListOnlyPendingApplications()
            throws Exception {

        Long approvedId =
                createApplication(customerToken);

        Long pendingId =
                createApplication(anotherCustomerToken);

        approveApplication(approvedId);

        mockMvc.perform(get(ADMIN_URL + "/pending")
                .header(
                        "Authorization",
                        bearer(adminToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].status")
                        .value(org.hamcrest.Matchers
                                .everyItem(
                                        org.hamcrest.Matchers
                                                .is("PENDING"))))
                .andExpect(jsonPath("$[*].id")
                        .value(org.hamcrest.Matchers
                                .hasItem(pendingId.intValue())))
                .andExpect(jsonPath("$[*].id")
                        .value(org.hamcrest.Matchers.not(
                                org.hamcrest.Matchers
                                        .hasItem(
                                                approvedId.intValue()))));
    }

    // ==========================================
    // 12. BASVURU ONAYLAMA
    // ==========================================

    @Test
    void shouldApproveApplication() throws Exception {

        Long applicationId =
                createApplication(customerToken);

        approveApplication(applicationId);

        var application = applicationRepository
                .findById(applicationId)
                .orElseThrow();

        assertEquals(
                "APPROVED",
                application.getStatus().name());

        assertNotNull(application.getReviewedAt());
    }

    // ==========================================
    // 13. KULLANICI ROLU DEGISTIRME
    // ==========================================

    @Test
    void shouldPromoteCustomerToBarberOwner()
            throws Exception {

        Long applicationId =
                createApplication(customerToken);

        approveApplication(applicationId);

        User updatedUser = userRepository
                .findById(customer.getId())
                .orElseThrow();

        assertEquals(
                "BARBER_OWNER",
                updatedUser.getRole());
    }

    // ==========================================
    // 14. ISLETME OLUSTURMA
    // ==========================================

    @Test
    void shouldCreateBarberShopAfterApproval()
            throws Exception {

        Long applicationId =
                createApplication(customerToken);

        approveApplication(applicationId);

        var shops = barberShopRepository
                .findByOwnerId(customer.getId());

        assertEquals(1, shops.size());

        var shop = shops.get(0);

        assertEquals(
                "Elite Test Barber",
                shop.getName());

        assertEquals("Samsun", shop.getCity());

        assertEquals("Atakum", shop.getDistrict());

        assertEquals(
                "Test Mahallesi No 10",
                shop.getAddress());

        assertEquals(
                "05551234567",
                shop.getPhone());

        assertEquals(
                customer.getId(),
                shop.getOwner().getId());
    }

    // ==========================================
    // 15. BASVURU REDDETME
    // ==========================================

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
    }

    // ==========================================
    // 16. BOS RET GEREKCESI
    // ==========================================

    @Test
    void shouldRejectBlankRejectionReason()
            throws Exception {

        Long applicationId =
                createApplication(customerToken);

        mockMvc.perform(patch(
                ADMIN_URL + "/{id}/reject",
                applicationId)
                .header(
                        "Authorization",
                        bearer(adminToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                            "reason": ""
                        }
                        """))
                .andExpect(status().isBadRequest());

        var application = applicationRepository
                .findById(applicationId)
                .orElseThrow();

        assertEquals(
                "PENDING",
                application.getStatus().name());
    }

    // ==========================================
    // 17. TEKRAR ONAYLAMA
    // ==========================================

    @Test
    void shouldRejectAlreadyApprovedApplication()
            throws Exception {

        Long applicationId =
                createApplication(customerToken);

        approveApplication(applicationId);

        mockMvc.perform(patch(
                ADMIN_URL + "/{id}/approve",
                applicationId)
                .header(
                        "Authorization",
                        bearer(adminToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertEquals(
                1,
                barberShopRepository
                        .findByOwnerId(customer.getId())
                        .size());
    }

    // ==========================================
    // 18. OLMAYAN BASVURU
    // ==========================================

    @Test
    void shouldReturnNotFoundForUnknownApplication()
            throws Exception {

        mockMvc.perform(patch(
                ADMIN_URL + "/{id}/approve",
                Long.MAX_VALUE)
                .header(
                        "Authorization",
                        bearer(adminToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ==========================================
    // 19. YETKISIZ ADMIN ISLEMI
    // ==========================================

    @Test
    void shouldPreventCustomerFromApprovingApplication()
            throws Exception {

        Long applicationId =
                createApplication(customerToken);

        mockMvc.perform(patch(
                ADMIN_URL + "/{id}/approve",
                applicationId)
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));

        var application = applicationRepository
                .findById(applicationId)
                .orElseThrow();

        assertEquals(
                "PENDING",
                application.getStatus().name());
    }

    // ==========================================
    // 20. TOKEN OLMADAN BASVURU
    // ==========================================

    @Test
    void shouldRejectUnauthenticatedApplication()
            throws Exception {

        mockMvc.perform(post(CUSTOMER_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(validApplicationJson()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}