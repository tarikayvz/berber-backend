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
import tools.jackson.databind.ObjectMapper;

@AutoConfigureMockMvc
@Transactional
class EmployeeAppointmentJwtSecurityIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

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

    private static final String TEMP_PASSWORD =
        "GeciciSifre123!";

    private static final String NEW_PASSWORD =
        "YeniGucluSifre123!";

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

    private String ownerToken;
    private String oldToken;

    private LocalDateTime now;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() throws Exception {

        now = LocalDateTime.now(ZONE_ID);

        owner = createUser("BARBER_OWNER");

        customer = createUser("CUSTOMER");

        employeeAccount = createUser("EMPLOYEE");

        shop = createShop();

        employee = createEmployee();

        barberService = createService();

        ownerToken = jwtService.generateToken(owner);

        oldToken = loginAndGetToken(PASSWORD);

        assertEquals(
            0L,
            jwtService.extractTokenVersion(oldToken));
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

    private BarberShop createShop() {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("JWT Test Barber");

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress("Test Mahallesi No 10");

        barberShop.setPhone("05551234567");

        barberShop.setDescription("JWT test isletmesi");

        barberShop.setOwner(owner);

        return barberShopRepository
            .saveAndFlush(barberShop);
    }

    // ==========================================
    // CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee() {

        Employee newEmployee = new Employee();

        newEmployee.setName("Test Calisan");

        newEmployee.setPhone("05559876543");

        newEmployee.setSpecialization("Sac Kesimi");

        newEmployee.setDescription("JWT test calisani");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(shop);

        newEmployee.setUser(employeeAccount);

        return employeeRepository
            .saveAndFlush(newEmployee);
    }

    // ==========================================
    // CREATE SERVICE
    // ==========================================

    private BarberService createService() {

        BarberService service = new BarberService();

        service.setName("Sac Kesimi");

        service.setDescription("Test hizmeti");

        service.setPrice(
            new BigDecimal("300.00"));

        service.setDurationMinutes(30);

        service.setActive(true);

        service.setBarberShop(shop);

        return barberServiceRepository
            .saveAndFlush(service);
    }

    // ==========================================
    // CREATE APPOINTMENT
    // ==========================================

    private Appointment createAppointment(
            AppointmentStatus status,
            LocalDateTime start,
            LocalDateTime end) {

        Appointment appointment = new Appointment();

        appointment.setCustomer(
            userRepository.getReferenceById(
                customer.getId()));

        appointment.setEmployee(
            employeeRepository.getReferenceById(
                employee.getId()));

        appointment.setBarberShop(
            barberShopRepository.getReferenceById(
                shop.getId()));

        appointment.setService(
            barberServiceRepository.getReferenceById(
                barberService.getId()));

        appointment.setServiceName("Sac Kesimi");

        appointment.setTotalPrice(
            new BigDecimal("300.00"));

        appointment.setDurationMinutes(30);

        appointment.setStartDateTime(start);

        appointment.setEndDateTime(end);

        appointment.setStatus(status);

        appointment.setCustomerNote("JWT test randevusu");

        return appointmentRepository
            .saveAndFlush(appointment);
    }

    // ==========================================
    // APPOINTMENT FIXTURES
    // ==========================================

    private Appointment createCurrentAppointment(
            AppointmentStatus status) {

        return createAppointment(
            status,
            now.minusMinutes(10),
            now.plusMinutes(20));
    }

    private Appointment createExpiredAppointment(
            AppointmentStatus status) {

        return createAppointment(
            status,
            now.minusHours(2),
            now.minusMinutes(90));
    }

    // ==========================================
    // LOGIN
    // ==========================================

    private String loginAndGetToken(
            String password) throws Exception {

        String requestBody = """
            {
                "email": "%s",
                "password": "%s"
            }
            """.formatted(
                employeeAccount.getEmail(),
                password);

        String response = mockMvc.perform(

            post("/api/auth/login")

                .contentType(MediaType.APPLICATION_JSON)

                .content(requestBody))

            .andExpect(status().isOk())

            .andExpect(jsonPath("$.token").isNotEmpty())

            .andReturn()

            .getResponse()

            .getContentAsString();

        return objectMapper.readTree(response)
            .get("token")
            .asText();
    }

    // ==========================================
    // ACCOUNT PATHS
    // ==========================================

    private String employeePath() {

        return "/api/owner/employees/"
            + employee.getId();
    }

    private String accountPath() {

        return employeePath() + "/account";
    }

    // ==========================================
    // CLEAR PERSISTENCE CONTEXT
    // ==========================================

    private void clearPersistenceContext() {

        entityManager.flush();

        entityManager.clear();
    }

    // ==========================================
    // RELOAD ACCOUNT
    // ==========================================

    private User reloadAccount() {

        clearPersistenceContext();

        return userRepository
            .findById(employeeAccount.getId())
            .orElseThrow();
    }

    // ==========================================
    // RESET PASSWORD
    // ==========================================

    private void resetPassword() throws Exception {

        String requestBody = """
            {
                "temporaryPassword": "%s"
            }
            """.formatted(TEMP_PASSWORD);

        mockMvc.perform(

            patch(accountPath() + "/reset-password")

                .header(
                    "Authorization",
                    "Bearer " + ownerToken)

                .contentType(MediaType.APPLICATION_JSON)

                .content(requestBody))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.passwordChangeRequired")
                    .value(true));

        clearPersistenceContext();
    }

    // ==========================================
    // CHANGE PASSWORD
    // ==========================================

    private void changePassword(
            String token,
            String currentPassword,
            String newPassword) throws Exception {

        String requestBody = """
            {
                "currentPassword": "%s",
                "newPassword": "%s",
                "confirmPassword": "%s"
            }
            """.formatted(
                currentPassword,
                newPassword,
                newPassword);

        mockMvc.perform(

            patch("/api/employee/change-password")

                .header(
                    "Authorization",
                    "Bearer " + token)

                .contentType(MediaType.APPLICATION_JSON)

                .content(requestBody))

            .andExpect(status().isNoContent());

        clearPersistenceContext();
    }

    // ==========================================
    // RESET AND COMPLETE PASSWORD CHANGE
    // ==========================================

    private String resetAndChangePassword()
            throws Exception {

        resetPassword();

        String temporaryToken =
            loginAndGetToken(TEMP_PASSWORD);

        assertEquals(
            1L,
            jwtService.extractTokenVersion(
                temporaryToken));

        changePassword(
            temporaryToken,
            TEMP_PASSWORD,
            NEW_PASSWORD);

        User updatedAccount = reloadAccount();

        assertEquals(
            2L,
            updatedAccount.getTokenVersion());

        assertFalse(
            updatedAccount.isPasswordChangeRequired());

        String newToken =
            loginAndGetToken(NEW_PASSWORD);

        assertEquals(
            2L,
            jwtService.extractTokenVersion(newToken));

        return newToken;
    }

    // ==========================================
    // ACCOUNT ACTIVATION
    // ==========================================

    private void changeAccountActivation(
            boolean active) throws Exception {

        String action =
            active ? "/activate" : "/deactivate";

        mockMvc.perform(

            patch(accountPath() + action)

                .header(
                    "Authorization",
                    "Bearer " + ownerToken))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.accountActive")
                    .value(active));

        clearPersistenceContext();
    }

    // ==========================================
    // EMPLOYEE ACTIVATION
    // ==========================================

    private void changeEmployeeActivation(
            boolean active) throws Exception {

        String action =
            active ? "/activate" : "/deactivate";

        mockMvc.perform(

            patch(employeePath() + action)

                .header(
                    "Authorization",
                    "Bearer " + ownerToken))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.active")
                    .value(active));

        clearPersistenceContext();
    }

    // ==========================================
    // APPOINTMENT ACTION
    // ==========================================

    private ResultActions performAction(
            Long appointmentId,
            String action,
            String token) throws Exception {

        return mockMvc.perform(

            patch(
                BASE_PATH
                + "/"
                + appointmentId
                + "/"
                + action)

                .header(
                    "Authorization",
                    "Bearer " + token));
    }

    // ==========================================
    // ASSERT UNAUTHORIZED
    // ==========================================

    private void assertUnauthorized(
            Long appointmentId,
            String action,
            String token) throws Exception {

        performAction(
            appointmentId,
            action,
            token)

            .andExpect(status().isUnauthorized())

            .andExpect(
                jsonPath("$.code")
                    .value("UNAUTHORIZED"));
    }

    // ==========================================
    // ASSERT APPOINTMENT STATUS
    // ==========================================

    private void assertAppointmentStatus(
            Long appointmentId,
            AppointmentStatus expectedStatus) {

        clearPersistenceContext();

        Appointment savedAppointment =
            appointmentRepository
                .findById(appointmentId)
                .orElseThrow();

        assertEquals(
            expectedStatus,
            savedAppointment.getStatus());
    }

    // ==========================================
    // NOTIFICATION COUNT
    // ==========================================

    private long countNotifications(
            Long appointmentId,
            String notificationType) {

        entityManager.flush();

        String deduplicationKey =
            "APPOINTMENT:"
            + appointmentId
            + ":"
            + notificationType
            + ":USER:"
            + customer.getId();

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
            String notificationType,
            long expectedCount) {

        assertEquals(
            expectedCount,
            countNotifications(
                appointmentId,
                notificationType));
    }

    // ==========================================
    // TEST 1
    // CURRENT TOKEN
    // ==========================================

    @Test
    void shouldStartAppointmentWithCurrentToken()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        performAction(
            appointment.getId(),
            "start",
            oldToken)

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.status")
                    .value("IN_PROGRESS"));

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.IN_PROGRESS);

        assertNotificationCount(
            appointment.getId(),
            "APPOINTMENT_STARTED",
            1L);
    }

    // ==========================================
    // TEST 2
    // PASSWORD RESET
    // ==========================================

    @Test
    void shouldRejectOldTokenAfterPasswordReset()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        resetPassword();

        User account = reloadAccount();

        assertEquals(
            1L,
            account.getTokenVersion());

        assertTrue(
            account.isPasswordChangeRequired());

        assertUnauthorized(
            appointment.getId(),
            "start",
            oldToken);

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.CONFIRMED);

        assertNotificationCount(
            appointment.getId(),
            "APPOINTMENT_STARTED",
            0L);
    }

    // ==========================================
    // TEST 3
    // PASSWORD CHANGE
    // ==========================================

    @Test
    void shouldRejectOldTokenAfterPasswordChange()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        changePassword(
            oldToken,
            PASSWORD,
            NEW_PASSWORD);

        User account = reloadAccount();

        assertEquals(
            1L,
            account.getTokenVersion());

        assertFalse(
            account.isPasswordChangeRequired());

        assertUnauthorized(
            appointment.getId(),
            "start",
            oldToken);

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // TEST 4
    // ACCOUNT DEACTIVATION
    // ==========================================

    @Test
    void shouldRejectTokenAfterAccountDeactivation()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        changeAccountActivation(false);

        User account = reloadAccount();

        assertFalse(account.isActive());

        assertEquals(
            1L,
            account.getTokenVersion());

        assertUnauthorized(
            appointment.getId(),
            "start",
            oldToken);
    }

    // ==========================================
    // TEST 5
    // ACCOUNT REACTIVATION
    // ==========================================

    @Test
    void shouldNotRestoreOldTokenAfterAccountReactivation()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        changeAccountActivation(false);

        changeAccountActivation(true);

        User account = reloadAccount();

        assertTrue(account.isActive());

        assertEquals(
            2L,
            account.getTokenVersion());

        assertUnauthorized(
            appointment.getId(),
            "start",
            oldToken);

        String newToken =
            loginAndGetToken(PASSWORD);

        performAction(
            appointment.getId(),
            "start",
            newToken)

            .andExpect(status().isOk());
    }

    // ==========================================
    // TEST 6
    // EMPLOYEE DEACTIVATION
    // ==========================================

    @Test
    void shouldRejectTokenAfterEmployeeDeactivation()
            throws Exception {

        changeEmployeeActivation(false);

        User account = reloadAccount();

        assertTrue(account.isActive());

        assertEquals(
            1L,
            account.getTokenVersion());

        Employee savedEmployee =
            employeeRepository
                .findById(employee.getId())
                .orElseThrow();

        assertFalse(savedEmployee.isActive());

        // Direct repository fixture.
        // Normal appointment creation is not used.

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        assertUnauthorized(
            appointment.getId(),
            "start",
            oldToken);

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.CONFIRMED);
    }

    // ==========================================
    // TEST 7
    // EMPLOYEE REACTIVATION
    // ==========================================

    @Test
    void shouldNotRestoreOldTokenAfterEmployeeReactivation()
            throws Exception {

        changeEmployeeActivation(false);

        changeEmployeeActivation(true);

        User account = reloadAccount();

        assertEquals(
            2L,
            account.getTokenVersion());

        Employee savedEmployee =
            employeeRepository
                .findById(employee.getId())
                .orElseThrow();

        assertTrue(savedEmployee.isActive());

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        assertUnauthorized(
            appointment.getId(),
            "start",
            oldToken);

        String newToken =
            loginAndGetToken(PASSWORD);

        performAction(
            appointment.getId(),
            "start",
            newToken)

            .andExpect(status().isOk());
    }

    // ==========================================
    // TEST 8
    // NEW TOKEN AFTER RESET AND CHANGE
    // ==========================================

    @Test
    void shouldAcceptNewTokenAfterResetAndPasswordChange()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        String newToken =
            resetAndChangePassword();

        assertNotEquals(oldToken, newToken);

        assertUnauthorized(
            appointment.getId(),
            "start",
            oldToken);

        performAction(
            appointment.getId(),
            "start",
            newToken)

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.status")
                    .value("IN_PROGRESS"));

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.IN_PROGRESS);

        assertNotificationCount(
            appointment.getId(),
            "APPOINTMENT_STARTED",
            1L);
    }

    // ==========================================
    // TEST 9
    // COMPLETE WITH OLD TOKEN
    // ==========================================

    @Test
    void shouldRejectCompletingAppointmentWithOldToken()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        resetAndChangePassword();

        assertUnauthorized(
            appointment.getId(),
            "complete",
            oldToken);

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.IN_PROGRESS);

        assertNotificationCount(
            appointment.getId(),
            "APPOINTMENT_COMPLETED",
            0L);
    }

    // ==========================================
    // TEST 10
    // NO_SHOW WITH OLD TOKEN
    // ==========================================

    @Test
    void shouldRejectNoShowWithOldToken()
            throws Exception {

        Appointment appointment =
            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        resetAndChangePassword();

        assertUnauthorized(
            appointment.getId(),
            "no-show",
            oldToken);

        assertAppointmentStatus(
            appointment.getId(),
            AppointmentStatus.CONFIRMED);

        assertNotificationCount(
            appointment.getId(),
            "APPOINTMENT_NO_SHOW",
            0L);
    }

    // ==========================================
    // TEST 11
    // APPOINTMENT MUST NOT CHANGE
    // ==========================================

    @Test
    void shouldPreserveAppointmentAfterRejectedRequest()
            throws Exception {

        Appointment appointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        Long appointmentId =
            appointment.getId();

        clearPersistenceContext();

        Appointment before =
            appointmentRepository
                .findById(appointmentId)
                .orElseThrow();

        LocalDateTime originalUpdatedAt =
            before.getUpdatedAt();

        resetAndChangePassword();

        assertUnauthorized(
            appointmentId,
            "start",
            oldToken);

        clearPersistenceContext();

        Appointment after =
            appointmentRepository
                .findById(appointmentId)
                .orElseThrow();

        assertEquals(
            AppointmentStatus.CONFIRMED,
            after.getStatus());

        assertEquals(
            originalUpdatedAt,
            after.getUpdatedAt());

        assertNull(
            after.getCancellationReason());
    }

    // ==========================================
    // TEST 12
    // NO NOTIFICATIONS FOR REJECTED REQUESTS
    // ==========================================

    @Test
    void shouldNotCreateNotificationsForRejectedRequests()
            throws Exception {

        Appointment startAppointment =
            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        Appointment completeAppointment =
            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        Appointment noShowAppointment =
            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        resetAndChangePassword();

        assertUnauthorized(
            startAppointment.getId(),
            "start",
            oldToken);

        assertUnauthorized(
            completeAppointment.getId(),
            "complete",
            oldToken);

        assertUnauthorized(
            noShowAppointment.getId(),
            "no-show",
            oldToken);

        assertNotificationCount(
            startAppointment.getId(),
            "APPOINTMENT_STARTED",
            0L);

        assertNotificationCount(
            completeAppointment.getId(),
            "APPOINTMENT_COMPLETED",
            0L);

        assertNotificationCount(
            noShowAppointment.getId(),
            "APPOINTMENT_NO_SHOW",
            0L);

        assertAppointmentStatus(
            startAppointment.getId(),
            AppointmentStatus.CONFIRMED);

        assertAppointmentStatus(
            completeAppointment.getId(),
            AppointmentStatus.IN_PROGRESS);

        assertAppointmentStatus(
            noShowAppointment.getId(),
            AppointmentStatus.CONFIRMED);
    }
}