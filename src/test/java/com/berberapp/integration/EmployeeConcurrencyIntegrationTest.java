package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.entity.*;
import com.berberapp.enums.AppointmentStatus;
import com.berberapp.repository.*;
import com.berberapp.security.JwtService;

@AutoConfigureMockMvc
@Timeout(90)
class EmployeeConcurrencyIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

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
    private EmployeeWorkingHoursRepository
            workingHoursRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PlatformTransactionManager transactionManager;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final String PASSWORD =
            "TestPassword123!";

    private static final String RESET_PASSWORD_A =
            "ResetPasswordA123!";

    private static final String RESET_PASSWORD_B =
            "ResetPasswordB123!";

    private static final String OWNER_URL =
            "/api/owner/employees/";

    private static final String CUSTOMER_URL =
            "/api/customer/appointments";

    private static final String EMPLOYEE_URL =
            "/api/employee/appointments/";

    // ==========================================
    // FIXTURE
    // ==========================================

    private ExecutorService executor;

    private TransactionTemplate transactionTemplate;

    private String prefix;

    private User owner;

    private User customerA;

    private User customerB;

    private User employeeAccount;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private String ownerToken;

    private String customerTokenA;

    private String customerTokenB;

    private String employeeToken;

    private LocalDateTime appointmentStart;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        executor = Executors.newFixedThreadPool(2);

        transactionTemplate =
                new TransactionTemplate(transactionManager);

        prefix = "concurrency-" + UUID.randomUUID();

        appointmentStart = LocalDate.now(ZONE_ID)
                .plusDays(3)
                .atTime(10, 0);

        transactionTemplate.executeWithoutResult(status -> {

            owner = createUser(
                    "owner",
                    "BARBER_OWNER");

            customerA = createUser(
                    "customer-a",
                    "CUSTOMER");

            customerB = createUser(
                    "customer-b",
                    "CUSTOMER");

            employeeAccount = createUser(
                    "employee",
                    "EMPLOYEE");

            shop = createShop();

            employee = createEmployee(employeeAccount);

            service = createService();

            createAssignment(employee, service);

            createWorkingHours();

            ownerToken = token(owner);

            customerTokenA = token(customerA);

            customerTokenB = token(customerB);

            employeeToken = token(employeeAccount);
        });
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @AfterEach
    void tearDown() throws Exception {

        if (executor != null) {

            executor.shutdownNow();

            assertTrue(
                    executor.awaitTermination(
                            30,
                            TimeUnit.SECONDS),
                    "Concurrency threads did not terminate");
        }

        if (prefix == null) {
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {

            // Yalnizca bu teste ait bildirimler.

            jdbcTemplate.update("""
                    DELETE FROM notifications
                    WHERE recipient_id IN (
                        SELECT id FROM users
                        WHERE email LIKE ?
                    )
                    """, prefix + "%");

            if (shop != null && shop.getId() != null) {

                Long shopId = shop.getId();

                jdbcTemplate.update("""
                        DELETE FROM appointments
                        WHERE barber_shop_id = ?
                        """, shopId);

                jdbcTemplate.update("""
                        DELETE FROM employee_leaves
                        WHERE employee_id IN (
                            SELECT id FROM employees
                            WHERE barber_shop_id = ?
                        )
                        """, shopId);

                jdbcTemplate.update("""
                        DELETE FROM employee_working_hours
                        WHERE employee_id IN (
                            SELECT id FROM employees
                            WHERE barber_shop_id = ?
                        )
                        """, shopId);

                jdbcTemplate.update("""
                        DELETE FROM employee_service_assignments
                        WHERE employee_id IN (
                            SELECT id FROM employees
                            WHERE barber_shop_id = ?
                        )
                        """, shopId);

                jdbcTemplate.update("""
                        DELETE FROM employees
                        WHERE barber_shop_id = ?
                        """, shopId);

                jdbcTemplate.update("""
                        DELETE FROM barber_services
                        WHERE barber_shop_id = ?
                        """, shopId);

                jdbcTemplate.update("""
                        DELETE FROM barber_shops
                        WHERE id = ?
                        """, shopId);
            }

            jdbcTemplate.update("""
                    DELETE FROM users
                    WHERE email LIKE ?
                    """, prefix + "%");
        });
    }

    // ==========================================
    // CREATE USER
    // ==========================================

    private User createUser(
            String suffix,
            String role) {

        User user = new User();

        user.setName("Test " + suffix);

        user.setEmail(email(suffix));

        user.setPhone("05551234567");

        user.setPassword(
                passwordEncoder.encode(PASSWORD));

        user.setRole(role);

        user.setActive(true);

        user.setPasswordChangeRequired(false);

        return userRepository.saveAndFlush(user);
    }

    private String email(String suffix) {

        return prefix + "-" + suffix + "@example.com";
    }

    private String token(User user) {

        return "Bearer "
                + jwtService.generateToken(user);
    }

    // ==========================================
    // CREATE SHOP
    // ==========================================

    private BarberShop createShop() {

        BarberShop barberShop = new BarberShop();

        barberShop.setName(prefix);

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress("Concurrency test address");

        barberShop.setPhone("05550001122");

        barberShop.setOwner(owner);

        return barberShopRepository
                .saveAndFlush(barberShop);
    }

    // ==========================================
    // CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee(User account) {

        Employee result = new Employee();

        result.setName("Concurrency Employee");

        result.setPhone("05551234567");

        result.setSpecialization("Haircut");

        result.setActive(true);

        result.setBarberShop(shop);

        result.setUser(account);

        return employeeRepository.saveAndFlush(result);
    }

    // ==========================================
    // CREATE SERVICE
    // ==========================================

    private BarberService createService() {

        BarberService result = new BarberService();

        result.setName("Haircut");

        result.setPrice(new BigDecimal("350.00"));

        result.setDurationMinutes(30);

        result.setActive(true);

        result.setBarberShop(shop);

        return barberServiceRepository
                .saveAndFlush(result);
    }

    // ==========================================
    // CREATE ASSIGNMENT
    // ==========================================

    private void createAssignment(
            Employee targetEmployee,
            BarberService targetService) {

        EmployeeServiceAssignment assignment =
                new EmployeeServiceAssignment();

        assignment.setEmployee(targetEmployee);

        assignment.setService(targetService);

        assignmentRepository.saveAndFlush(assignment);
    }

    // ==========================================
    // CREATE WORKING HOURS
    // ==========================================

    private void createWorkingHours() {

        EmployeeWorkingHours hours =
                new EmployeeWorkingHours();

        hours.setEmployee(employee);

        hours.setDayOfWeek(
                appointmentStart.getDayOfWeek());

        hours.setStartTime(LocalTime.of(9, 0));

        hours.setEndTime(LocalTime.of(18, 0));

        hours.setWorkingDay(true);

        workingHoursRepository.saveAndFlush(hours);
    }

    // ==========================================
    // CREATE APPOINTMENT FIXTURE
    // ==========================================

    private Long createAppointment(
            AppointmentStatus appointmentStatus,
            LocalDateTime start) {

        return transactionTemplate.execute(status -> {

            Appointment appointment =
                    new Appointment();

            appointment.setCustomer(customerA);

            appointment.setEmployee(employee);

            appointment.setBarberShop(shop);

            appointment.setService(service);

            appointment.setServiceName(
                    service.getName());

            appointment.setTotalPrice(
                    service.getPrice());

            appointment.setDurationMinutes(30);

            appointment.setStartDateTime(start);

            appointment.setEndDateTime(
                    start.plusMinutes(30));

            appointment.setStatus(appointmentStatus);

            return appointmentRepository
                    .saveAndFlush(appointment)
                    .getId();
        });
    }

    // ==========================================
    // CONCURRENCY RESULT
    // ==========================================

    private record ApiResult(
            int status,
            String body) {

        boolean successful() {

            return status >= 200 && status < 300;
        }
    }

    // ==========================================
    // EXECUTE API REQUEST
    // ==========================================

    private ApiResult executeRequest(
            MockHttpServletRequestBuilder request)
            throws Exception {

        var response = mockMvc.perform(request)
                .andReturn()
                .getResponse();

        return new ApiResult(
                response.getStatus(),
                response.getContentAsString());
    }

    // ==========================================
    // RUN TWO CONCURRENT REQUESTS
    // ==========================================

    private List<ApiResult> runConcurrently(
            Callable<ApiResult> first,
            Callable<ApiResult> second)
            throws Exception {

        CountDownLatch ready =
                new CountDownLatch(2);

        CountDownLatch start =
                new CountDownLatch(1);

        Future<ApiResult> firstFuture =
                executor.submit(() -> {

                    ready.countDown();

                    if (!start.await(
                            10,
                            TimeUnit.SECONDS)) {

                        throw new TimeoutException(
                                "First thread start timeout");
                    }

                    return first.call();
                });

        Future<ApiResult> secondFuture =
                executor.submit(() -> {

                    ready.countDown();

                    if (!start.await(
                            10,
                            TimeUnit.SECONDS)) {

                        throw new TimeoutException(
                                "Second thread start timeout");
                    }

                    return second.call();
                });

        try {

            assertTrue(
                    ready.await(
                            10,
                            TimeUnit.SECONDS));

            start.countDown();

            return List.of(
                    firstFuture.get(
                            25,
                            TimeUnit.SECONDS),

                    secondFuture.get(
                            25,
                            TimeUnit.SECONDS));

        } finally {

            start.countDown();

            if (!firstFuture.isDone()) {
                firstFuture.cancel(true);
            }

            if (!secondFuture.isDone()) {
                secondFuture.cancel(true);
            }
        }
    }

    // ==========================================
    // ASSERT ONE SUCCESS AND ONE FAILURE
    // ==========================================

    private void assertOneSuccess(
            List<ApiResult> results,
            int expectedSuccess,
            int... allowedFailures) {

        assertEquals(
                1L,
                results.stream()
                        .filter(ApiResult::successful)
                        .count(),
                results.toString());

        for (ApiResult result : results) {

            if (result.successful()) {

                assertEquals(
                        expectedSuccess,
                        result.status(),
                        result.body());

            } else {

                boolean allowed = false;

                for (int failure : allowedFailures) {

                    if (result.status() == failure) {
                        allowed = true;
                        break;
                    }
                }

                assertTrue(
                        allowed,
                        result.toString());
            }
        }
    }

    private void assertFailureCode(
            List<ApiResult> results,
            String code) {

        ApiResult failure = results.stream()
                .filter(result -> !result.successful())
                .findFirst()
                .orElseThrow();

        assertTrue(
                failure.body().contains(
                        "\"" + code + "\""),
                failure.body());
    }

    // ==========================================
    // REQUEST HELPERS
    // ==========================================

    private ApiResult createAppointmentRequest(
            String customerToken)
            throws Exception {

        String json = """
                {
                    "employeeId": %d,
                    "serviceId": %d,
                    "startDateTime": "%s",
                    "customerNote": "Concurrency test"
                }
                """.formatted(
                        employee.getId(),
                        service.getId(),
                        appointmentStart);

        return executeRequest(
                post(CUSTOMER_URL)
                    .header(
                            "Authorization",
                            customerToken)
                    .contentType(
                            MediaType.APPLICATION_JSON)
                    .content(json));
    }

    private ApiResult createLeaveRequest(
            LocalDateTime start,
            LocalDateTime end)
            throws Exception {

        String json = """
                {
                    "leaveType": "HOURLY_LEAVE",
                    "startDateTime": "%s",
                    "endDateTime": "%s",
                    "reason": "Concurrency leave"
                }
                """.formatted(start, end);

        return executeRequest(
                post(OWNER_URL
                        + employee.getId()
                        + "/leaves")
                    .header(
                            "Authorization",
                            ownerToken)
                    .contentType(
                            MediaType.APPLICATION_JSON)
                    .content(json));
    }

    private ApiResult createAccountRequest(
            Long employeeId,
            String accountEmail)
            throws Exception {

        String json = """
                {
                    "email": "%s",
                    "temporaryPassword": "%s"
                }
                """.formatted(
                        accountEmail,
                        PASSWORD);

        return executeRequest(
                post(OWNER_URL
                        + employeeId
                        + "/account")
                    .header(
                            "Authorization",
                            ownerToken)
                    .contentType(
                            MediaType.APPLICATION_JSON)
                    .content(json));
    }

    private ApiResult resetPasswordRequest(
            String newPassword)
            throws Exception {

        String json = """
                {
                    "temporaryPassword": "%s"
                }
                """.formatted(newPassword);

        return executeRequest(
                patch(OWNER_URL
                        + employee.getId()
                        + "/account/reset-password")
                    .header(
                            "Authorization",
                            ownerToken)
                    .contentType(
                            MediaType.APPLICATION_JSON)
                    .content(json));
    }

    private ApiResult assignServiceRequest(
            Long employeeId)
            throws Exception {

        String json = """
                {
                    "serviceId": %d
                }
                """.formatted(service.getId());

        return executeRequest(
                post(OWNER_URL
                        + employeeId
                        + "/services")
                    .header(
                            "Authorization",
                            ownerToken)
                    .contentType(
                            MediaType.APPLICATION_JSON)
                    .content(json));
    }

    private ApiResult employeeAppointmentAction(
            Long appointmentId,
            String action)
            throws Exception {

        return executeRequest(
                patch(EMPLOYEE_URL
                        + appointmentId
                        + "/"
                        + action)
                    .header(
                            "Authorization",
                            employeeToken));
    }

    // ==========================================
    // DATABASE HELPERS
    // ==========================================

    private long appointmentCount() {

        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM appointments
                WHERE employee_id = ?
                """,
                Long.class,
                employee.getId());
    }

    private long leaveCount() {

        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM employee_leaves
                WHERE employee_id = ?
                """,
                Long.class,
                employee.getId());
    }

    private long notificationCount(
            Long recipientId,
            String type,
            Long referenceId) {

        return jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM notifications
                WHERE recipient_id = ?
                  AND type = ?
                  AND reference_id = ?
                """,
                Long.class,
                recipientId,
                type,
                referenceId);
    }

    private AppointmentStatus appointmentStatus(
            Long appointmentId) {

        return appointmentRepository
                .findById(appointmentId)
                .orElseThrow()
                .getStatus();
    }

    private User reloadAccount() {

        return userRepository
                .findById(employeeAccount.getId())
                .orElseThrow();
    }

    // ==========================================
    // TEST 01
    // CONCURRENT APPOINTMENT CREATION
    // ==========================================

    @Test
    void shouldPreventConcurrentDoubleBooking()
            throws Exception {

        List<ApiResult> results = runConcurrently(

                () -> createAppointmentRequest(
                        customerTokenA),

                () -> createAppointmentRequest(
                        customerTokenB));

        assertOneSuccess(results, 201, 409);

        assertFailureCode(
                results,
                "SLOT_NOT_AVAILABLE");

        assertEquals(1L, appointmentCount());

        Long appointmentId =
                jdbcTemplate.queryForObject("""
                        SELECT id FROM appointments
                        WHERE employee_id = ?
                        """,
                        Long.class,
                        employee.getId());

        assertEquals(
                AppointmentStatus.PENDING,
                appointmentStatus(appointmentId));

        assertEquals(
                1L,
                notificationCount(
                        owner.getId(),
                        "APPOINTMENT_CREATED",
                        appointmentId));

        assertEquals(
                1L,
                notificationCount(
                        employeeAccount.getId(),
                        "APPOINTMENT_CREATED",
                        appointmentId));
    }

    // ==========================================
    // TEST 02
    // APPOINTMENT VS LEAVE CREATION
    // ==========================================

    @Test
    void shouldPreventAppointmentAndLeaveConflict()
            throws Exception {

        List<ApiResult> results = runConcurrently(

                () -> createAppointmentRequest(
                        customerTokenA),

                () -> createLeaveRequest(
                        appointmentStart,
                        appointmentStart.plusHours(1)));

        assertOneSuccess(results, 201, 409);

        assertEquals(
                1L,
                appointmentCount() + leaveCount());

        if (results.get(0).successful()) {

            assertFailureCode(
                    results,
                    "LEAVE_APPOINTMENT_CONFLICT");

            assertEquals(1L, appointmentCount());

            assertEquals(0L, leaveCount());

        } else {

            assertFailureCode(
                    results,
                    "SLOT_NOT_AVAILABLE");

            assertEquals(0L, appointmentCount());

            assertEquals(1L, leaveCount());
        }
    }

    // ==========================================
    // TEST 03
    // APPOINTMENT VS EMPLOYEE DEACTIVATION
    // ==========================================

    @Test
    void shouldPreventBookingForDeactivatedEmployee()
            throws Exception {

        List<ApiResult> results = runConcurrently(

                () -> createAppointmentRequest(
                        customerTokenA),

                () -> executeRequest(
                        patch(OWNER_URL
                                + employee.getId()
                                + "/deactivate")
                            .header(
                                    "Authorization",
                                    ownerToken)));

        assertEquals(
                1L,
                results.stream()
                        .filter(ApiResult::successful)
                        .count(),
                results.toString());

        boolean active = employeeRepository
                .findById(employee.getId())
                .orElseThrow()
                .isActive();

        if (results.get(0).successful()) {

            assertEquals(
                    201,
                    results.get(0).status());

            assertEquals(
                    409,
                    results.get(1).status());

            assertFailureCode(
                    results,
                    "ACTIVE_APPOINTMENTS_EXIST");

            assertTrue(active);

            assertEquals(1L, appointmentCount());

            assertEquals(
                    0L,
                    reloadAccount().getTokenVersion());

        } else {

            assertEquals(
                    400,
                    results.get(0).status());

            assertEquals(
                    200,
                    results.get(1).status());

            assertFailureCode(
                    results,
                    "EMPLOYEE_INACTIVE");

            assertFalse(active);

            assertEquals(0L, appointmentCount());

            assertEquals(
                    1L,
                    reloadAccount().getTokenVersion());
        }
    }

    // ==========================================
    // TEST 04
    // CONCURRENT ACCOUNT CREATION
    // ==========================================

    @Test
    void shouldCreateOnlyOneEmployeeAccount()
            throws Exception {

        Long employeeId =
                transactionTemplate.execute(status ->
                        createEmployee(null).getId());

        String emailA = email("new-account-a");

        String emailB = email("new-account-b");

        List<ApiResult> results = runConcurrently(

                () -> createAccountRequest(
                        employeeId,
                        emailA),

                () -> createAccountRequest(
                        employeeId,
                        emailB));

        assertOneSuccess(results, 201, 409);

        assertFailureCode(
                results,
                "EMPLOYEE_ACCOUNT_ALREADY_EXISTS");

        long createdAccounts =
                jdbcTemplate.queryForObject("""
                        SELECT COUNT(*)
                        FROM users
                        WHERE email IN (?, ?)
                        """,
                        Long.class,
                        emailA,
                        emailB);

        assertEquals(1L, createdAccounts);

        Long linkedUserId =
                jdbcTemplate.queryForObject("""
                        SELECT user_id
                        FROM employees
                        WHERE id = ?
                        """,
                        Long.class,
                        employeeId);

        assertNotNull(linkedUserId);

        User linkedAccount = userRepository
                .findById(linkedUserId)
                .orElseThrow();

        assertEquals(
                "EMPLOYEE",
                linkedAccount.getRole());

        assertTrue(linkedAccount.isActive());

        assertTrue(
                linkedAccount.isPasswordChangeRequired());

        assertEquals(
                results.get(0).successful()
                        ? emailA
                        : emailB,
                linkedAccount.getEmail());
    }

    // ==========================================
    // TEST 05
    // CONCURRENT SERVICE ASSIGNMENT
    // ==========================================

    @Test
    void shouldPreventDuplicateServiceAssignment()
            throws Exception {

        Long employeeId =
                transactionTemplate.execute(status ->
                        createEmployee(null).getId());

        List<ApiResult> results = runConcurrently(

                () -> assignServiceRequest(employeeId),

                () -> assignServiceRequest(employeeId));

        assertOneSuccess(results, 201, 409);

        assertFailureCode(
                results,
                "ASSIGNMENT_ALREADY_EXISTS");

        long assignmentCount =
                jdbcTemplate.queryForObject("""
                        SELECT COUNT(*)
                        FROM employee_service_assignments
                        WHERE employee_id = ?
                          AND service_id = ?
                        """,
                        Long.class,
                        employeeId,
                        service.getId());

        assertEquals(1L, assignmentCount);
    }

    // ==========================================
    // TEST 06
    // CONCURRENT OVERLAPPING LEAVES
    // ==========================================

    @Test
    void shouldPreventOverlappingConcurrentLeaves()
            throws Exception {

        List<ApiResult> results = runConcurrently(

                () -> createLeaveRequest(
                        appointmentStart,
                        appointmentStart.plusHours(2)),

                () -> createLeaveRequest(
                        appointmentStart.plusHours(1),
                        appointmentStart.plusHours(3)));

        assertOneSuccess(results, 201, 409);

        assertFailureCode(
                results,
                "OVERLAPPING_LEAVE");

        assertEquals(1L, leaveCount());

        Long leaveId =
                jdbcTemplate.queryForObject("""
                        SELECT id
                        FROM employee_leaves
                        WHERE employee_id = ?
                        """,
                        Long.class,
                        employee.getId());

        assertEquals(
                1L,
                notificationCount(
                        employeeAccount.getId(),
                        "EMPLOYEE_LEAVE_CREATED",
                        leaveId));
    }

    // ==========================================
    // TEST 07
    // CONCURRENT APPOINTMENT START
    // ==========================================

    @Test
    void shouldStartAppointmentOnlyOnce()
            throws Exception {

        Long appointmentId = createAppointment(
                AppointmentStatus.CONFIRMED,
                LocalDateTime.now(ZONE_ID)
                        .minusMinutes(5));

        List<ApiResult> results = runConcurrently(

                () -> employeeAppointmentAction(
                        appointmentId,
                        "start"),

                () -> employeeAppointmentAction(
                        appointmentId,
                        "start"));

        assertOneSuccess(results, 200, 409);

        assertEquals(
                AppointmentStatus.IN_PROGRESS,
                appointmentStatus(appointmentId));

        assertEquals(
                1L,
                notificationCount(
                        customerA.getId(),
                        "APPOINTMENT_STARTED",
                        appointmentId));
    }

    // ==========================================
    // TEST 08
    // CONCURRENT APPOINTMENT COMPLETION
    // ==========================================

    @Test
    void shouldCompleteAppointmentOnlyOnce()
            throws Exception {

        Long appointmentId = createAppointment(
                AppointmentStatus.IN_PROGRESS,
                LocalDateTime.now(ZONE_ID)
                        .minusMinutes(20));

        List<ApiResult> results = runConcurrently(

                () -> employeeAppointmentAction(
                        appointmentId,
                        "complete"),

                () -> employeeAppointmentAction(
                        appointmentId,
                        "complete"));

        assertOneSuccess(results, 200, 409);

        assertEquals(
                AppointmentStatus.COMPLETED,
                appointmentStatus(appointmentId));

        assertEquals(
                1L,
                notificationCount(
                        customerA.getId(),
                        "APPOINTMENT_COMPLETED",
                        appointmentId));

        BigDecimal totalPrice =
                jdbcTemplate.queryForObject("""
                        SELECT total_price
                        FROM appointments
                        WHERE id = ?
                        """,
                        BigDecimal.class,
                        appointmentId);

        assertEquals(
                0,
                new BigDecimal("350.00")
                        .compareTo(totalPrice));
    }

    // ==========================================
    // TEST 09
    // CONCURRENT PASSWORD RESET
    // ==========================================

    @Test
    void shouldPreserveTokenVersionDuringConcurrentResets()
            throws Exception {

        long initialVersion =
                reloadAccount().getTokenVersion();

        List<ApiResult> results = runConcurrently(

                () -> resetPasswordRequest(
                        RESET_PASSWORD_A),

                () -> resetPasswordRequest(
                        RESET_PASSWORD_B));

        for (ApiResult result : results) {

            assertEquals(
                    200,
                    result.status(),
                    result.body());
        }

        User account = reloadAccount();

        assertEquals(
                initialVersion + 2,
                account.getTokenVersion());

        assertTrue(
                account.isPasswordChangeRequired());

        assertTrue(account.isActive());

        boolean matchesA = passwordEncoder.matches(
                RESET_PASSWORD_A,
                account.getPassword());

        boolean matchesB = passwordEncoder.matches(
                RESET_PASSWORD_B,
                account.getPassword());

        assertTrue(matchesA ^ matchesB);

        assertFalse(
                passwordEncoder.matches(
                        PASSWORD,
                        account.getPassword()));

        // Eski JWT artik kullanilamamali.

        ApiResult oldTokenResult = executeRequest(
                get("/api/employee/profile")
                    .header(
                            "Authorization",
                            employeeToken));

        assertEquals(
                401,
                oldTokenResult.status(),
                oldTokenResult.body());
    }

    // ==========================================
    // TEST 10
    // ACCOUNT DEACTIVATION VS APPOINTMENT START
    // ==========================================

    @Test
    void shouldSerializeAccountDeactivationAndAppointmentStart()
            throws Exception {

        Long appointmentId = createAppointment(
                AppointmentStatus.CONFIRMED,
                LocalDateTime.now(ZONE_ID)
                        .minusMinutes(5));

        long initialVersion =
                reloadAccount().getTokenVersion();

        List<ApiResult> results = runConcurrently(

                () -> executeRequest(
                        patch(OWNER_URL
                                + employee.getId()
                                + "/account/deactivate")
                            .header(
                                    "Authorization",
                                    ownerToken)),

                () -> employeeAppointmentAction(
                        appointmentId,
                        "start"));

        ApiResult deactivation = results.get(0);

        ApiResult appointmentStartResult =
                results.get(1);

        assertEquals(
                200,
                deactivation.status(),
                deactivation.body());

        User account = reloadAccount();

        assertFalse(account.isActive());

        assertEquals(
                initialVersion + 1,
                account.getTokenVersion());

        if (appointmentStartResult.successful()) {

            assertEquals(
                    200,
                    appointmentStartResult.status());

            assertEquals(
                    AppointmentStatus.IN_PROGRESS,
                    appointmentStatus(appointmentId));

            assertEquals(
                    1L,
                    notificationCount(
                            customerA.getId(),
                            "APPOINTMENT_STARTED",
                            appointmentId));

        } else {

            assertTrue(
                    appointmentStartResult.status() == 401
                    || appointmentStartResult.status() == 403,
                    appointmentStartResult.toString());

            assertEquals(
                    AppointmentStatus.CONFIRMED,
                    appointmentStatus(appointmentId));

            assertEquals(
                    0L,
                    notificationCount(
                            customerA.getId(),
                            "APPOINTMENT_STARTED",
                            appointmentId));
        }

        // Calisan kaydi aktif kalir.
        // Sadece giris hesabi pasiflestirildi.

        assertTrue(
                employeeRepository
                        .findById(employee.getId())
                        .orElseThrow()
                        .isActive());

        // Eski JWT ile yeni islem yapilamaz.

        ApiResult oldTokenResult = executeRequest(
                get("/api/employee/profile")
                    .header(
                            "Authorization",
                            employeeToken));

        assertEquals(
                401,
                oldTokenResult.status(),
                oldTokenResult.body());
    }
}