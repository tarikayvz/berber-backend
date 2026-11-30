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
class OwnerApiIntegrationTest extends BaseIntegrationTest {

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

    @Test
    void shouldListOwnShops() throws Exception {

        mockMvc.perform(get(OWNER_URL + "/shops")
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id")
                        .value(shop.getId().intValue()))
                .andExpect(jsonPath("$[0].name")
                        .value("Elite Test Barber"));
    }

    // ==========================================
    // 2. BASKA ISLETMELERI GOREMEME
    // ==========================================

    @Test
    void shouldNotExposeOtherOwnersShops()
            throws Exception {

        mockMvc.perform(get(OWNER_URL + "/shops")
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id")
                        .value(org.hamcrest.Matchers.not(
                                org.hamcrest.Matchers.hasItem(
                                        anotherShop.getId()
                                                .intValue()))));
    }

    // ==========================================
    // 3. ISLETME GUNCELLEME
    // ==========================================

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
    }

    // ==========================================
    // 4. BASKA ISLETMEYI GUNCELLEYEMEME
    // ==========================================

    @Test
    void shouldPreventUpdatingAnotherOwnersShop()
            throws Exception {

        mockMvc.perform(put(
                OWNER_URL + "/shops/{id}",
                anotherShop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(shopJson("Yetkisiz Guncelleme")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        BarberShop unchangedShop = barberShopRepository
                .findById(anotherShop.getId())
                .orElseThrow();

        assertEquals(
                "Diger Test Barber",
                unchangedShop.getName());
    }

    // ==========================================
    // 5. GECERSIZ ISLETME BILGILERI
    // ==========================================

    @Test
    void shouldRejectInvalidShopUpdate()
            throws Exception {

        mockMvc.perform(put(
                OWNER_URL + "/shops/{id}",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(shopJson("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ==========================================
    // 6. CALISAN OLUSTURMA
    // ==========================================

    @Test
    void shouldCreateEmployee() throws Exception {

        mockMvc.perform(post(
                OWNER_URL + "/shops/{id}/employees",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(employeeJson("Ahmet Kaya")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name")
                        .value("Ahmet Kaya"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.shopId")
                        .value(shop.getId().intValue()));

        assertEquals(
                2,
                employeeRepository
                        .findByBarberShopId(shop.getId())
                        .size());
    }

    // ==========================================
    // 7. CALISANLARI LISTELEME
    // ==========================================

    @Test
    void shouldListOwnShopEmployees() throws Exception {

        mockMvc.perform(get(
                OWNER_URL + "/shops/{id}/employees",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name")
                        .value("Mehmet Yilmaz"));
    }

    // ==========================================
    // 8. CALISAN GUNCELLEME
    // ==========================================

    @Test
    void shouldUpdateEmployee() throws Exception {

        mockMvc.perform(put(
                OWNER_URL + "/employees/{id}",
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(employeeJson("Mehmet Kaya")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name")
                        .value("Mehmet Kaya"));

        Employee updatedEmployee = employeeRepository
                .findById(employee.getId())
                .orElseThrow();

        assertEquals(
                "Mehmet Kaya",
                updatedEmployee.getName());
    }

    // ==========================================
    // 9. CALISAN PASIFLESTIRME
    // ==========================================

    @Test
    void shouldDeactivateEmployee() throws Exception {

        mockMvc.perform(patch(
                OWNER_URL + "/employees/{id}/deactivate",
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        Employee updatedEmployee = employeeRepository
                .findById(employee.getId())
                .orElseThrow();

        assertFalse(updatedEmployee.isActive());
    }

    // ==========================================
    // 10. CALISAN AKTIFLESTIRME
    // ==========================================

    @Test
    void shouldActivateEmployee() throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        mockMvc.perform(patch(
                OWNER_URL + "/employees/{id}/activate",
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true));

        Employee updatedEmployee = employeeRepository
                .findById(employee.getId())
                .orElseThrow();

        assertTrue(updatedEmployee.isActive());
    }

    // ==========================================
    // 11. BASKA ISLETMEYE CALISAN EKLEYEMEME
    // ==========================================

    @Test
    void shouldPreventCreatingEmployeeForAnotherShop()
            throws Exception {

        mockMvc.perform(post(
                OWNER_URL + "/shops/{id}/employees",
                anotherShop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(employeeJson("Yetkisiz Calisan")))
                .andExpect(status().isNotFound());

        assertEquals(
                1,
                employeeRepository
                        .findByBarberShopId(anotherShop.getId())
                        .size());
    }

    // ==========================================
    // 12. BASKA CALISANI GUNCELLEYEMEME
    // ==========================================

    @Test
    void shouldPreventUpdatingAnotherOwnersEmployee()
            throws Exception {

        mockMvc.perform(put(
                OWNER_URL + "/employees/{id}",
                anotherEmployee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(employeeJson("Yetkisiz Guncelleme")))
                .andExpect(status().isNotFound());

        Employee unchangedEmployee = employeeRepository
                .findById(anotherEmployee.getId())
                .orElseThrow();

        assertEquals(
                "Ali Demir",
                unchangedEmployee.getName());
    }

    // ==========================================
    // 13. BOS CALISAN ADI
    // ==========================================

    @Test
    void shouldRejectBlankEmployeeName()
            throws Exception {

        mockMvc.perform(post(
                OWNER_URL + "/shops/{id}/employees",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(employeeJson("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ==========================================
    // 14. HIZMET OLUSTURMA
    // ==========================================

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
    }

    // ==========================================
    // 15. HIZMETLERI LISTELEME
    // ==========================================

    @Test
    void shouldListOwnShopServices() throws Exception {

        mockMvc.perform(get(
                OWNER_URL + "/shops/{id}/services",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name")
                        .value("Sac Kesimi"));
    }

    // ==========================================
    // 16. HIZMET GUNCELLEME
    // ==========================================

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
    }

    // ==========================================
    // 17. HIZMET PASIFLESTIRME
    // ==========================================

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
    }

    // ==========================================
    // 18. HIZMET AKTIFLESTIRME
    // ==========================================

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
    }

    // ==========================================
    // 19. NEGATIF HIZMET FIYATI
    // ==========================================

    @Test
    void shouldRejectNegativeServicePrice()
            throws Exception {

        mockMvc.perform(post(
                OWNER_URL + "/shops/{id}/services",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(serviceJson(
                        "Gecersiz Hizmet",
                        "-100.00",
                        30)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ==========================================
    // 20. GECERSIZ HIZMET SURESI
    // ==========================================

    @Test
    void shouldRejectInvalidServiceDuration()
            throws Exception {

        mockMvc.perform(post(
                OWNER_URL + "/shops/{id}/services",
                shop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(serviceJson(
                        "Gecersiz Hizmet",
                        "300.00",
                        0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // ==========================================
    // 21. BASKA ISLETMEYE HIZMET EKLEYEMEME
    // ==========================================

    @Test
    void shouldPreventCreatingServiceForAnotherShop()
            throws Exception {

        mockMvc.perform(post(
                OWNER_URL + "/shops/{id}/services",
                anotherShop.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(serviceJson(
                        "Yetkisiz Hizmet",
                        "300.00",
                        30)))
                .andExpect(status().isNotFound());

        assertEquals(
                1,
                barberServiceRepository
                        .findByBarberShopId(anotherShop.getId())
                        .size());
    }

    // ==========================================
    // 22. BASKA HIZMETI GUNCELLEYEMEME
    // ==========================================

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
    }

    // ==========================================
    // 23. MUSTERI YETKI KONTROLU
    // ==========================================

    @Test
    void shouldPreventCustomerFromAccessingOwnerApi()
            throws Exception {

        mockMvc.perform(get(OWNER_URL + "/shops")
                .header(
                        "Authorization",
                        bearer(customerToken)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    // ==========================================
    // 24. TOKEN OLMADAN ERISIM
    // ==========================================

    @Test
    void shouldRejectUnauthenticatedOwnerRequest()
            throws Exception {

        mockMvc.perform(get(OWNER_URL + "/shops"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }
}