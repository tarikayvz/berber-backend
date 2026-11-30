package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.config.AppointmentAutomationProperties;

import com.berberapp.dto.AppointmentAutomationResult;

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

import com.berberapp.service.AppointmentAutomationService;
import com.berberapp.service.AppointmentAutomationTransactionService;
import com.berberapp.service.AppointmentStatusService;

class AppointmentAutomationConcurrencyTest
        extends BaseIntegrationTest {

    private static final LocalDateTime NOW =
            LocalDateTime.of(
                    2030, 1, 15, 14, 0);

    @Autowired
    private AppointmentAutomationService
            automationService;

    @Autowired
    private AppointmentAutomationTransactionService
            transactionService;

    @Autowired
    private AppointmentStatusService
            appointmentStatusService;

    @Autowired
    private AppointmentAutomationProperties
            properties;

    @Autowired
    private AppointmentRepository
            appointmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository
            barberShopRepository;

    @Autowired
    private EmployeeRepository
            employeeRepository;

    @Autowired
    private BarberServiceRepository
            barberServiceRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PlatformTransactionManager
            transactionManager;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private TransactionTemplate transactionTemplate;

    private ExecutorService executorService;

    private User owner;

    private User customer;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private int originalLockTimeout;

    private final List<Long> appointmentIds =
            new ArrayList<>();

    // ==========================================
    // TEST FIXTURE
    // ==========================================

    @BeforeEach
    void setUp() {

        transactionTemplate =
                new TransactionTemplate(
                        transactionManager);

        executorService =
                Executors.newFixedThreadPool(2);

        originalLockTimeout =
                properties.getLockTimeout();

        appointmentIds.clear();

        transactionTemplate.executeWithoutResult(
                transactionStatus -> {

            owner = createUser(
                    "Concurrency Owner",
                    "BARBER_OWNER");

            customer = createUser(
                    "Concurrency Customer",
                    "CUSTOMER");

            shop = new BarberShop();

            shop.setName("Concurrency Test Barber");
            shop.setCity("Samsun");
            shop.setDistrict("Atakum");
            shop.setAddress("Test Mahallesi No 10");
            shop.setPhone("05551234567");
            shop.setDescription("Concurrency test shop");
            shop.setOwner(owner);

            shop = barberShopRepository
                    .saveAndFlush(shop);

            employee = new Employee();

            employee.setName("Mehmet Yilmaz");
            employee.setPhone("05559876543");
            employee.setSpecialization("Sac kesimi");
            employee.setDescription("Test employee");
            employee.setActive(true);
            employee.setBarberShop(shop);

            employee = employeeRepository
                    .saveAndFlush(employee);

            service = new BarberService();

            service.setName("Sac Kesimi");
            service.setDescription("Test service");
            service.setPrice(new BigDecimal("300.00"));
            service.setDurationMinutes(30);
            service.setActive(true);
            service.setBarberShop(shop);

            service = barberServiceRepository
                    .saveAndFlush(service);
        });
    }

    // ==========================================
    // TEST CLEANUP
    // ==========================================

    @AfterEach
    void tearDown() throws InterruptedException {

        executorService.shutdownNow();

        assertTrue(
                executorService.awaitTermination(
                        30,
                        TimeUnit.SECONDS),
                "Executor could not be terminated");

        properties.setLockTimeout(
                originalLockTimeout);

        transactionTemplate.executeWithoutResult(
                transactionStatus -> {

            // Delete notifications before deleting their recipients.
            if (customer != null && customer.getId() != null) {
                jdbcTemplate.update(
                        "DELETE FROM notifications WHERE recipient_id = ?",
                        customer.getId());
            }

            if (owner != null && owner.getId() != null) {
                jdbcTemplate.update(
                        "DELETE FROM notifications WHERE recipient_id = ?",
                        owner.getId());
            }

            if (!appointmentIds.isEmpty()) {

                appointmentRepository
                        .deleteAllByIdInBatch(
                                appointmentIds);

                appointmentRepository.flush();
            }

            if (employee != null
                    && employee.getId() != null) {

                employeeRepository.deleteById(
                        employee.getId());

                employeeRepository.flush();
            }

            if (service != null
                    && service.getId() != null) {

                barberServiceRepository.deleteById(
                        service.getId());

                barberServiceRepository.flush();
            }

            if (shop != null
                    && shop.getId() != null) {

                barberShopRepository.deleteById(
                        shop.getId());

                barberShopRepository.flush();
            }

            if (customer != null
                    && customer.getId() != null) {

                userRepository.deleteById(
                        customer.getId());
            }

            if (owner != null
                    && owner.getId() != null) {

                userRepository.deleteById(
                        owner.getId());
            }

            userRepository.flush();
        });
    }

    // ==========================================
    // FIXTURE HELPERS
    // ==========================================

    private User createUser(
            String name,
            String role) {

        User user = new User();

        user.setName(name);

        user.setEmail(
                UUID.randomUUID()
                        + "@example.com");

        user.setPassword(
                passwordEncoder.encode(
                        "GucluSifre123!"));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    private Long createAppointment(
            AppointmentStatus status,
            LocalDateTime startDateTime) {

        Long appointmentId =
                transactionTemplate.execute(
                        transactionStatus -> {

            Appointment appointment =
                    new Appointment();

            appointment.setCustomer(customer);
            appointment.setBarberShop(shop);
            appointment.setEmployee(employee);
            appointment.setService(service);

            appointment.setServiceName(
                    service.getName());

            appointment.setTotalPrice(
                    service.getPrice());

            appointment.setDurationMinutes(
                    service.getDurationMinutes());

            appointment.setStartDateTime(
                    startDateTime);

            appointment.setEndDateTime(
                    startDateTime.plusMinutes(
                            service.getDurationMinutes()));

            appointment.setStatus(status);

            appointment.setCustomerNote(
                    "Concurrency test appointment");

            return appointmentRepository
                    .saveAndFlush(appointment)
                    .getId();
        });

        appointmentIds.add(appointmentId);

        return appointmentId;
    }

    private Appointment getAppointment(
            Long appointmentId) {

        return appointmentRepository
                .findById(appointmentId)
                .orElseThrow();
    }

    private AppointmentStatus getStatus(
            Long appointmentId) {

        return getAppointment(
                appointmentId).getStatus();
    }

    // ==========================================
    // CONCURRENCY HELPERS
    // ==========================================

    private void awaitLatch(
            CountDownLatch latch) {

        try {

            if (!latch.await(
                    30,
                    TimeUnit.SECONDS)) {

                throw new IllegalStateException(
                        "Latch wait timed out");
            }

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Thread interrupted",
                    exception);
        }
    }

    private <T> List<T> runConcurrently(
            Callable<T> firstOperation,
            Callable<T> secondOperation)
            throws Exception {

        CountDownLatch readyLatch =
                new CountDownLatch(2);

        CountDownLatch startLatch =
                new CountDownLatch(1);

        Future<T> firstFuture =
                executorService.submit(() -> {

            readyLatch.countDown();

            awaitLatch(startLatch);

            return firstOperation.call();
        });

        Future<T> secondFuture =
                executorService.submit(() -> {

            readyLatch.countDown();

            awaitLatch(startLatch);

            return secondOperation.call();
        });

        try {

            assertTrue(
                    readyLatch.await(
                            10,
                            TimeUnit.SECONDS));

            startLatch.countDown();

            T firstResult =
                    firstFuture.get(
                            30,
                            TimeUnit.SECONDS);

            T secondResult =
                    secondFuture.get(
                            30,
                            TimeUnit.SECONDS);

            return List.of(
                    firstResult,
                    secondResult);

        } finally {

            startLatch.countDown();

            firstFuture.cancel(true);

            secondFuture.cancel(true);
        }
    }

    private Future<?> holdAppointmentLock(
            Long appointmentId,
            CountDownLatch lockAcquiredLatch,
            CountDownLatch releaseLockLatch) {

        return executorService.submit(() -> {

            transactionTemplate.executeWithoutResult(
                    transactionStatus -> {

                appointmentRepository
                        .findByIdForUpdate(
                                appointmentId)
                        .orElseThrow();

                lockAcquiredLatch.countDown();

                awaitLatch(releaseLockLatch);
            });
        });
    }

    private boolean containsSqlState(
            Throwable exception,
            String expectedSqlState) {

        Throwable current = exception;

        while (current != null) {

            if (current instanceof SQLException sqlException) {

                if (expectedSqlState.equals(
                        sqlException.getSQLState())) {

                    return true;
                }
            }

            current = current.getCause();
        }

        return false;
    }

    private String getCurrentLockTimeout() {

        return entityManager
                .createNativeQuery("""
                        SELECT current_setting(
                            'lock_timeout'
                        )
                        """)
                .getSingleResult()
                .toString();
    }

    // ==========================================
    // TEST 1
    // SAME PENDING APPOINTMENT
    // ==========================================

    @Test
    void shouldCancelSamePendingAppointmentOnlyOnce()
            throws Exception {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        List<Boolean> results =
                runConcurrently(

            () -> transactionService
                    .cancelExpiredPendingAppointment(
                            appointmentId,
                            NOW),

            () -> transactionService
                    .cancelExpiredPendingAppointment(
                            appointmentId,
                            NOW)
        );

        long successfulOperations =
                results.stream()
                        .filter(Boolean::booleanValue)
                        .count();

        assertEquals(
                1L,
                successfulOperations);

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(appointmentId));
    }

    // ==========================================
    // TEST 2
    // SAME CONFIRMED APPOINTMENT
    // ==========================================

    @Test
    void shouldMarkSameConfirmedAppointmentAsNoShowOnlyOnce()
            throws Exception {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(1));

        List<Boolean> results =
                runConcurrently(

            () -> transactionService
                    .markExpiredConfirmedAppointmentAsNoShow(
                            appointmentId,
                            NOW),

            () -> transactionService
                    .markExpiredConfirmedAppointmentAsNoShow(
                            appointmentId,
                            NOW)
        );

        long successfulOperations =
                results.stream()
                        .filter(Boolean::booleanValue)
                        .count();

        assertEquals(
                1L,
                successfulOperations);

        assertEquals(
                AppointmentStatus.NO_SHOW,
                getStatus(appointmentId));
    }

    // ==========================================
    // TEST 3
    // DIFFERENT APPOINTMENTS
    // ==========================================

    @Test
    void shouldProcessDifferentAppointmentsConcurrently()
            throws Exception {

        Long firstId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(2));

        Long secondId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(1));

        List<Boolean> results =
                runConcurrently(

            () -> transactionService
                    .cancelExpiredPendingAppointment(
                            firstId,
                            NOW),

            () -> transactionService
                    .markExpiredConfirmedAppointmentAsNoShow(
                            secondId,
                            NOW)
        );

        assertTrue(results.get(0));

        assertTrue(results.get(1));

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(firstId));

        assertEquals(
                AppointmentStatus.NO_SHOW,
                getStatus(secondId));
    }

    // ==========================================
    // TEST 4
    // TWO AUTOMATION SERVICES
    // ==========================================

    @Test
    void shouldProcessAppointmentsOnlyOnceAcrossConcurrentRuns()
            throws Exception {

        Long pendingId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(2));

        Long confirmedId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(1));

        List<AppointmentAutomationResult> results =
                runConcurrently(

            () -> automationService
                    .processExpiredAppointments(NOW),

            () -> automationService
                    .processExpiredAppointments(NOW)
        );

        int totalCancelled =
                results.stream()
                        .mapToInt(
                                AppointmentAutomationResult
                                        ::getCancelledAppointments)
                        .sum();

        int totalNoShow =
                results.stream()
                        .mapToInt(
                                AppointmentAutomationResult
                                        ::getNoShowAppointments)
                        .sum();

        int totalFailed =
                results.stream()
                        .mapToInt(
                                AppointmentAutomationResult
                                        ::getFailedAppointments)
                        .sum();

        assertEquals(1, totalCancelled);

        assertEquals(1, totalNoShow);

        assertEquals(0, totalFailed);

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(pendingId));

        assertEquals(
                AppointmentStatus.NO_SHOW,
                getStatus(confirmedId));
    }

    // ==========================================
    // TEST 5
    // REAL POSTGRESQL LOCK TIMEOUT
    // ==========================================

    @Test
    void shouldFailWhenDatabaseLockTimeoutIsExceeded()
            throws Exception {

        properties.setLockTimeout(500);

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        CountDownLatch lockAcquiredLatch =
                new CountDownLatch(1);

        CountDownLatch releaseLockLatch =
                new CountDownLatch(1);

        Future<?> lockHolder =
                holdAppointmentLock(
                        appointmentId,
                        lockAcquiredLatch,
                        releaseLockLatch);

        try {

            assertTrue(
                    lockAcquiredLatch.await(
                            10,
                            TimeUnit.SECONDS));

            Future<RuntimeException> timeoutFuture =
                    executorService.submit(() ->

                assertThrows(
                        RuntimeException.class,
                        () -> transactionService
                                .cancelExpiredPendingAppointment(
                                        appointmentId,
                                        NOW))
            );

            RuntimeException exception =
                    timeoutFuture.get(
                            10,
                            TimeUnit.SECONDS);

            assertTrue(
                    containsSqlState(
                            exception,
                            "55P03"),
                    "Expected PostgreSQL lock timeout");

        } finally {

            releaseLockLatch.countDown();

            lockHolder.get(
                    10,
                    TimeUnit.SECONDS);
        }

        assertEquals(
                AppointmentStatus.PENDING,
                getStatus(appointmentId));
    }

    // ==========================================
    // TEST 6
    // RETRY AFTER LOCK RELEASE
    // ==========================================

    @Test
    void shouldProcessAppointmentAfterLockIsReleased()
            throws Exception {

        properties.setLockTimeout(500);

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        CountDownLatch lockAcquiredLatch =
                new CountDownLatch(1);

        CountDownLatch releaseLockLatch =
                new CountDownLatch(1);

        Future<?> lockHolder =
                holdAppointmentLock(
                        appointmentId,
                        lockAcquiredLatch,
                        releaseLockLatch);

        try {

            assertTrue(
                    lockAcquiredLatch.await(
                            10,
                            TimeUnit.SECONDS));

            Future<RuntimeException> timeoutFuture =
                    executorService.submit(() ->

                assertThrows(
                        RuntimeException.class,
                        () -> transactionService
                                .cancelExpiredPendingAppointment(
                                        appointmentId,
                                        NOW))
            );

            RuntimeException exception =
                    timeoutFuture.get(
                            10,
                            TimeUnit.SECONDS);

            assertTrue(
                    containsSqlState(
                            exception,
                            "55P03"));

        } finally {

            releaseLockLatch.countDown();

            lockHolder.get(
                    10,
                    TimeUnit.SECONDS);
        }

        boolean updated =
                transactionService
                        .cancelExpiredPendingAppointment(
                                appointmentId,
                                NOW);

        assertTrue(updated);

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(appointmentId));
    }

    // ==========================================
    // TEST 7
    // FAILED TRANSACTION ISOLATION
    // ==========================================

    @Test
    void shouldContinueProcessingAfterOneAppointmentFails()
            throws Exception {

        properties.setLockTimeout(500);

        Long lockedId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(3));

        Long availableId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(2));

        Long confirmedId =
                createAppointment(
                        AppointmentStatus.CONFIRMED,
                        NOW.minusHours(1));

        CountDownLatch lockAcquiredLatch =
                new CountDownLatch(1);

        CountDownLatch releaseLockLatch =
                new CountDownLatch(1);

        Future<?> lockHolder =
                holdAppointmentLock(
                        lockedId,
                        lockAcquiredLatch,
                        releaseLockLatch);

        try {

            assertTrue(
                    lockAcquiredLatch.await(
                            10,
                            TimeUnit.SECONDS));

            Future<AppointmentAutomationResult> future =
                    executorService.submit(
                            () -> automationService
                                    .processExpiredAppointments(
                                            NOW));

            AppointmentAutomationResult result =
                    future.get(
                            15,
                            TimeUnit.SECONDS);

            assertEquals(
                    1,
                    result.getFailedAppointments());

            assertEquals(
                    1,
                    result.getCancelledAppointments());

            assertEquals(
                    1,
                    result.getNoShowAppointments());

            assertTrue(result.hasFailures());

            assertEquals(
                    AppointmentStatus.CANCELLED,
                    getStatus(availableId));

            assertEquals(
                    AppointmentStatus.NO_SHOW,
                    getStatus(confirmedId));

        } finally {

            releaseLockLatch.countDown();

            lockHolder.get(
                    10,
                    TimeUnit.SECONDS);
        }

        assertEquals(
                AppointmentStatus.PENDING,
                getStatus(lockedId));

        AppointmentAutomationResult retryResult =
                automationService
                        .processExpiredAppointments(NOW);

        assertEquals(
                1,
                retryResult.getCancelledAppointments());

        assertEquals(
                0,
                retryResult.getFailedAppointments());

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(lockedId));
    }

    // ==========================================
    // TEST 8
    // TRANSACTION LOCAL CONFIGURATION
    // ==========================================

    @Test
    void shouldNotLeakLockTimeoutIntoOuterTransaction() {

        properties.setLockTimeout(500);

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        transactionTemplate.executeWithoutResult(
                transactionStatus -> {

            String before =
                    getCurrentLockTimeout();

            assertTrue(
                    transactionService
                            .cancelExpiredPendingAppointment(
                                    appointmentId,
                                    NOW));

            String after =
                    getCurrentLockTimeout();

            assertEquals(before, after);
        });

        assertEquals(
                AppointmentStatus.CANCELLED,
                getStatus(appointmentId));
    }

    // ==========================================
    // TEST 9
    // STATUS RECHECK AFTER LOCK
    // ==========================================

    @Test
    void shouldRecheckCurrentStatusAfterLockIsReleased()
            throws Exception {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.PENDING,
                        NOW.minusHours(1));

        CountDownLatch lockAcquiredLatch =
                new CountDownLatch(1);

        CountDownLatch releaseLockLatch =
                new CountDownLatch(1);

        CountDownLatch automationStartedLatch =
                new CountDownLatch(1);

        Future<?> firstFuture =
                executorService.submit(() -> {

            transactionTemplate.executeWithoutResult(
                    transactionStatus -> {

                Appointment appointment =
                        appointmentRepository
                                .findByIdForUpdate(
                                        appointmentId)
                                .orElseThrow();

                appointment.setStatus(
                        AppointmentStatus.REJECTED);

                appointment.setCancellationReason(
                        "Rejected by owner");

                appointmentRepository.saveAndFlush(
                        appointment);

                lockAcquiredLatch.countDown();

                awaitLatch(releaseLockLatch);
            });
        });

        try {

            assertTrue(
                    lockAcquiredLatch.await(
                            10,
                            TimeUnit.SECONDS));

            Future<Boolean> automationFuture =
                    executorService.submit(() -> {

                automationStartedLatch.countDown();

                return transactionService
                        .cancelExpiredPendingAppointment(
                                appointmentId,
                                NOW);
            });

            assertTrue(
                    automationStartedLatch.await(
                            10,
                            TimeUnit.SECONDS));

            releaseLockLatch.countDown();

            firstFuture.get(
                    10,
                    TimeUnit.SECONDS);

            boolean updated =
                    automationFuture.get(
                            10,
                            TimeUnit.SECONDS);

            assertFalse(updated);

        } finally {

            releaseLockLatch.countDown();

            firstFuture.get(
                    10,
                    TimeUnit.SECONDS);
        }

        Appointment appointment =
                getAppointment(appointmentId);

        assertEquals(
                AppointmentStatus.REJECTED,
                appointment.getStatus());

        assertEquals(
                "Rejected by owner",
                appointment.getCancellationReason());
    }

    // ==========================================
    // TEST 10
    // OWNER COMPLETION AND AUTOMATION
    // ==========================================

    @Test
    void shouldNotOverwriteOwnerCompletedAppointment()
            throws Exception {

        Long appointmentId =
                createAppointment(
                        AppointmentStatus.IN_PROGRESS,
                        NOW.minusHours(1));

        List<Boolean> results =
                runConcurrently(

            () -> {

                appointmentStatusService
                        .completeAppointment(
                                appointmentId,
                                owner.getEmail());

                return true;
            },

            () -> transactionService
                    .markExpiredConfirmedAppointmentAsNoShow(
                            appointmentId,
                            NOW)
        );

        assertTrue(results.get(0));

        assertFalse(results.get(1));

        assertEquals(
                AppointmentStatus.COMPLETED,
                getStatus(appointmentId));
    }
}