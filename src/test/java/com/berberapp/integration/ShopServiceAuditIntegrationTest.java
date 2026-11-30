package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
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
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberService;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class ShopServiceAuditIntegrationTest extends BaseIntegrationTest {

    private static final String OWNER_URL = "/api/owner";

    private static final String PASSWORD = "GucluSifre123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User owner;

    private User anotherOwner;

    private User customer;

    private BarberShop shop;

    private BarberShop anotherShop;

    private Employee employee;

    private Employee anotherEmployee;

    private BarberService service;

    private BarberService anotherService;

    private String ownerToken;

    private String customerToken;

    // ==========================================
    // TEST VERILERINI HAZIRLA
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = createUser(
                "Test Berber Sahibi",
                "BARBER_OWNER");

        anotherOwner = createUser(
                "Diger Berber Sahibi",
                "BARBER_OWNER");

        customer = createUser(
                "Test Musteri",
                "CUSTOMER");

        shop = createShop(
                owner,
                "Elite Test Barber");

        anotherShop = createShop(
                anotherOwner,
                "Diger Test Barber");

        employee = createEmployee(
                shop,
                "Mehmet Yilmaz");

        anotherEmployee = createEmployee(
                anotherShop,
                "Ali Demir");

        service = createService(
                shop,
                "Sac Kesimi");

        anotherService = createService(
                anotherShop,
                "Sakal Kesimi");

        ownerToken = jwtService.generateToken(owner);

        customerToken = jwtService.generateToken(customer);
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

    private BarberShop createShop(
            User owner,
            String name) {

        BarberShop shop = new BarberShop();

        shop.setName(name);

        shop.setCity("Samsun");

        shop.setDistrict("Atakum");

        shop.setAddress("Test Mahallesi No 10");

        shop.setPhone("05551234567");

        shop.setDescription("Test berber isletmesi");

        shop.setOwner(owner);

        return barberShopRepository.saveAndFlush(shop);
    }

    private Employee createEmployee(
            BarberShop shop,
            String name) {

        Employee employee = new Employee();

        employee.setName(name);

        employee.setPhone("05559876543");

        employee.setSpecialization("Sac kesimi");

        employee.setDescription("Test calisani");

        employee.setActive(true);

        employee.setBarberShop(shop);

        return employeeRepository.saveAndFlush(employee);
    }

    private BarberService createService(
            BarberShop shop,
            String name) {

        BarberService service = new BarberService();

        service.setName(name);

        service.setDescription("Test hizmeti");

        service.setPrice(new BigDecimal("300.00"));

        service.setDurationMinutes(30);

        service.setActive(true);

        service.setBarberShop(shop);

        return barberServiceRepository.saveAndFlush(service);
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String shopJson(String name) {

        return """
                {
                    "name": "%s",
                    "city": "Samsun",
                    "district": "Ilkadim",
                    "address": "Yeni Mahalle No 20",
                    "phone": "05551112233",
                    "description": "Guncellenmis isletme"
                }
                """.formatted(name);
    }

    private String employeeJson(String name) {

        return """
                {
                    "name": "%s",
                    "phone": "05554443322",
                    "specialization": "Sac ve sakal",
                    "description": "Profesyonel berber"
                }
                """.formatted(name);
    }

    private String serviceJson(
            String name,
            String price,
            int durationMinutes) {

        return """
                {
                    "name": "%s",
                    "description": "Test hizmet aciklamasi",
                    "price": %s,
                    "durationMinutes": %d
                }
                """.formatted(
                        name,
                        price,
                        durationMinutes);
    }

    // ==========================================
    // 1. KENDI ISLETMELERINI LISTELE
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
    void shouldUpdateOwnShop() throws Exception {

        mockMvc.perform(put(
                OWNER_URL + "/shops/{id}",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(shopJson("Premium Barber")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Premium Barber"))
                .andExpect(jsonPath("$.district")
                        .value("Ilkadim"));

        BarberShop updatedShop = barberShopRepository
                .findById(shop.getId())
                .orElseThrow();

        assertEquals(
                "Premium Barber",
                updatedShop.getName());

        assertEquals(
                "Yeni Mahalle No 20",
                updatedShop.getAddress());
        auditEvent(owner.getId(), "BARBER_OWNER", "SHOP_UPDATED", "BARBER_SHOP", shop.getId(), null, 1);
    }

    @Test
    void shouldCreateService() throws Exception {

        mockMvc.perform(post(
                OWNER_URL + "/shops/{id}/services",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(serviceJson(
                        "Cilt Bakimi",
                        "500.00",
                        60)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name")
                        .value("Cilt Bakimi"))
                .andExpect(jsonPath("$.price").value(500.0))
                .andExpect(jsonPath("$.durationMinutes")
                        .value(60))
                .andExpect(jsonPath("$.active").value(true));

        assertEquals(
                2,
                barberServiceRepository
                        .findByBarberShopId(shop.getId())
                        .size());
        auditEvent(owner.getId(), "BARBER_OWNER", "SERVICE_CREATED", "BARBER_SERVICE", barberServiceRepository.findByBarberShopId(shop.getId()).stream().filter(s -> s.getName().equals("Cilt Bakimi")).findFirst().orElseThrow().getId(), null, 1);
    }

    @Test
    void shouldUpdateService() throws Exception {

        mockMvc.perform(put(
                OWNER_URL + "/services/{id}",
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(serviceJson(
                        "Premium Sac Kesimi",
                        "450.00",
                        45)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Premium Sac Kesimi"))
                .andExpect(jsonPath("$.price").value(450.0))
                .andExpect(jsonPath("$.durationMinutes")
                        .value(45));

        BarberService updatedService = barberServiceRepository
                .findById(service.getId())
                .orElseThrow();

        assertEquals(
                "Premium Sac Kesimi",
                updatedService.getName());

        assertEquals(
                0,
                new BigDecimal("450.00")
                        .compareTo(updatedService.getPrice()));

        assertEquals(
                45,
                updatedService.getDurationMinutes());
        auditEvent(owner.getId(), "BARBER_OWNER", "SERVICE_UPDATED", "BARBER_SERVICE", service.getId(), null, 1);
    }

    @Test
    void shouldDeactivateService() throws Exception {

        mockMvc.perform(patch(
                OWNER_URL + "/services/{id}/deactivate",
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        BarberService updatedService = barberServiceRepository
                .findById(service.getId())
                .orElseThrow();

        assertFalse(updatedService.isActive());
        auditEvent(owner.getId(), "BARBER_OWNER", "SERVICE_DEACTIVATED", "BARBER_SERVICE", service.getId(), null, 1);
    }

    @Test
    void shouldActivateService() throws Exception {

        service.setActive(false);

        barberServiceRepository.saveAndFlush(service);

        mockMvc.perform(patch(
                OWNER_URL + "/services/{id}/activate",
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        BarberService updatedService = barberServiceRepository
                .findById(service.getId())
                .orElseThrow();

        assertTrue(updatedService.isActive());
        auditEvent(owner.getId(), "BARBER_OWNER", "SERVICE_ACTIVATED", "BARBER_SERVICE", service.getId(), null, 1);
    }

    @Test
    void shouldPreventUpdatingAnotherOwnersService()
            throws Exception {

        mockMvc.perform(put(
                OWNER_URL + "/services/{id}",
                anotherService.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(serviceJson(
                        "Yetkisiz Guncelleme",
                        "1.00",
                        5)))
                .andExpect(status().isNotFound());

        BarberService unchangedService = barberServiceRepository
                .findById(anotherService.getId())
                .orElseThrow();

        assertEquals(
                "Sakal Kesimi",
                unchangedService.getName());

        assertEquals(
                0,
                new BigDecimal("300.00")
                        .compareTo(unchangedService.getPrice()));
        auditEvent(owner.getId(), "BARBER_OWNER", "SERVICE_UPDATED", "BARBER_SERVICE", anotherService.getId(), null, 0);
    }

    @Test void repeatedServiceLifecycleDoesNotDuplicateAudit() throws Exception {
        for (String action : new String[]{"deactivate", "activate"}) {
            for (int i=0;i<2;i++) mockMvc.perform(patch(OWNER_URL + "/services/{id}/" + action, service.getId()).header("Authorization", bearer(ownerToken))).andExpect(status().isOk());
        }
        auditEvent(owner.getId(), "BARBER_OWNER", "SERVICE_DEACTIVATED", "BARBER_SERVICE", service.getId(), null, 1);
        auditEvent(owner.getId(), "BARBER_OWNER", "SERVICE_ACTIVATED", "BARBER_SERVICE", service.getId(), null, 1);
    }
}
