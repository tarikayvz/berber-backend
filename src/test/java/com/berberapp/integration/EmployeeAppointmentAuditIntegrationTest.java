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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.security.JwtService;

import jakarta.persistence.EntityManager;

@AutoConfigureMockMvc
@Transactional
class EmployeeAppointmentAuditIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private EntityManager entityManager;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final String PASSWORD =
        "GucluSifre123!";

    private static final String BASE_PATH =
        "/api/employee/appointments";

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User customer;

    private User employeeAccount;

    private BarberShop shop;

    private Employee employee;

    private BarberService barberService;

    private String employeeToken;

    private LocalDateTime now;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        now = LocalDateTime.now(ZONE_ID);

        owner = createUser("BARBER_OWNER");

        customer = createUser("CUSTOMER");

        employeeAccount = createUser("EMPLOYEE");

        shop = createShop(owner);

        employee = createEmployee(
            shop,
            employeeAccount);

        barberService = createService(shop);

        employeeToken =
            jwtService.generateToken(employeeAccount);
    }

    // ==========================================
    // CREATE USER
    // ==========================================

    private User createUser(String role) {

        User user = new User();

        user.setName("Test Kullanici");

        user.setEmail(
            UUID.randomUUID() + "@example.com");

        user.setPassword(
            passwordEncoder.encode(PASSWORD));

        user.setPhone("05551234567");

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // CREATE SHOP
    // ==========================================

    private BarberShop createShop(User shopOwner) {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Test Barber Shop");
        barberShop.setCity("Samsun");
        barberShop.setDistrict("Atakum");
        barberShop.setAddress("Test Mahallesi No 10");
        barberShop.setPhone("05551234567");
        barberShop.setDescription("Test isletmesi");
        barberShop.setOwner(shopOwner);

        return barberShopRepository
            .saveAndFlush(barberShop);
    }

    // ==========================================
    // CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee(
            BarberShop barberShop,
            User account) {

        Employee newEmployee = new Employee();

        newEmployee.setName("Test Calisan");
        newEmployee.setPhone("05559876543");
        newEmployee.setSpecialization("Sac Kesimi");
        newEmployee.setDescription("Test calisan");
        newEmployee.setActive(true);
        newEmployee.setBarberShop(barberShop);
        newEmployee.setUser(account);

        return employeeRepository
            .saveAndFlush(newEmployee);
    }

    // ==========================================
    // CREATE SERVICE
    // ==========================================

    private BarberService createService(
            BarberShop barberShop) {

        BarberService service = new BarberService();

        service.setName("Sac Kesimi");

        service.setDescription(
            "Test sac kesimi hizmeti");

        service.setPrice(
            new BigDecimal("300.00"));

        service.setDurationMinutes(30);

        service.setActive(true);

        service.setBarberShop(barberShop);

        return barberServiceRepository
            .saveAndFlush(service);
    }

    // ==========================================
    // CREATE APPOINTMENT
    // ==========================================

    private Appointment createAppointment(
            Employee targetEmployee,
            BarberService targetService,
            AppointmentStatus status,
            LocalDateTime start,
            LocalDateTime end) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(customer);

        appointment.setEmployee(targetEmployee);

        appointment.setBarberShop(
            targetEmployee.getBarberShop());

        appointment.setService(targetService);

        appointment.setServiceName(
            targetService.getName());

        appointment.setTotalPrice(
            targetService.getPrice());

        appointment.setDurationMinutes(
            targetService.getDurationMinutes());

        appointment.setStartDateTime(start);

        appointment.setEndDateTime(end);

        appointment.setStatus(status);

        appointment.setCustomerNote(
            "Yanlar kisa olsun");

        return appointmentRepository
            .saveAndFlush(appointment);
    }

    // ==========================================
    // APPOINTMENT FIXTURES
    // ==========================================

    private Appointment createCurrentAppointment(
            AppointmentStatus status) {

        return createAppointment(
            employee,
            barberService,
            status,
            now.minusMinutes(10),
            now.plusMinutes(20));
    }

    private Appointment createFutureAppointment(
            AppointmentStatus status) {

        return createAppointment(
            employee,
            barberService,
            status,
            now.plusHours(1),
            now.plusHours(1).plusMinutes(30));
    }

    private Appointment createExpiredAppointment(
            AppointmentStatus status) {

        return createAppointment(
            employee,
            barberService,
            status,
            now.minusHours(2),
            now.minusMinutes(90));
    }

    // ==========================================
    // HTTP HELPERS
    // ==========================================

    private ResultActions performAction(
            Long appointmentId,
            String action,
            String token) throws Exception {

        return mockMvc.perform(

            patch(
                BASE_PATH + "/"
                + appointmentId + "/"
                + action)

                .header(
                    "Authorization",
                    "Bearer " + token));
    }

    private ResultActions start(
            Long appointmentId) throws Exception {

        return performAction(
            appointmentId,
            "start",
            employeeToken);
    }

    private ResultActions complete(
            Long appointmentId) throws Exception {

        return performAction(
            appointmentId,
            "complete",
            employeeToken);
    }

    private ResultActions noShow(
            Long appointmentId) throws Exception {

        return performAction(
            appointmentId,
            "no-show",
            employeeToken);
    }

    // ==========================================
    // DATABASE HELPERS
    // ==========================================

    private Appointment reloadAppointment(Long id) {

        entityManager.flush();
        entityManager.clear();

        return appointmentRepository
            .findById(id)
            .orElseThrow();
    }

    private void assertAppointmentStatus(
            Long id,
            AppointmentStatus expectedStatus) {

        Appointment appointment =
            reloadAppointment(id);

        assertEquals(
            expectedStatus,
            appointment.getStatus());
    }

    // ==========================================
    // NOTIFICATION HELPERS
    // ==========================================

    private long countNotifications(
            Long appointmentId,
            String notificationType,
            Long recipientId) {

        entityManager.flush();

        String deduplicationKey =
            "APPOINTMENT:"
            + appointmentId
            + ":"
            + notificationType
            + ":USER:"
            + recipientId;

        Number count = (Number) entityManager
            .createNativeQuery("""
                SELECT COUNT(*)
                FROM notifications
                WHERE deduplication_key = :key
                """)
            .setParameter(
                "key",
                deduplicationKey)
            .getSingleResult();

        return count.longValue();
    }

    private void assertNotificationCount(
            Long appointmentId,
            String type,
            long expectedCount) {

        assertEquals(
            expectedCount,
            countNotifications(
                appointmentId,
                type,
                customer.getId()));
    }

    // ==========================================
    // START APPOINTMENT TESTS
    // ==========================================

    // TEST 1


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
    void shouldStartConfirmedAppointment()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        start(appointment.getId())

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.id")
                .value(appointment.getId()))

            .andExpect(jsonPath("$.status")
                .value("IN_PROGRESS"))

            .andExpect(jsonPath("$.employeeId")
                .value(employee.getId()));

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.IN_PROGRESS);
        auditEvent(employeeAccount.getId(), "EMPLOYEE", "APPOINTMENT_STARTED", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldCompleteInProgressAppointment()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        complete(appointment.getId())

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.status")
                .value("COMPLETED"));

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.COMPLETED);
        auditEvent(employeeAccount.getId(), "EMPLOYEE", "APPOINTMENT_COMPLETED", "APPOINTMENT", appointment.getId(), null, 1);
    }

    @Test
    void shouldMarkExpiredAppointmentAsNoShow()
            throws Exception {

        Appointment appointment =
            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        noShow(appointment.getId())

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.status")
                .value("NO_SHOW"));

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.NO_SHOW);
        auditEvent(employeeAccount.getId(), "EMPLOYEE", "APPOINTMENT_NO_SHOW", "APPOINTMENT", appointment.getId(), null, 1);
    }
}
