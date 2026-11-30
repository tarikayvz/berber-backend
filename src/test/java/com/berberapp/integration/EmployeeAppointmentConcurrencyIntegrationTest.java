package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.entity.*;
import com.berberapp.repository.*;

import com.berberapp.enums.AppointmentStatus;

import com.berberapp.exception.BusinessException;

import com.berberapp.dto.EmployeeAccountResetPasswordRequest;
import com.berberapp.dto.EmployeeChangePasswordRequest;

import com.berberapp.security.AuthenticatedUserPrincipal;

import com.berberapp.service.AppointmentStatusService;
import com.berberapp.service.AppointmentAutomationTransactionService;
import com.berberapp.service.EmployeeAccountService;

class EmployeeAppointmentConcurrencyIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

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
    private AppointmentStatusService appointmentStatusService;

    @Autowired
    private AppointmentAutomationTransactionService
            appointmentAutomationTransactionService;

    @Autowired
    private EmployeeAccountService employeeAccountService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Autowired
    private JdbcTemplate jdbcTemplate;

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

    private static final int TIMEOUT_SECONDS = 30;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User owner;

    private User customer;

    private User employeeAccount;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private AuthenticatedUserPrincipal principal;

    private ExecutorService executor;

    private LocalDateTime now;

    // ==========================================
    // TEST RESULT
    // ==========================================

    private record OperationResult(
        int statusCode,
        String errorCode
    ) {}

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        executor = Executors.newFixedThreadPool(2);

        now = LocalDateTime.now(ZONE_ID);

        transactionTemplate.executeWithoutResult(status -> {

            owner = createUser("BARBER_OWNER");

            customer = createUser("CUSTOMER");

            employeeAccount = createUser("EMPLOYEE");

            shop = createShop();

            employee = createEmployee();

            service = createService();
        });

        principal = new AuthenticatedUserPrincipal(

            employeeAccount.getId(),

            employeeAccount.getEmail(),

            "EMPLOYEE",

            employeeAccount.getTokenVersion()
        );
    }

    // ==========================================
    // CREATE USER
    // ==========================================

    private User createUser(String role) {

        User user = new User();

        user.setName("Concurrency Test User");

        user.setEmail(
            UUID.randomUUID() + "@test.com");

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

        barberShop.setName("Employee Concurrency Barber");

        barberShop.setCity("Gumushane");

        barberShop.setDistrict("Kelkit");

        barberShop.setAddress("Test Adres");

        barberShop.setPhone("05551234567");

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

        newEmployee.setPhone("05554443322");

        newEmployee.setSpecialization("Sac Kesimi");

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

        BarberService barberService = new BarberService();

        barberService.setName("Sac Kesimi");

        barberService.setDescription("Test Hizmeti");

        barberService.setPrice(
            new BigDecimal("300.00"));

        barberService.setDurationMinutes(30);

        barberService.setActive(true);

        barberService.setBarberShop(shop);

        return barberServiceRepository
            .saveAndFlush(barberService);
    }

    // ==========================================
    // CREATE APPOINTMENT
    // ==========================================

    private Long createAppointment(

            AppointmentStatus appointmentStatus,

            LocalDateTime startDateTime,

            LocalDateTime endDateTime) {

        return transactionTemplate.execute(status -> {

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
                    service.getId()));

            appointment.setServiceName("Sac Kesimi");

            appointment.setTotalPrice(
                new BigDecimal("300.00"));

            appointment.setDurationMinutes(30);

            appointment.setStartDateTime(startDateTime);

            appointment.setEndDateTime(endDateTime);

            appointment.setStatus(appointmentStatus);

            appointment.setCustomerNote(
                "Employee concurrency test");

            return appointmentRepository
                .saveAndFlush(appointment)
                .getId();
        });
    }

    // ==========================================
    // CURRENT APPOINTMENT
    // ==========================================

    private Long createCurrentAppointment(
            AppointmentStatus status) {

        return createAppointment(

            status,

            now.minusMinutes(10),

            now.plusMinutes(20));
    }

    // ==========================================
    // EXPIRED APPOINTMENT
    // ==========================================

    private Long createExpiredAppointment(
            AppointmentStatus status) {

        return createAppointment(

            status,

            now.minusHours(2),

            now.minusMinutes(90));
    }

    // ==========================================
    // EXECUTE BUSINESS OPERATION
    // ==========================================

    private OperationResult executeOperation(
            Runnable operation) {

        try {

            operation.run();

            return new OperationResult(
                200,
                null);

        } catch (BusinessException exception) {

            return new OperationResult(

                exception.getStatus().value(),

                exception.getCode());
        }
    }

    // ==========================================
    // CONCURRENT TASK
    // ==========================================

    private Callable<OperationResult> concurrentTask(

            Callable<OperationResult> operation,

            CountDownLatch readyLatch,

            CountDownLatch startLatch) {

        return () -> {

            readyLatch.countDown();

            if (!startLatch.await(
                    10, TimeUnit.SECONDS)) {

                throw new IllegalStateException(
                    "Start latch timeout");
            }

            return operation.call();
        };
    }

    // ==========================================
    // RUN TWO CONCURRENT OPERATIONS
    // ==========================================

    private List<OperationResult> runConcurrentOperations(

            Callable<OperationResult> operation1,

            Callable<OperationResult> operation2)

            throws Exception {

        CountDownLatch readyLatch =
            new CountDownLatch(2);

        CountDownLatch startLatch =
            new CountDownLatch(1);

        Future<OperationResult> future1 =

            executor.submit(

                concurrentTask(
                    operation1,
                    readyLatch,
                    startLatch));

        Future<OperationResult> future2 =

            executor.submit(

                concurrentTask(
                    operation2,
                    readyLatch,
                    startLatch));

        try {

            assertTrue(

                readyLatch.await(
                    10, TimeUnit.SECONDS),

                "Thread'ler hazir olmadi");

        } finally {

            startLatch.countDown();
        }

        OperationResult result1 =

            future1.get(
                TIMEOUT_SECONDS,
                TimeUnit.SECONDS);

        OperationResult result2 =

            future2.get(
                TIMEOUT_SECONDS,
                TimeUnit.SECONDS);

        System.out.println(
            "Operation 1: " + result1);

        System.out.println(
            "Operation 2: " + result2);

        return List.of(result1, result2);
    }

    // ==========================================
    // ASSERT CONCURRENT RESULTS
    // ==========================================

    private void assertConcurrentResults(

            List<OperationResult> results,

            long expectedSuccess,

            long expectedConflict) {

        long successCount = results.stream()

            .filter(result ->
                result.statusCode() == 200)

            .count();

        long conflictCount = results.stream()

            .filter(result ->
                result.statusCode() == 409)

            .count();

        assertEquals(

            expectedSuccess,

            successCount,

            results.toString());

        assertEquals(

            expectedConflict,

            conflictCount,

            results.toString());
    }

    // ==========================================
    // ASSERT APPOINTMENT STATUS
    // ==========================================

    private void assertAppointmentStatus(

            Long appointmentId,

            AppointmentStatus expectedStatus) {

        AppointmentStatus actualStatus =

            transactionTemplate.execute(status ->

                appointmentRepository

                    .findById(appointmentId)

                    .orElseThrow()

                    .getStatus());

        assertEquals(
            expectedStatus,
            actualStatus);
    }

    // ==========================================
    // NOTIFICATION COUNT
    // ==========================================

    private long countNotifications(

            Long appointmentId,

            String notificationType) {

        String deduplicationKey =

            "APPOINTMENT:"

            + appointmentId

            + ":"

            + notificationType

            + ":USER:"

            + customer.getId();

        Long count = jdbcTemplate.queryForObject(

            """
            SELECT COUNT(*)
            FROM notifications
            WHERE deduplication_key = ?
            """,

            Long.class,

            deduplicationKey);

        return count == null ? 0L : count;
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
    // GET POSTGRESQL BACKEND PID
    // ==========================================

    private int getBackendPid() {

        Integer pid = jdbcTemplate.queryForObject(

            "SELECT pg_backend_pid()",

            Integer.class);

        assertNotNull(pid);

        return pid;
    }

    // ==========================================
    // WAIT FOR REAL DATABASE LOCK
    // ==========================================

    private void waitUntilBlocked(
            int blockerPid) {

        long deadline = System.nanoTime()

            + TimeUnit.SECONDS.toNanos(10);

        while (System.nanoTime() < deadline) {

            Boolean blocked =

                jdbcTemplate.queryForObject(

                    """
                    SELECT EXISTS (
                        SELECT 1
                        FROM pg_stat_activity
                        WHERE datname = current_database()
                          AND ? = ANY(pg_blocking_pids(pid))
                    )
                    """,

                    Boolean.class,

                    blockerPid);

            if (Boolean.TRUE.equals(blocked)) {

                return;
            }

            try {

                Thread.sleep(25);

            } catch (InterruptedException exception) {

                Thread.currentThread().interrupt();

                throw new IllegalStateException(

                    "Lock kontrolu kesintiye ugradi",

                    exception);
            }
        }

        fail("Beklenen PostgreSQL kilidi olusmadi");
    }

    // ==========================================
    // EXECUTE WHILE EMPLOYEE ROW IS LOCKED
    // ==========================================

    private OperationResult runWithEmployeeLock(

            Runnable concurrentOperation,

            Runnable accountMutation)

            throws Exception {

        Future<OperationResult> future =

            transactionTemplate.execute(status -> {

                // Once calisan satirini kilitle.

                employeeRepository

                    .findByIdForUpdate(
                        employee.getId())

                    .orElseThrow();

                int blockerPid = getBackendPid();

                // Ikinci transaction'i baslat.

                Future<OperationResult> worker =

                    executor.submit(() ->

                        executeOperation(
                            concurrentOperation));

                // Worker gercekten kilitte bekliyor mu?

                waitUntilBlocked(blockerPid);

                assertFalse(

                    worker.isDone(),

                    "Worker kilit beklemeden tamamlandi");

                // Kilit elimizdeyken hesabi degistir.

                accountMutation.run();

                // TransactionTemplate dondugunde
                // transaction commit edilir.

                return worker;
            });

        assertNotNull(future);

        // Commit sonrasinda worker kilidi alabilir.

        return future.get(

            TIMEOUT_SECONDS,

            TimeUnit.SECONDS);
    }

    // ==========================================
    // RESET EMPLOYEE PASSWORD
    // ==========================================

    private void resetEmployeePassword() {

        EmployeeAccountResetPasswordRequest request =

            new EmployeeAccountResetPasswordRequest();

        request.setTemporaryPassword(
            TEMP_PASSWORD);

        employeeAccountService.resetPassword(

            employee.getId(),

            request,

            owner.getEmail());
    }

    // ==========================================
    // CHANGE EMPLOYEE PASSWORD
    // ==========================================


private void changeEmployeePassword() {

    EmployeeChangePasswordRequest request =
        new EmployeeChangePasswordRequest();

    request.setCurrentPassword(
        TEMP_PASSWORD);

    request.setNewPassword(
        NEW_PASSWORD);

    request.setConfirmPassword(
        NEW_PASSWORD);

    User account = reloadAccount();

    employeeAccountService.changePassword(
        request,
        account.getEmail(),
        account.getTokenVersion());
}


    // ==========================================
    // RELOAD ACCOUNT
    // ==========================================

    private User reloadAccount() {

        return userRepository

            .findById(employeeAccount.getId())

            .orElseThrow();
    }

    // ==========================================
    // CREATE CURRENT PRINCIPAL
    // ==========================================

    private AuthenticatedUserPrincipal currentPrincipal() {

        User account = reloadAccount();

        return new AuthenticatedUserPrincipal(

            account.getId(),

            account.getEmail(),

            account.getRole(),

            account.getTokenVersion());
    }

    // ==========================================
    // ASSERT STALE TOKEN REJECTED
    // ==========================================

    private void assertStaleTokenRejected(
            OperationResult result) {

        assertEquals(
            401,
            result.statusCode());

        assertEquals(
            "TOKEN_VERSION_MISMATCH",
            result.errorCode());
    }

    // ==========================================
    // TEST 1
    // TWO EMPLOYEE START REQUESTS
    // ==========================================

    @Test
    void shouldPreventDoubleStartByEmployee()

            throws Exception {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        List<OperationResult> results =

            runConcurrentOperations(

                () -> executeOperation(() ->

                    appointmentStatusService

                        .startByEmployee(
                            appointmentId,
                            principal)),

                () -> executeOperation(() ->

                    appointmentStatusService

                        .startByEmployee(
                            appointmentId,
                            principal)));

        assertConcurrentResults(
            results, 1, 1);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.IN_PROGRESS);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_STARTED",

            1L);
    }

    // ==========================================
    // TEST 2
    // OWNER AND EMPLOYEE START
    // ==========================================

    @Test
    void shouldPreventDoubleStartByOwnerAndEmployee()

            throws Exception {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        List<OperationResult> results =

            runConcurrentOperations(

                () -> executeOperation(() ->

                    appointmentStatusService

                        .startAppointment(

                            appointmentId,

                            owner.getEmail())),

                () -> executeOperation(() ->

                    appointmentStatusService

                        .startByEmployee(

                            appointmentId,

                            principal)));

        assertConcurrentResults(
            results, 1, 1);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.IN_PROGRESS);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_STARTED",

            1L);
    }

    // ==========================================
    // TEST 3
    // DOUBLE COMPLETE
    // ==========================================

    @Test
    void shouldPreventDoubleCompletion()

            throws Exception {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        List<OperationResult> results =

            runConcurrentOperations(

                () -> executeOperation(() ->

                    appointmentStatusService

                        .completeByEmployee(

                            appointmentId,

                            principal)),

                () -> executeOperation(() ->

                    appointmentStatusService

                        .completeByEmployee(

                            appointmentId,

                            principal)));

        assertConcurrentResults(
            results, 1, 1);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.COMPLETED);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_COMPLETED",

            1L);
    }

    // ==========================================
    // TEST 4
    // DOUBLE NO_SHOW
    // ==========================================

    @Test
    void shouldPreventDoubleNoShow()

            throws Exception {

        Long appointmentId =

            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        List<OperationResult> results =

            runConcurrentOperations(

                () -> executeOperation(() ->

                    appointmentStatusService

                        .markNoShowByEmployee(

                            appointmentId,

                            principal)),

                () -> executeOperation(() ->

                    appointmentStatusService

                        .markNoShowByEmployee(

                            appointmentId,

                            principal)));

        assertConcurrentResults(
            results, 1, 1);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.NO_SHOW);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_NO_SHOW",

            1L);
    }

    // ==========================================
    // TEST 5
    // SCHEDULER AND EMPLOYEE NO_SHOW
    // ==========================================

    @Test
    void shouldPreventDuplicateNoShowWithScheduler()

            throws Exception {

        Long appointmentId =

            createExpiredAppointment(
                AppointmentStatus.CONFIRMED);

        List<OperationResult> results =

            runConcurrentOperations(

                () -> {

                    boolean changed =

                        appointmentAutomationTransactionService

                            .markExpiredConfirmedAppointmentAsNoShow(

                                appointmentId,

                                LocalDateTime.now(ZONE_ID));

                    return new OperationResult(

                        changed ? 200 : 409,

                        changed
                            ? null
                            : "ALREADY_PROCESSED");
                },

                () -> executeOperation(() ->

                    appointmentStatusService

                        .markNoShowByEmployee(

                            appointmentId,

                            principal)));

        assertConcurrentResults(
            results, 1, 1);

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.NO_SHOW);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_NO_SHOW",

            1L);
    }

    // ==========================================
    // TEST 6
    // ACCOUNT DEACTIVATION DURING LOCK
    // ==========================================

    @Test
    void shouldRejectOperationAfterAccountDeactivation()

            throws Exception {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        OperationResult result =

            runWithEmployeeLock(

                () -> appointmentStatusService

                    .startByEmployee(

                        appointmentId,

                        principal),

                () -> employeeAccountService

                    .deactivateAccount(

                        employee.getId(),

                        owner.getEmail()));

        assertStaleTokenRejected(result);

        User account = reloadAccount();

        assertFalse(account.isActive());

        assertEquals(
            1L,
            account.getTokenVersion());

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.CONFIRMED);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_STARTED",

            0L);
    }

    // ==========================================
    // TEST 7
    // PASSWORD RESET DURING LOCK
    // ==========================================

    @Test
    void shouldRejectOperationAfterConcurrentPasswordReset()

            throws Exception {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        OperationResult result =

            runWithEmployeeLock(

                () -> appointmentStatusService

                    .startByEmployee(

                        appointmentId,

                        principal),

                this::resetEmployeePassword);

        assertStaleTokenRejected(result);

        User account = reloadAccount();

        assertEquals(
            1L,
            account.getTokenVersion());

        assertTrue(
            account.isPasswordChangeRequired());

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.CONFIRMED);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_STARTED",

            0L);
    }

    // ==========================================
    // TEST 8
    // RESET AND PASSWORD CHANGE DURING LOCK
    // ==========================================

    @Test
    void shouldRejectOldPrincipalAfterResetAndPasswordChange()

            throws Exception {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        OperationResult result =

            runWithEmployeeLock(

                () -> appointmentStatusService

                    .startByEmployee(

                        appointmentId,

                        principal),

                () -> {

                    resetEmployeePassword();

                    changeEmployeePassword();
                });

        assertStaleTokenRejected(result);

        User account = reloadAccount();

        assertTrue(account.isActive());

        assertFalse(
            account.isPasswordChangeRequired());

        assertEquals(
            2L,
            account.getTokenVersion());

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.CONFIRMED);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_STARTED",

            0L);
    }

    // ==========================================
    // TEST 9
    // STALE AND CURRENT PRINCIPAL
    // ==========================================

    @Test
    void shouldAllowOnlyCurrentPrincipal()

            throws Exception {

        Long appointmentId =

            createCurrentAppointment(
                AppointmentStatus.CONFIRMED);

        resetEmployeePassword();

        changeEmployeePassword();

        AuthenticatedUserPrincipal newPrincipal =

            currentPrincipal();

        assertEquals(
            2L,
            newPrincipal.getTokenVersion());

        List<OperationResult> results =

            runConcurrentOperations(

                () -> executeOperation(() ->

                    appointmentStatusService

                        .startByEmployee(

                            appointmentId,

                            principal)),

                () -> executeOperation(() ->

                    appointmentStatusService

                        .startByEmployee(

                            appointmentId,

                            newPrincipal)));

        assertStaleTokenRejected(
            results.get(0));

        assertEquals(

            200,

            results.get(1).statusCode());

        assertAppointmentStatus(

            appointmentId,

            AppointmentStatus.IN_PROGRESS);

        assertNotificationCount(

            appointmentId,

            "APPOINTMENT_STARTED",

            1L);
    }

    // ==========================================
    // TEST 10
    // INDEPENDENT APPOINTMENTS
    // ==========================================

    @Test
    void shouldCompleteDifferentAppointmentsSafely()

            throws Exception {

        Long appointmentId1 =

            createAppointment(

                AppointmentStatus.IN_PROGRESS,

                now.minusHours(2),

                now.minusMinutes(90));

        Long appointmentId2 =

            createCurrentAppointment(
                AppointmentStatus.IN_PROGRESS);

        List<OperationResult> results =

            runConcurrentOperations(

                () -> executeOperation(() ->

                    appointmentStatusService

                        .completeByEmployee(

                            appointmentId1,

                            principal)),

                () -> executeOperation(() ->

                    appointmentStatusService

                        .completeByEmployee(

                            appointmentId2,

                            principal)));

        assertConcurrentResults(
            results, 2, 0);

        assertAppointmentStatus(

            appointmentId1,

            AppointmentStatus.COMPLETED);

        assertAppointmentStatus(

            appointmentId2,

            AppointmentStatus.COMPLETED);

        assertNotificationCount(

            appointmentId1,

            "APPOINTMENT_COMPLETED",

            1L);

        assertNotificationCount(

            appointmentId2,

            "APPOINTMENT_COMPLETED",

            1L);
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @AfterEach
    void tearDown() throws InterruptedException {

        // 1. Thread'leri sonlandir.

        if (executor != null) {

            executor.shutdownNow();

            assertTrue(

                executor.awaitTermination(

                    TIMEOUT_SECONDS,

                    TimeUnit.SECONDS),

                "Thread'ler sonlandirilamadi");
        }

        if (shop == null || shop.getId() == null) {

            return;
        }

        transactionTemplate.executeWithoutResult(status -> {

            // 2. Bildirimleri sil.

            for (User user :

                    List.of(
                        owner,
                        customer,
                        employeeAccount)) {

                jdbcTemplate.update(

                    """
                    DELETE FROM notifications
                    WHERE recipient_id = ?
                    """,

                    user.getId());
            }

            // 3. Randevulari sil.

            appointmentRepository.deleteAll(

                appointmentRepository

                    .findByBarberShopIdOrderByStartDateTimeAsc(

                        shop.getId()));

            appointmentRepository.flush();

            // 4. Calisani sil.

            employeeRepository.deleteById(
                employee.getId());

            employeeRepository.flush();

            // 5. Hizmeti sil.

            barberServiceRepository.deleteById(
                service.getId());

            barberServiceRepository.flush();

            // 6. Isletmeyi sil.

            barberShopRepository.deleteById(
                shop.getId());

            barberShopRepository.flush();

            // 7. Kullanici hesaplarini sil.

            userRepository.deleteAllById(

                List.of(

                    owner.getId(),

                    customer.getId(),

                    employeeAccount.getId()));

            userRepository.flush();
        });
    }
}