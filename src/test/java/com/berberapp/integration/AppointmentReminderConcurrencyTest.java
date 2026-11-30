package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.config.AppointmentReminderProperties;

import com.berberapp.entity.Appointment;
import com.berberapp.entity.BarberShop;
import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.Notification;
import com.berberapp.entity.User;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.BarberServiceRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.service.AppointmentReminderService;
import com.berberapp.service.AppointmentReminderTransactionService;
import com.berberapp.service.NotificationService;

class AppointmentReminderConcurrencyTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private AppointmentReminderService reminderService;

    @Autowired
    private AppointmentReminderTransactionService
        reminderTransactionService;

    @Autowired
    private AppointmentReminderProperties properties;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private BarberServiceRepository barberServiceRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
        ZoneId.of("Europe/Istanbul");

    private static final BigDecimal PRICE =
        new BigDecimal("300.00");

    private static final int DURATION = 30;

    private static final int TIMEOUT_SECONDS = 30;

    // ==========================================
    // TEST DATA
    // ==========================================

    private TransactionTemplate transactionTemplate;

    private User customer;

    private User otherCustomer;

    private User owner;

    private BarberShop shop;

    private Employee employee;

    private BarberService service;

    private LocalDateTime now;

    private int originalBatchSize;

    private int originalMinutesBefore;

    private int originalLockTimeout;

    private boolean originalEnabled;

    private boolean propertiesCaptured;

    private final List<Long> userIds =
        new ArrayList<>();

    private final List<Long> appointmentIds =
        new ArrayList<>();

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        transactionTemplate =
            new TransactionTemplate(transactionManager);

        transactionTemplate.setPropagationBehavior(
            TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        transactionTemplate.setIsolationLevel(
            TransactionDefinition.ISOLATION_READ_COMMITTED);

        originalBatchSize =
            properties.getBatchSize();

        originalMinutesBefore =
            properties.getMinutesBefore();

        originalLockTimeout =
            properties.getLockTimeout();

        originalEnabled =
            properties.isEnabled();

        propertiesCaptured = true;

        properties.setBatchSize(100);

        properties.setMinutesBefore(60);

        properties.setLockTimeout(10000);

        properties.setEnabled(true);

        // PostgreSQL timestamp hassasiyeti.

        now = LocalDateTime.now(ZONE_ID)
            .truncatedTo(ChronoUnit.MICROS);

        userIds.clear();

        appointmentIds.clear();

        // Test verilerini olustur ve commit et.

        transactionTemplate.executeWithoutResult(status -> {

            customer = createUser(
                "Test Customer",
                "CUSTOMER");

            otherCustomer = createUser(
                "Other Customer",
                "CUSTOMER");

            owner = createUser(
                "Test Owner",
                "BARBER_OWNER");

            shop = createShop();

            employee = createEmployee();

            service = createBarberService();
        });
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @AfterEach
    void cleanUp() {

        try {

            if (transactionTemplate == null) {
                return;
            }

            transactionTemplate.executeWithoutResult(
                status -> {

                    // Once bildirimleri sil.

                    for (Long userId : userIds) {

                        jdbcTemplate.update(
                            """
                            DELETE FROM notifications
                            WHERE recipient_id = ?
                            """,
                            userId);
                    }

                    // Randevulari sil.

                    for (Long appointmentId :
                            appointmentIds) {

                        jdbcTemplate.update(
                            """
                            DELETE FROM appointments
                            WHERE id = ?
                            """,
                            appointmentId);
                    }

                    // Hizmeti sil.

                    if (service != null
                            && service.getId() != null) {

                        jdbcTemplate.update(
                            """
                            DELETE FROM barber_services
                            WHERE id = ?
                            """,
                            service.getId());
                    }

                    // Calisani sil.

                    if (employee != null
                            && employee.getId() != null) {

                        jdbcTemplate.update(
                            """
                            DELETE FROM employees
                            WHERE id = ?
                            """,
                            employee.getId());
                    }

                    // Isletmeyi sil.

                    if (shop != null
                            && shop.getId() != null) {

                        jdbcTemplate.update(
                            """
                            DELETE FROM barber_shops
                            WHERE id = ?
                            """,
                            shop.getId());
                    }

                    // Kullanicilari sil.

                    for (Long userId : userIds) {

                        jdbcTemplate.update(
                            """
                            DELETE FROM users
                            WHERE id = ?
                            """,
                            userId);
                    }
                });

        } finally {

            // Ayarlari eski haline getir.

            if (propertiesCaptured) {

                properties.setBatchSize(
                    originalBatchSize);

                properties.setMinutesBefore(
                    originalMinutesBefore);

                properties.setLockTimeout(
                    originalLockTimeout);

                properties.setEnabled(
                    originalEnabled);
            }
        }
    }

    // ==========================================
    // HELPER: CREATE USER
    // ==========================================

    private User createUser(
            String name,
            String role) {

        User user = new User();

        user.setName(name);

        user.setEmail(
            UUID.randomUUID() + "@example.com");

        user.setPassword("TestPassword123!");

        user.setPhone("05551234567");

        user.setRole(role);

        User savedUser =
            userRepository.saveAndFlush(user);

        userIds.add(savedUser.getId());

        return savedUser;
    }

    // ==========================================
    // HELPER: CREATE SHOP
    // ==========================================

    private BarberShop createShop() {

        BarberShop barberShop = new BarberShop();

        barberShop.setName("Test Premium Barber");

        barberShop.setCity("Samsun");

        barberShop.setDistrict("Atakum");

        barberShop.setAddress(
            "Test Mahallesi No 10");

        barberShop.setPhone("05551234567");

        barberShop.setDescription("Test isletmesi");

        barberShop.setOwner(owner);

        return barberShopRepository
            .saveAndFlush(barberShop);
    }

    // ==========================================
    // HELPER: CREATE EMPLOYEE
    // ==========================================

    private Employee createEmployee() {

        Employee newEmployee = new Employee();

        newEmployee.setName("Test Employee");

        newEmployee.setPhone("05551234568");

        newEmployee.setSpecialization("Sac kesimi");

        newEmployee.setDescription("Test calisani");

        newEmployee.setActive(true);

        newEmployee.setBarberShop(shop);

        return employeeRepository
            .saveAndFlush(newEmployee);
    }

    // ==========================================
    // HELPER: CREATE SERVICE
    // ==========================================

    private BarberService createBarberService() {

        BarberService barberService =
            new BarberService();

        barberService.setName("Sac Kesimi");

        barberService.setDescription("Test hizmeti");

        barberService.setPrice(PRICE);

        barberService.setDurationMinutes(DURATION);

        barberService.setActive(true);

        barberService.setBarberShop(shop);

        return barberServiceRepository
            .saveAndFlush(barberService);
    }

    // ==========================================
    // HELPER: CREATE APPOINTMENT
    // ==========================================

    private Appointment createAppointment(
            AppointmentStatus status,
            LocalDateTime startDateTime) {

        return createAppointment(
            customer,
            status,
            startDateTime);
    }

    private Appointment createAppointment(
            User appointmentCustomer,
            AppointmentStatus status,
            LocalDateTime startDateTime) {

        return transactionTemplate.execute(
            transactionStatus -> {

                Appointment appointment =
                    new Appointment();

                appointment.setCustomer(
                    userRepository.getReferenceById(
                        appointmentCustomer.getId()));

                appointment.setBarberShop(
                    barberShopRepository.getReferenceById(
                        shop.getId()));

                appointment.setEmployee(
                    employeeRepository.getReferenceById(
                        employee.getId()));

                appointment.setService(
                    barberServiceRepository.getReferenceById(
                        service.getId()));

                appointment.setServiceName(
                    service.getName());

                appointment.setTotalPrice(PRICE);

                appointment.setDurationMinutes(DURATION);

                appointment.setStartDateTime(
                    startDateTime);

                appointment.setEndDateTime(
                    startDateTime.plusMinutes(DURATION));

                appointment.setStatus(status);

                appointment.setCustomerNote(
                    "Concurrency test randevusu");

                Appointment savedAppointment =
                    appointmentRepository
                        .saveAndFlush(appointment);

                appointmentIds.add(
                    savedAppointment.getId());

                return savedAppointment;
            });
    }

    // ==========================================
    // HELPER: REMINDER KEY
    // ==========================================

    private String reminderKey(
            Long appointmentId,
            Long recipientId) {

        return "APPOINTMENT:"
            + appointmentId
            + ":APPOINTMENT_REMINDER:USER:"
            + recipientId;
    }

    // ==========================================
    // HELPER: GET REMINDER
    // ==========================================

    private Notification getReminder(
            Long appointmentId,
            User recipient) {

        return notificationRepository
            .findByDeduplicationKey(
                reminderKey(
                    appointmentId,
                    recipient.getId()))
            .orElseThrow();
    }

    // ==========================================
    // HELPER: COUNT REMINDERS
    // ==========================================

    private long countReminders(
            Long appointmentId,
            User recipient) {

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM notifications
            WHERE recipient_id = ?
              AND reference_id = ?
              AND reference_type = 'APPOINTMENT'
              AND type = 'APPOINTMENT_REMINDER'
            """,
            Long.class,
            recipient.getId(),
            appointmentId);

        return count == null ? 0L : count;
    }

    // ==========================================
    // HELPER: COUNT ACTIVE REMINDERS
    // ==========================================

    private long countActiveReminders(
            User recipient) {

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM notifications
            WHERE recipient_id = ?
              AND type = 'APPOINTMENT_REMINDER'
              AND deleted = false
            """,
            Long.class,
            recipient.getId());

        return count == null ? 0L : count;
    }

    // ==========================================
    // HELPER: ASSERT SINGLE REMINDER
    // ==========================================

    private Notification assertSingleReminder(
            Long appointmentId,
            User recipient) {

        assertEquals(
            1L,
            countReminders(
                appointmentId,
                recipient));

        Notification notification =
            getReminder(
                appointmentId,
                recipient);

        assertEquals(
            NotificationType.APPOINTMENT_REMINDER,
            notification.getType());

        assertEquals(
            NotificationReferenceType.APPOINTMENT,
            notification.getReferenceType());

        assertEquals(
            appointmentId,
            notification.getReferenceId());

        assertNotNull(notification.getTitle());

        assertFalse(notification.getTitle().isBlank());

        assertNotNull(notification.getMessage());

        assertFalse(notification.getMessage().isBlank());

        return notification;
    }

    // ==========================================
    // HELPER: CANCEL APPOINTMENT
    // ==========================================

    private void cancelAppointment(Long appointmentId) {

        transactionTemplate.executeWithoutResult(
            status -> {

                Appointment appointment =
                    appointmentRepository
                        .findByIdForUpdate(appointmentId)
                        .orElseThrow();

                assertEquals(
                    AppointmentStatus.CONFIRMED,
                    appointment.getStatus());

                appointment.setStatus(
                    AppointmentStatus.CANCELLED);

                appointment.setCancellationReason(
                    "Concurrency test iptal islemi");

                appointmentRepository
                    .saveAndFlush(appointment);
            });
    }

    // ==========================================
    // HELPER: RUN CONCURRENT TASKS
    // ==========================================

    private <T> List<T> runConcurrently(
            List<Callable<T>> tasks)
            throws Exception {

        int threadCount = tasks.size();

        ExecutorService executor =
            Executors.newFixedThreadPool(threadCount);

        CountDownLatch readyLatch =
            new CountDownLatch(threadCount);

        CountDownLatch startLatch =
            new CountDownLatch(1);

        List<Future<T>> futures =
            new ArrayList<>();

        try {

            for (Callable<T> task : tasks) {

                Future<T> future = executor.submit(() -> {

                    readyLatch.countDown();

                    boolean started = startLatch.await(
                        TIMEOUT_SECONDS,
                        TimeUnit.SECONDS);

                    if (!started) {

                        throw new IllegalStateException(
                            "Start latch timeout");
                    }

                    return task.call();
                });

                futures.add(future);
            }

            assertTrue(
                readyLatch.await(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS),
                "Threads could not become ready");

            startLatch.countDown();

            List<T> results =
                new ArrayList<>();

            for (Future<T> future : futures) {

                results.add(
                    future.get(
                        TIMEOUT_SECONDS,
                        TimeUnit.SECONDS));
            }

            return results;

        } finally {

            startLatch.countDown();

            executor.shutdownNow();

            assertTrue(
                executor.awaitTermination(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS),
                "Executor could not terminate");
        }
    }

    // ==========================================
    // HELPER: COUNT SUCCESSFUL RESULTS
    // ==========================================

    private long countSuccessfulResults(
            List<Boolean> results) {

        return results.stream()
            .filter(Boolean.TRUE::equals)
            .count();
    }

    // ==========================================
    // TEST 1: TWO THREADS SAME APPOINTMENT
    // ==========================================

    @Test
    void shouldCreateOnlyOneReminderWithTwoThreads()
            throws Exception {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));

        Long appointmentId =
            appointment.getId();

        List<Callable<Boolean>> tasks = List.of(

            () -> reminderTransactionService
                .createReminder(appointmentId),

            () -> reminderTransactionService
                .createReminder(appointmentId)
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(2, results.size());

        assertEquals(
            1L,
            countSuccessfulResults(results));

        assertEquals(
            1L,
            results.stream()
                .filter(Boolean.FALSE::equals)
                .count());

        Notification notification =
            assertSingleReminder(
                appointmentId,
                customer);

        assertFalse(notification.isRead());

        assertFalse(notification.isDeleted());

        assertEquals(
            1L,
            countActiveReminders(customer));
    }

    // ==========================================
    // TEST 2: TEN THREADS SAME APPOINTMENT
    // ==========================================

    @Test
    void shouldCreateOnlyOneReminderWithTenThreads()
            throws Exception {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));

        Long appointmentId =
            appointment.getId();

        List<Callable<Boolean>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 10; i++) {

            tasks.add(() ->
                reminderTransactionService
                    .createReminder(appointmentId));
        }

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(10, results.size());

        assertEquals(
            1L,
            countSuccessfulResults(results));

        assertEquals(
            9L,
            results.stream()
                .filter(Boolean.FALSE::equals)
                .count());

        assertSingleReminder(
            appointmentId,
            customer);

        assertEquals(
            1L,
            countActiveReminders(customer));

        assertEquals(
            1L,
            notificationService
                .getUnreadCount(customer.getEmail())
                .getUnreadCount());
    }

    // ==========================================
    // TEST 3: TWO CONCURRENT SCHEDULER RUNS
    // ==========================================

    @Test
    void shouldPreventDuplicateRemindersFromConcurrentSchedulerRuns()
            throws Exception {

        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(10));

        Appointment second =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));

        Appointment third =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(50));

        List<Callable<
            AppointmentReminderService.ReminderResult>>
                tasks = List.of(

                    reminderService::processReminders,

                    reminderService::processReminders
                );

        List<AppointmentReminderService.ReminderResult>
            results = runConcurrently(tasks);

        int totalCreated =
            results.stream()
                .mapToInt(
                    AppointmentReminderService
                        .ReminderResult::created)
                .sum();

        int totalFailed =
            results.stream()
                .mapToInt(
                    AppointmentReminderService
                        .ReminderResult::failed)
                .sum();

        int totalScanned =
            results.stream()
                .mapToInt(
                    AppointmentReminderService
                        .ReminderResult::scanned)
                .sum();

        int totalSkipped =
            results.stream()
                .mapToInt(
                    AppointmentReminderService
                        .ReminderResult::skipped)
                .sum();

        assertEquals(3, totalCreated);

        assertEquals(0, totalFailed);

        assertEquals(
            totalScanned,
            totalCreated + totalSkipped + totalFailed);

        assertSingleReminder(
            first.getId(),
            customer);

        assertSingleReminder(
            second.getId(),
            customer);

        assertSingleReminder(
            third.getId(),
            customer);

        assertEquals(
            3L,
            countActiveReminders(customer));

        // Yeni scheduler turunda kayit olusmamali.

        AppointmentReminderService.ReminderResult next =
            reminderService.processReminders();

        assertEquals(0, next.scanned());

        assertEquals(0, next.created());
    }

    // ==========================================
    // TEST 4: DIFFERENT APPOINTMENTS
    // ==========================================

    @Test
    void shouldCreateRemindersForDifferentAppointmentsConcurrently()
            throws Exception {

        Appointment first =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(10));

        Appointment second =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(45));

        List<Callable<Boolean>> tasks = List.of(

            () -> reminderTransactionService
                .createReminder(first.getId()),

            () -> reminderTransactionService
                .createReminder(second.getId())
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(
            2L,
            countSuccessfulResults(results));

        Notification firstNotification =
            assertSingleReminder(
                first.getId(),
                customer);

        Notification secondNotification =
            assertSingleReminder(
                second.getId(),
                customer);

        assertNotEquals(
            firstNotification.getId(),
            secondNotification.getId());

        assertNotEquals(
            firstNotification.getDeduplicationKey(),
            secondNotification.getDeduplicationKey());

        assertEquals(
            2L,
            countActiveReminders(customer));
    }

    // ==========================================
    // TEST 5: DIFFERENT CUSTOMERS
    // ==========================================

    @Test
    void shouldCreateRemindersForDifferentCustomersConcurrently()
            throws Exception {

        Appointment first =
            createAppointment(
                customer,
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(10));

        Appointment second =
            createAppointment(
                otherCustomer,
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(45));

        List<Callable<Boolean>> tasks = List.of(

            () -> reminderTransactionService
                .createReminder(first.getId()),

            () -> reminderTransactionService
                .createReminder(second.getId())
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(
            2L,
            countSuccessfulResults(results));

        assertSingleReminder(
            first.getId(),
            customer);

        assertSingleReminder(
            second.getId(),
            otherCustomer);

        assertEquals(
            0L,
            countReminders(
                first.getId(),
                otherCustomer));

        assertEquals(
            0L,
            countReminders(
                second.getId(),
                customer));

        assertEquals(
            1L,
            countActiveReminders(customer));

        assertEquals(
            1L,
            countActiveReminders(otherCustomer));

        assertEquals(
            0L,
            countActiveReminders(owner));
    }

    // ==========================================
    // TEST 6: CONCURRENT REMINDER AND CANCELLATION
    // ==========================================

    @Test
    void shouldHandleConcurrentReminderAndCancellation()
            throws Exception {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));

        Long appointmentId =
            appointment.getId();

        Callable<String> reminderTask = () -> {

            boolean created =
                reminderTransactionService
                    .createReminder(appointmentId);

            return created
                ? "REMINDER_CREATED"
                : "REMINDER_SKIPPED";
        };

        Callable<String> cancellationTask = () -> {

            cancelAppointment(appointmentId);

            return "APPOINTMENT_CANCELLED";
        };

        List<String> results =
            runConcurrently(
                List.of(
                    reminderTask,
                    cancellationTask));

        assertTrue(
            results.contains(
                "APPOINTMENT_CANCELLED"));

        Appointment saved =
            appointmentRepository
                .findById(appointmentId)
                .orElseThrow();

        assertEquals(
            AppointmentStatus.CANCELLED,
            saved.getStatus());

        if (results.contains("REMINDER_CREATED")) {

            assertSingleReminder(
                appointmentId,
                customer);

        } else {

            assertTrue(
                results.contains("REMINDER_SKIPPED"));

            assertEquals(
                0L,
                countReminders(
                    appointmentId,
                    customer));
        }

        // Iptal sonrasi yeni hatirlatma olusmamali.

        assertFalse(
            reminderTransactionService
                .createReminder(appointmentId));
    }

    // ==========================================
    // TEST 7: CANCELLATION COMMITS FIRST
    // ==========================================

    @Test
    void shouldSkipReminderWhenCancellationCommitsFirst()
            throws Exception {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));

        Long appointmentId =
            appointment.getId();

        ExecutorService executor =
            Executors.newFixedThreadPool(2);

        CountDownLatch cancellationLocked =
            new CountDownLatch(1);

        CountDownLatch reminderStarted =
            new CountDownLatch(1);

        CountDownLatch allowCancellationCommit =
            new CountDownLatch(1);

        try {

            Future<Void> cancellationFuture =
                executor.submit(() -> {

                    transactionTemplate.executeWithoutResult(
                        status -> {

                            Appointment lockedAppointment =
                                appointmentRepository
                                    .findByIdForUpdate(
                                        appointmentId)
                                    .orElseThrow();

                            lockedAppointment.setStatus(
                                AppointmentStatus.CANCELLED);

                            lockedAppointment
                                .setCancellationReason(
                                    "Concurrency test iptali");

                            appointmentRepository
                                .saveAndFlush(
                                    lockedAppointment);

                            // Randevu kilitli, commit yok.

                            cancellationLocked.countDown();

                            try {

                                boolean allowed =
                                    allowCancellationCommit
                                        .await(
                                            TIMEOUT_SECONDS,
                                            TimeUnit.SECONDS);

                                if (!allowed) {

                                    throw new IllegalStateException(
                                        "Cancellation commit timeout");
                                }

                            } catch (
                                    InterruptedException exception) {

                                Thread.currentThread()
                                    .interrupt();

                                throw new IllegalStateException(
                                    exception);
                            }
                        });

                    return null;
                });

            assertTrue(
                cancellationLocked.await(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS));

            Future<Boolean> reminderFuture =
                executor.submit(() -> {

                    reminderStarted.countDown();

                    return reminderTransactionService
                        .createReminder(appointmentId);
                });

            assertTrue(
                reminderStarted.await(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS));

            // Iptal transaction'inin commit edilmesine izin ver.

            allowCancellationCommit.countDown();

            cancellationFuture.get(
                TIMEOUT_SECONDS,
                TimeUnit.SECONDS);

            boolean created =
                reminderFuture.get(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS);

            assertFalse(created);

            assertEquals(
                0L,
                countReminders(
                    appointmentId,
                    customer));

            Appointment saved =
                appointmentRepository
                    .findById(appointmentId)
                    .orElseThrow();

            assertEquals(
                AppointmentStatus.CANCELLED,
                saved.getStatus());

        } finally {

            allowCancellationCommit.countDown();

            executor.shutdownNow();

            assertTrue(
                executor.awaitTermination(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS));
        }
    }

    // ==========================================
    // TEST 8: PENDING APPOINTMENT
    // ==========================================

    @Test
    void shouldNotCreateReminderForPendingAppointmentConcurrently()
            throws Exception {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.PENDING,
                now.plusMinutes(30));

        Long appointmentId =
            appointment.getId();

        List<Callable<Boolean>> tasks = List.of(

            () -> reminderTransactionService
                .createReminder(appointmentId),

            () -> reminderTransactionService
                .createReminder(appointmentId)
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(
            0L,
            countSuccessfulResults(results));

        assertEquals(
            2L,
            results.stream()
                .filter(Boolean.FALSE::equals)
                .count());

        assertEquals(
            0L,
            countReminders(
                appointmentId,
                customer));

        assertEquals(
            AppointmentStatus.PENDING,
            appointmentRepository
                .findById(appointmentId)
                .orElseThrow()
                .getStatus());
    }

    // ==========================================
    // TEST 9: DELETED REMINDER
    // ==========================================

    @Test
    void shouldNotRecreateDeletedReminderConcurrently()
            throws Exception {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));

        Long appointmentId =
            appointment.getId();

        assertTrue(
            reminderTransactionService
                .createReminder(appointmentId));

        Notification notification =
            getReminder(
                appointmentId,
                customer);

        notificationService.deleteNotification(
            notification.getId(),
            customer.getEmail());

        Notification deleted =
            getReminder(
                appointmentId,
                customer);

        assertTrue(deleted.isDeleted());

        LocalDateTime originalDeletedAt =
            deleted.getDeletedAt();

        assertNotNull(originalDeletedAt);

        List<Callable<Boolean>> tasks = List.of(

            () -> reminderTransactionService
                .createReminder(appointmentId),

            () -> reminderTransactionService
                .createReminder(appointmentId)
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(
            0L,
            countSuccessfulResults(results));

        Notification saved =
            assertSingleReminder(
                appointmentId,
                customer);

        assertTrue(saved.isDeleted());

        assertEquals(
            originalDeletedAt,
            saved.getDeletedAt());

        assertEquals(
            0L,
            countActiveReminders(customer));

        assertEquals(
            1L,
            countReminders(
                appointmentId,
                customer));
    }

    // ==========================================
    // TEST 10: READ REMINDER
    // ==========================================

    @Test
    void shouldNotRecreateReadReminderConcurrently()
            throws Exception {

        Appointment appointment =
            createAppointment(
                AppointmentStatus.CONFIRMED,
                now.plusMinutes(30));

        Long appointmentId =
            appointment.getId();

        assertTrue(
            reminderTransactionService
                .createReminder(appointmentId));

        Notification notification =
            getReminder(
                appointmentId,
                customer);

        notificationService.markAsRead(
            notification.getId(),
            customer.getEmail());

        Notification readNotification =
            getReminder(
                appointmentId,
                customer);

        assertTrue(readNotification.isRead());

        LocalDateTime originalReadAt =
            readNotification.getReadAt();

        assertNotNull(originalReadAt);

        List<Callable<Boolean>> tasks = List.of(

            () -> reminderTransactionService
                .createReminder(appointmentId),

            () -> reminderTransactionService
                .createReminder(appointmentId)
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(
            0L,
            countSuccessfulResults(results));

        Notification saved =
            assertSingleReminder(
                appointmentId,
                customer);

        assertTrue(saved.isRead());

        assertFalse(saved.isDeleted());

        assertEquals(
            originalReadAt,
            saved.getReadAt());

        assertEquals(
            1L,
            countActiveReminders(customer));

        assertEquals(
            0L,
            notificationService
                .getUnreadCount(customer.getEmail())
                .getUnreadCount());
    }
}