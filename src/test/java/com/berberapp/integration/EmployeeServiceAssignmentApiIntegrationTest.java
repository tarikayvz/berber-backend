package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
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
import com.berberapp.entity.EmployeeServiceAssignment;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.AppointmentRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class EmployeeServiceAssignmentApiIntegrationTest
        extends BaseIntegrationTest {

    private static final String OWNER_URL =
            "/api/owner";

    private static final String PASSWORD =
            "GucluSifre123!";

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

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
    private EmployeeServiceAssignmentRepository
            assignmentRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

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

    private Employee secondEmployee;

    private Employee anotherEmployee;

    private BarberService service;

    private BarberService secondService;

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

        secondEmployee = createEmployee(
                shop,
                "Ahmet Kaya");

        anotherEmployee = createEmployee(
                anotherShop,
                "Ali Demir");

        service = createService(
                shop,
                "Sac Kesimi");

        secondService = createService(
                shop,
                "Sakal Kesimi");

        anotherService = createService(
                anotherShop,
                "Cilt Bakimi");

        ownerToken =
                jwtService.generateToken(owner);

        customerToken =
                jwtService.generateToken(customer);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private User createUser(
            String name,
            String role) {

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

        employee.setSpecialization("Sac ve sakal");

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

        return barberServiceRepository
                .saveAndFlush(service);
    }

    private EmployeeServiceAssignment createAssignment(
            Employee employee,
            BarberService service) {

        EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();

        assignment.setEmployee(employee);

        assignment.setService(service);

        return assignmentRepository
                .saveAndFlush(assignment);
    }

    private Appointment createFutureAppointment(
            Employee employee,
            BarberService service) {

        LocalDateTime startDateTime =
                LocalDateTime.now(ZONE_ID)
                        .plusDays(7)
                        .withHour(10)
                        .withMinute(0)
                        .withSecond(0)
                        .withNano(0);

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(
                employee.getBarberShop());

        appointment.setEmployee(employee);

        appointment.setService(service);

        appointment.setServiceName(service.getName());

        appointment.setTotalPrice(service.getPrice());

        appointment.setDurationMinutes(
                service.getDurationMinutes());

        appointment.setStartDateTime(startDateTime);

        appointment.setEndDateTime(
                startDateTime.plusMinutes(
                        service.getDurationMinutes()));

        appointment.setStatus(
                AppointmentStatus.CONFIRMED);

        appointment.setCustomerNote("Test randevusu");

        return appointmentRepository
                .saveAndFlush(appointment);
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String assignmentJson(Long serviceId) {

        return """
                {
                    "serviceId": %s
                }
                """.formatted(serviceId);
    }

    private String employeeServicesUrl() {

        return OWNER_URL
                + "/employees/{employeeId}/services";
    }

    private String serviceEmployeesUrl() {

        return OWNER_URL
                + "/services/{serviceId}/employees";
    }

    private String removeAssignmentUrl() {

        return OWNER_URL
                + "/employees/{employeeId}"
                + "/services/{serviceId}";
    }

    // ==========================================
    // 1. BASARILI HIZMET ATAMA
    // ==========================================

    @Test
    void shouldAssignServiceSuccessfully()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(service.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.employeeId")
                        .value(employee.getId().intValue()))
                .andExpect(jsonPath("$.employeeName")
                        .value("Mehmet Yilmaz"))
                .andExpect(jsonPath("$.serviceId")
                        .value(service.getId().intValue()))
                .andExpect(jsonPath("$.serviceName")
                        .value("Sac Kesimi"))
                .andExpect(jsonPath("$.employeeActive")
                        .value(true))
                .andExpect(jsonPath("$.serviceActive")
                        .value(true));

        assertTrue(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                employee.getId(),
                                service.getId()));
    }

    // ==========================================
    // 2. TEKRAR HIZMET ATAMA
    // ==========================================

    @Test
    void shouldRejectDuplicateAssignment()
            throws Exception {

        createAssignment(employee, service);

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(service.getId())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status")
                        .value(409))
                .andExpect(jsonPath("$.code")
                        .value("ASSIGNMENT_ALREADY_EXISTS"));

        assertEquals(
                1,
                assignmentRepository
                        .findByEmployeeId(employee.getId())
                        .size());
    }

    // ==========================================
    // 3. CALISANIN HIZMETLERINI LISTELE
    // ==========================================

    @Test
    void shouldListEmployeeServices()
            throws Exception {

        createAssignment(employee, service);

        createAssignment(employee, secondService);

        mockMvc.perform(get(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(2))
                .andExpect(jsonPath("$[*].serviceName")
                        .value(org.hamcrest.Matchers
                                .containsInAnyOrder(
                                        "Sac Kesimi",
                                        "Sakal Kesimi")));
    }

    // ==========================================
    // 4. HIZMETIN CALISANLARINI LISTELE
    // ==========================================

    @Test
    void shouldListServiceEmployees()
            throws Exception {

        createAssignment(employee, service);

        createAssignment(secondEmployee, service);

        mockMvc.perform(get(
                serviceEmployeesUrl(),
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()")
                        .value(2))
                .andExpect(jsonPath("$[*].employeeName")
                        .value(org.hamcrest.Matchers
                                .containsInAnyOrder(
                                        "Mehmet Yilmaz",
                                        "Ahmet Kaya")));
    }

    // ==========================================
    // 5. HIZMET ESLESTIRMESINI KALDIR
    // ==========================================

    @Test
    void shouldRemoveAssignment()
            throws Exception {

        createAssignment(employee, service);

        mockMvc.perform(delete(
                removeAssignmentUrl(),
                employee.getId(),
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNoContent());

        assertFalse(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                employee.getId(),
                                service.getId()));

        assertTrue(
                employeeRepository
                        .existsById(employee.getId()));

        assertTrue(
                barberServiceRepository
                        .existsById(service.getId()));
    }

    // ==========================================
    // 6. OLMAYAN ESLESTIRMEYI KALDIRMA
    // ==========================================

    @Test
    void shouldRejectRemovingUnknownAssignment()
            throws Exception {

        mockMvc.perform(delete(
                removeAssignmentUrl(),
                employee.getId(),
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code")
                        .value("ASSIGNMENT_NOT_FOUND"));
    }

    // ==========================================
    // 7. PASIF CALISANA HIZMET ATAMA
    // ==========================================

    @Test
    void shouldRejectAssignmentToInactiveEmployee()
            throws Exception {

        employee.setActive(false);

        employeeRepository.saveAndFlush(employee);

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(service.getId())))
                .andExpect(status().isBadRequest());

        assertFalse(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                employee.getId(),
                                service.getId()));
    }

    // ==========================================
    // 8. PASIF HIZMET ATAMA
    // ==========================================

    @Test
    void shouldRejectInactiveServiceAssignment()
            throws Exception {

        service.setActive(false);

        barberServiceRepository.saveAndFlush(service);

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(service.getId())))
                .andExpect(status().isBadRequest());

        assertFalse(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                employee.getId(),
                                service.getId()));
    }

    // ==========================================
    // 9. BASKA ISLETMENIN HIZMETINI ATAMA
    // ==========================================

    @Test
    void shouldPreventAssigningAnotherOwnersService()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(
                        anotherService.getId())))
                .andExpect(status().isNotFound());

        assertFalse(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                employee.getId(),
                                anotherService.getId()));
    }

    // ==========================================
    // 10. BASKA ISLETMENIN CALISANINA ATAMA
    // ==========================================

    @Test
    void shouldPreventAssigningToAnotherOwnersEmployee()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                anotherEmployee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(service.getId())))
                .andExpect(status().isNotFound());

        assertFalse(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                anotherEmployee.getId(),
                                service.getId()));
    }

    // ==========================================
    // 11. OLMAYAN CALISANA HIZMET ATAMA
    // ==========================================

    @Test
    void shouldRejectUnknownEmployee()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                Long.MAX_VALUE)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(service.getId())))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 12. OLMAYAN HIZMETI ATAMA
    // ==========================================

    @Test
    void shouldRejectUnknownService()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(Long.MAX_VALUE)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 13. NULL HIZMET ID
    // ==========================================

    @Test
    void shouldRejectNullServiceId()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(null)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400));
    }

    // ==========================================
    // 14. NEGATIF HIZMET ID
    // ==========================================

    @Test
    void shouldRejectNegativeServiceId()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(-1L)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status")
                        .value(400));
    }

    // ==========================================
    // 15. BASKA CALISANIN HIZMETLERINI LISTELEME
    // ==========================================

    @Test
    void shouldPreventListingAnotherOwnersEmployeeServices()
            throws Exception {

        createAssignment(
                anotherEmployee,
                anotherService);

        mockMvc.perform(get(
                employeeServicesUrl(),
                anotherEmployee.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 16. BASKA HIZMETIN CALISANLARINI LISTELEME
    // ==========================================

    @Test
    void shouldPreventListingAnotherOwnersServiceEmployees()
            throws Exception {

        createAssignment(
                anotherEmployee,
                anotherService);

        mockMvc.perform(get(
                serviceEmployeesUrl(),
                anotherService.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound());
    }

    // ==========================================
    // 17. BASKA ISLETMENIN ESLESTIRMESINI SILME
    // ==========================================

    @Test
    void shouldPreventRemovingAnotherOwnersAssignment()
            throws Exception {

        createAssignment(
                anotherEmployee,
                anotherService);

        mockMvc.perform(delete(
                removeAssignmentUrl(),
                anotherEmployee.getId(),
                anotherService.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isNotFound());

        assertTrue(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                anotherEmployee.getId(),
                                anotherService.getId()));
    }

    // ==========================================
    // 18. AKTIF RANDEVU VARSA ESLESTIRMEYI SILME
    // ==========================================

    @Test
    void shouldRejectRemovingAssignmentWithActiveAppointment()
            throws Exception {

        createAssignment(employee, service);

        Appointment appointment =
                createFutureAppointment(employee, service);

        mockMvc.perform(delete(
                removeAssignmentUrl(),
                employee.getId(),
                service.getId())
                .header(
                        "Authorization",
                        bearer(ownerToken)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status")
                        .value(409))
                .andExpect(jsonPath("$.code")
                        .value("ACTIVE_APPOINTMENTS_EXIST"));

        assertTrue(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                employee.getId(),
                                service.getId()));

        Appointment unchangedAppointment =
                appointmentRepository
                        .findById(appointment.getId())
                        .orElseThrow();

        assertEquals(
                AppointmentStatus.CONFIRMED,
                unchangedAppointment.getStatus());
    }

    // ==========================================
    // 19. MUSTERI YETKI KONTROLU
    // ==========================================

    @Test
    void shouldPreventCustomerFromAssigningService()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .header(
                        "Authorization",
                        bearer(customerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(service.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status")
                        .value(403));

        assertFalse(
                assignmentRepository
                        .existsByEmployeeIdAndServiceId(
                                employee.getId(),
                                service.getId()));
    }

    // ==========================================
    // 20. TOKEN OLMADAN HIZMET ATAMA
    // ==========================================

    @Test
    void shouldRejectUnauthenticatedAssignment()
            throws Exception {

        mockMvc.perform(post(
                employeeServicesUrl(),
                employee.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(assignmentJson(service.getId())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status")
                        .value(401));
    }
}