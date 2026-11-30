package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.User;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Appointment;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.AppointmentRepository;

import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Transactional
class OwnerAppointmentAuditIntegrationTest
        extends BaseIntegrationTest {

    private static final String APPOINTMENT_URL =
            "/api/owner/appointments";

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
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private User owner;

    private User anotherOwner;

    private User customer;

    private User anotherCustomer;

    private BarberShop shop;

    private BarberShop anotherShop;

    private Employee employee;

    private Employee secondEmployee;

    private Employee anotherEmployee;

    private BarberService service;

    private BarberService anotherService;

    private String ownerToken;

    private String customerToken;

    private LocalDate appointmentDate;

    private LocalDateTime futureStart;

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

        anotherCustomer = createUser(
                "Diger Musteri",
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

        anotherService = createService(
                anotherShop,
                "Sakal Kesimi");

        ownerToken =
                jwtService.generateToken(owner);

        customerToken =
                jwtService.generateToken(customer);

        appointmentDate =
                LocalDate.now(ZONE_ID).plusDays(7);

        futureStart =
                appointmentDate.atTime(10, 0);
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

        shop.setDescription("Test isletmesi");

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

    private Appointment createAppointment(
            User customer,
            Employee employee,
            BarberService service,
            LocalDateTime start,
            AppointmentStatus status,
            BigDecimal price) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setBarberShop(
                employee.getBarberShop());

        appointment.setEmployee(employee);

        appointment.setService(service);

        appointment.setServiceName(service.getName());

        appointment.setTotalPrice(price);

        appointment.setDurationMinutes(
                service.getDurationMinutes());

        appointment.setStartDateTime(start);

        appointment.setEndDateTime(
                start.plusMinutes(
                        service.getDurationMinutes()));

        appointment.setStatus(status);

        appointment.setCustomerNote("Test randevusu");

        return appointmentRepository
                .saveAndFlush(appointment);
    }

    private Appointment createOwnAppointment(
            AppointmentStatus status,
            LocalDateTime start) {

        return createAppointment(
                customer,
                employee,
                service,
                start,
                status,
                service.getPrice());
    }

    private Appointment createAnotherShopAppointment() {

        return createAppointment(
                anotherCustomer,
                anotherEmployee,
                anotherService,
                futureStart,
                AppointmentStatus.PENDING,
                anotherService.getPrice());
    }

    private Appointment getAppointment(Long id) {

        return appointmentRepository
                .findById(id)
                .orElseThrow();
    }

    private void assertAppointmentStatus(
            Long appointmentId,
            AppointmentStatus expectedStatus) {

        assertEquals(
                expectedStatus,
                getAppointment(appointmentId)
                        .getStatus());
    }

    private String bearer(String token) {

        return "Bearer " + token;
    }

    private String reasonJson(String reason) {

        return """
                {
                    "reason": "%s"
                }
                """.formatted(reason);
    }

    private ResultActions listAppointments(
            Long shopId,
            LocalDate startDate,
            LocalDate endDate,
            Long employeeId,
            AppointmentStatus status)
            throws Exception {

        var request = get(
                APPOINTMENT_URL + "/shop/{shopId}",
                shopId)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .param(
                        "startDate",
                        startDate.toString())
                .param(
                        "endDate",
                        endDate.toString());

        if (employeeId != null) {

            request.param(
                    "employeeId",
                    employeeId.toString());
        }

        if (status != null) {

            request.param(
                    "status",
                    status.name());
        }

        return mockMvc.perform(request);
    }

    private ResultActions changeStatus(
            Long appointmentId,
            String action)
            throws Exception {

        return mockMvc.perform(patch(
                APPOINTMENT_URL + "/{id}/" + action,
                appointmentId)
                .header(
                        "Authorization",
                        bearer(ownerToken)));
    }

    private ResultActions changeStatusWithReason(
            Long appointmentId,
            String action,
            String reason)
            throws Exception {

        return mockMvc.perform(patch(
                APPOINTMENT_URL + "/{id}/" + action,
                appointmentId)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .contentType(MediaType.APPLICATION_JSON)
                .content(reasonJson(reason)));
    }

    private ResultActions getDailySummary(
            Long shopId,
            LocalDate date)
            throws Exception {

        return mockMvc.perform(get(
                APPOINTMENT_URL
                        + "/shop/{shopId}/summary",
                shopId)
                .header(
                        "Authorization",
                        bearer(ownerToken))
                .param("date", date.toString()));
    }

    // ==========================================
    // 1. ISLETMENIN RANDEVULARINI LISTELEME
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
    void shouldConfirmPendingAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        changeStatus(
                appointment.getId(),
                "confirm")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CONFIRMED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CONFIRMED);
        auditEvent(owner.getId(), "BARBER_OWNER", "APPOINTMENT_CONFIRMED", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldRejectPendingAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        changeStatusWithReason(
                appointment.getId(),
                "reject",
                "Isletme musait degil")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("REJECTED"))
                .andExpect(jsonPath("$.cancellationReason")
                        .value("Isletme musait degil"));

        Appointment rejected =
                getAppointment(appointment.getId());

        assertEquals(
                AppointmentStatus.REJECTED,
                rejected.getStatus());

        assertEquals(
                "Isletme musait degil",
                rejected.getCancellationReason());
        auditEvent(owner.getId(), "BARBER_OWNER", "APPOINTMENT_REJECTED", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldCancelPendingAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.PENDING,
                        futureStart);

        changeStatusWithReason(
                appointment.getId(),
                "cancel",
                "Isletme kapali olacak")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("CANCELLED"))
                .andExpect(jsonPath("$.cancellationReason")
                        .value("Isletme kapali olacak"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.CANCELLED);
        auditEvent(owner.getId(), "BARBER_OWNER", "APPOINTMENT_CANCELLED", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldStartConfirmedAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(5));

        changeStatus(
                appointment.getId(),
                "start")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("IN_PROGRESS"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.IN_PROGRESS);
        auditEvent(owner.getId(), "BARBER_OWNER", "APPOINTMENT_STARTED", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldCompleteInProgressAppointment()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        LocalDateTime.now(ZONE_ID)
                                .minusMinutes(20));

        changeStatus(
                appointment.getId(),
                "complete")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("COMPLETED"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.COMPLETED);
        auditEvent(owner.getId(), "BARBER_OWNER", "APPOINTMENT_COMPLETED", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldMarkAppointmentAsNoShow()
            throws Exception {

        Appointment appointment =
                createOwnAppointment(
                        AppointmentStatus.CONFIRMED,
                        LocalDateTime.now(ZONE_ID)
                                .minusHours(2));

        changeStatus(
                appointment.getId(),
                "no-show")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("NO_SHOW"));

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.NO_SHOW);
        auditEvent(owner.getId(), "BARBER_OWNER", "APPOINTMENT_NO_SHOW", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldPreventConfirmingAnotherOwnersAppointment()
            throws Exception {

        Appointment appointment =
                createAnotherShopAppointment();

        changeStatus(
                appointment.getId(),
                "confirm")
                .andExpect(status().isNotFound());

        assertAppointmentStatus(
                appointment.getId(),
                AppointmentStatus.PENDING);
        auditEvent(owner.getId(), "BARBER_OWNER", "APPOINTMENT_CONFIRMED", "APPOINTMENT", appointment.getId(), null, 0);
    }
}
