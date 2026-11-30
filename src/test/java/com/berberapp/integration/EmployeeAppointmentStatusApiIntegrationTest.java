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
class EmployeeAppointmentStatusApiIntegrationTest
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
    }

    // TEST 2

    @Test
    void shouldRejectStartingPendingAppointment()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.PENDING);

        start(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // TEST 3

    @Test
    void shouldRejectStartingFutureAppointment()
            throws Exception {

        Appointment appointment =
            createFutureAppointment(
                AppointmentStatus.CONFIRMED);

        start(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_STARTED"));
    }

    // TEST 4

    @Test
    void shouldRejectStartingExpiredAppointment()
            throws Exception {

        Appointment appointment =
            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        start(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_TIME_EXPIRED"));
    }

    // TEST 5

    @Test
    void shouldRejectStartingCancelledAppointment()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CANCELLED);

        start(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // TEST 6

    @Test
    void shouldRejectStartingCompletedAppointment()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.COMPLETED);

        start(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // TEST 7

    @Test
    void shouldRejectStartingAppointmentTwice()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        start(appointment.getId())
            .andExpect(status().isOk());

        start(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // ==========================================
    // COMPLETE APPOINTMENT TESTS
    // ==========================================

    // TEST 8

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
    }

    // TEST 9

    @Test
    void shouldCompleteExpiredInProgressAppointment()
            throws Exception {

        Appointment appointment =
            createExpiredAppointment(
                AppointmentStatus.IN_PROGRESS);

        complete(appointment.getId())

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.status")
                .value("COMPLETED"));
    }

    // TEST 10

    @Test
    void shouldRejectCompletingConfirmedAppointment()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        complete(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // TEST 11

    @Test
    void shouldRejectCompletingPendingAppointment()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.PENDING);

        complete(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // TEST 12

    @Test
    void shouldRejectCompletingAppointmentTwice()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        complete(appointment.getId())
            .andExpect(status().isOk());

        complete(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // ==========================================
    // NO_SHOW TESTS
    // ==========================================

    // TEST 13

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
    }

    // TEST 14

    @Test
    void shouldRejectNoShowBeforeEndTime()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        noShow(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_ENDED"));
    }

    // TEST 15

    @Test
    void shouldRejectNoShowForFutureAppointment()
            throws Exception {

        Appointment appointment =
            createFutureAppointment(
                AppointmentStatus.CONFIRMED);

        noShow(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_ENDED"));
    }

    // TEST 16

    @Test
    void shouldRejectNoShowForInProgressAppointment()
            throws Exception {

        Appointment appointment =
            createExpiredAppointment(
                AppointmentStatus.IN_PROGRESS);

        noShow(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // TEST 17

    @Test
    void shouldRejectMarkingNoShowTwice()
            throws Exception {

        Appointment appointment =
            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        noShow(appointment.getId())
            .andExpect(status().isOk());

        noShow(appointment.getId())

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("INVALID_STATUS_TRANSITION"));
    }

    // ==========================================
    // JWT AND SECURITY TESTS
    // ==========================================

    // TEST 18

    @Test
    void shouldRejectRequestWithoutToken()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        mockMvc.perform(

            patch(
                BASE_PATH + "/"
                + appointment.getId()
                + "/start"))

            .andExpect(status().isUnauthorized())

            .andExpect(jsonPath("$.code")
                .value("UNAUTHORIZED"));
    }

    // TEST 19

    @Test
    void shouldRejectInvalidToken()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        performAction(
            appointment.getId(),
            "start",
            "invalid-jwt-token")

            .andExpect(status().isUnauthorized());
    }

    // TEST 20

    @Test
    void shouldRejectCustomerRole()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        String customerToken =
            jwtService.generateToken(customer);

        performAction(
            appointment.getId(),
            "start",
            customerToken)

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("FORBIDDEN"));
    }

    // TEST 21

    @Test
    void shouldRejectOwnerRoleOnEmployeeEndpoint()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        String ownerToken =
            jwtService.generateToken(owner);

        performAction(
            appointment.getId(),
            "start",
            ownerToken)

            .andExpect(status().isForbidden());
    }

    // TEST 22

    @Test
    void shouldRejectAdminRole()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        User admin = createUser("ADMIN");

        performAction(
            appointment.getId(),
            "start",
            jwtService.generateToken(admin))

            .andExpect(status().isForbidden());
    }

    // TEST 23

    @Test
    void shouldRejectInactiveEmployeeAccount()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        employeeAccount.setActive(false);

        userRepository
            .saveAndFlush(employeeAccount);

        start(appointment.getId())

            .andExpect(status().isUnauthorized());
    }

    // TEST 24

    @Test
    void shouldRejectInactiveEmployeeRecord()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        employee.setActive(false);

        employeeRepository
            .saveAndFlush(employee);

        start(appointment.getId())

            .andExpect(status().isUnauthorized());
    }

    // TEST 25

    @Test
    void shouldRejectRequiredPasswordChange()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        employeeAccount
            .setPasswordChangeRequired(true);

        userRepository
            .saveAndFlush(employeeAccount);

        start(appointment.getId())

            .andExpect(status().isForbidden())

            .andExpect(jsonPath("$.code")
                .value("PASSWORD_CHANGE_REQUIRED"));
    }

    // ==========================================
    // OWNERSHIP TESTS
    // ==========================================

    // TEST 26

    @Test
    void shouldRejectStartingAnotherEmployeeAppointment()
            throws Exception {

        Employee otherEmployee =
            createEmployee(
                shop,
                createUser("EMPLOYEE"));

        Appointment appointment =
            createAppointment(
                otherEmployee,
                barberService,
                AppointmentStatus.CONFIRMED,
                now.minusMinutes(10),
                now.plusMinutes(20));

        start(appointment.getId())

            .andExpect(status().isNotFound())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_FOUND"));
    }

    // TEST 27

    @Test
    void shouldRejectCompletingAnotherEmployeeAppointment()
            throws Exception {

        Employee otherEmployee =
            createEmployee(
                shop,
                createUser("EMPLOYEE"));

        Appointment appointment =
            createAppointment(
                otherEmployee,
                barberService,
                AppointmentStatus.IN_PROGRESS,
                now.minusMinutes(10),
                now.plusMinutes(20));

        complete(appointment.getId())

            .andExpect(status().isNotFound());
    }

    // TEST 28

    @Test
    void shouldRejectNoShowForAnotherEmployeeAppointment()
            throws Exception {

        Employee otherEmployee =
            createEmployee(
                shop,
                createUser("EMPLOYEE"));

        Appointment appointment =
            createAppointment(
                otherEmployee,
                barberService,
                AppointmentStatus.CONFIRMED,
                now.minusHours(2),
                now.minusMinutes(90));

        noShow(appointment.getId())

            .andExpect(status().isNotFound());
    }

    // TEST 29

    @Test
    void shouldRejectAppointmentFromAnotherShop()
            throws Exception {

        BarberShop otherShop =
            createShop(createUser("BARBER_OWNER"));

        Employee otherEmployee =
            createEmployee(
                otherShop,
                createUser("EMPLOYEE"));

        BarberService otherService =
            createService(otherShop);

        Appointment appointment =
            createAppointment(
                otherEmployee,
                otherService,
                AppointmentStatus.CONFIRMED,
                now.minusMinutes(10),
                now.plusMinutes(20));

        start(appointment.getId())

            .andExpect(status().isNotFound())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_FOUND"));
    }

    // TEST 30

    @Test
    void shouldRejectMissingAppointment()
            throws Exception {

        start(Long.MAX_VALUE)

            .andExpect(status().isNotFound())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_FOUND"));
    }

    // TEST 31

    @Test
    void shouldRejectUnlinkedEmployeeAccount()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        User unlinkedAccount =
            createUser("EMPLOYEE");

        performAction(
            appointment.getId(),
            "start",
            jwtService.generateToken(
                unlinkedAccount))

            .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // PARAMETER VALIDATION TESTS
    // ==========================================

    // TEST 32

    @Test
    void shouldRejectZeroAppointmentId()
            throws Exception {

        start(0L)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_APPOINTMENT_ID"));
    }

    // TEST 33

    @Test
    void shouldRejectNegativeAppointmentId()
            throws Exception {

        start(-1L)

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_APPOINTMENT_ID"));
    }

    // TEST 34

    @Test
    void shouldRejectNonNumericAppointmentId()
            throws Exception {

        mockMvc.perform(

            patch(BASE_PATH + "/abc/start")

                .header(
                    "Authorization",
                    "Bearer " + employeeToken))

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_PARAMETER"));
    }

    // TEST 35

    @Test
    void shouldRejectOverflowAppointmentId()
            throws Exception {

        mockMvc.perform(

            patch(
                BASE_PATH
                + "/999999999999999999999999/start")

                .header(
                    "Authorization",
                    "Bearer " + employeeToken))

            .andExpect(status().isBadRequest())

            .andExpect(jsonPath("$.code")
                .value("INVALID_PARAMETER"));
    }

    // ==========================================
    // NOTIFICATION AND DATA INTEGRITY TESTS
    // ==========================================

    // TEST 36

    @Test
    void shouldCreateSingleStartNotification()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        Long id = appointment.getId();

        assertNotificationCount(
            id,
            "APPOINTMENT_STARTED",
            0L);

        start(id)
            .andExpect(status().isOk());

        assertNotificationCount(
            id,
            "APPOINTMENT_STARTED",
            1L);

        start(id)
            .andExpect(status().isConflict());

        assertNotificationCount(
            id,
            "APPOINTMENT_STARTED",
            1L);
    }

    // TEST 37

    @Test
    void shouldCreateSingleCompletionNotification()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        Long id = appointment.getId();

        complete(id)
            .andExpect(status().isOk());

        assertNotificationCount(
            id,
            "APPOINTMENT_COMPLETED",
            1L);

        complete(id)
            .andExpect(status().isConflict());

        assertNotificationCount(
            id,
            "APPOINTMENT_COMPLETED",
            1L);
    }

    // TEST 38

    @Test
    void shouldCreateSingleNoShowNotification()
            throws Exception {

        Appointment appointment =
            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        Long id = appointment.getId();

        noShow(id)
            .andExpect(status().isOk());

        assertNotificationCount(
            id,
            "APPOINTMENT_NO_SHOW",
            1L);

        noShow(id)
            .andExpect(status().isConflict());

        assertNotificationCount(
            id,
            "APPOINTMENT_NO_SHOW",
            1L);
    }

    // TEST 39

    @Test
    void shouldNotCreateNotificationForRejectedAction()
            throws Exception {

        Appointment appointment =
            createFutureAppointment(
                AppointmentStatus.CONFIRMED);

        Long id = appointment.getId();

        start(id)

            .andExpect(status().isConflict())

            .andExpect(jsonPath("$.code")
                .value("APPOINTMENT_NOT_STARTED"));

        assertNotificationCount(
            id,
            "APPOINTMENT_STARTED",
            0L);

        assertAppointmentStatus(
            id,
            AppointmentStatus.CONFIRMED);
    }

    // TEST 40

    @Test
    void shouldPreserveSnapshotAndHideSensitiveData()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        Long id = appointment.getId();

        // Hizmetin guncel fiyatini degistir.
        // Randevu eski fiyat bilgisini korumali.

        barberService.setPrice(
            new BigDecimal("500.00"));

        barberService.setName("Yeni Hizmet Adi");

        barberServiceRepository
            .saveAndFlush(barberService);

        start(id)

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.id")
                .value(id))

            .andExpect(jsonPath("$.status")
                .value("IN_PROGRESS"))

            .andExpect(jsonPath("$.serviceName")
                .value("Sac Kesimi"))

            .andExpect(jsonPath("$.totalPrice")
                .value(300.00))

            .andExpect(jsonPath("$.durationMinutes")
                .value(30))

            .andExpect(jsonPath("$.customerNote")
                .value("Yanlar kisa olsun"))

            .andExpect(jsonPath("$.customerEmail")
                .doesNotExist())

            .andExpect(jsonPath("$.customerPhone")
                .doesNotExist())

            .andExpect(jsonPath("$.password")
                .doesNotExist())

            .andExpect(jsonPath("$.tokenVersion")
                .doesNotExist())

            .andExpect(jsonPath("$.customer")
                .doesNotExist())

            .andExpect(jsonPath("$.user")
                .doesNotExist());

        Appointment savedAppointment =
            reloadAppointment(id);

        assertEquals(
            0,
            new BigDecimal("300.00")
                .compareTo(
                    savedAppointment.getTotalPrice()));

        assertEquals(
            "Sac Kesimi",
            savedAppointment.getServiceName());

        assertEquals(
            AppointmentStatus.IN_PROGRESS,
            savedAppointment.getStatus());
    }
}