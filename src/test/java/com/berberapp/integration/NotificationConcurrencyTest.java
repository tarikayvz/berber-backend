package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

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

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.dto.NotificationResponse;

import com.berberapp.entity.Notification;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.exception.ResourceNotFoundException;

import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.service.NotificationService;

class NotificationConcurrencyTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final long REFERENCE_ID = 100L;

    private static final int TIMEOUT_SECONDS = 30;

    private static final String TITLE =
        "Test Bildirimi";

    private static final String MESSAGE =
        "Concurrency test bildirimi.";

    // ==========================================
    // TEST DATA
    // ==========================================

    private TransactionTemplate transactionTemplate;

    private User customer;

    private User otherCustomer;

    private final List<Long> userIds =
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

        userIds.clear();

        transactionTemplate.executeWithoutResult(status -> {

            customer = createUser("Test Customer");

            otherCustomer = createUser("Other Customer");
        });
    }

    // ==========================================
    // CLEANUP
    // ==========================================

    @AfterEach
    void cleanUp() {

        if (transactionTemplate == null) {
            return;
        }

        transactionTemplate.executeWithoutResult(status -> {

            // Once bildirimleri sil.

            for (Long userId : userIds) {

                jdbcTemplate.update(
                    """
                    DELETE FROM notifications
                    WHERE recipient_id = ?
                    """,
                    userId);
            }

            // Sonra kullanicilari sil.

            for (Long userId : userIds) {

                jdbcTemplate.update(
                    """
                    DELETE FROM users
                    WHERE id = ?
                    """,
                    userId);
            }
        });
    }

    // ==========================================
    // HELPER: CREATE USER
    // ==========================================

    private User createUser(String name) {

        User user = new User();

        user.setName(name);

        user.setEmail(
            UUID.randomUUID() + "@example.com");

        user.setPassword("TestPassword123!");

        user.setPhone("05551234567");

        user.setRole("CUSTOMER");

        User savedUser =
            userRepository.saveAndFlush(user);

        userIds.add(savedUser.getId());

        return savedUser;
    }

    // ==========================================
    // HELPER: CREATE NOTIFICATION
    // ==========================================

    private boolean createNotification(
            User recipient,
            Long referenceId,
            NotificationType type) {

        return notificationService.createNotification(
            recipient.getId(),
            type,
            TITLE,
            MESSAGE,
            NotificationReferenceType.APPOINTMENT,
            referenceId);
    }

    private boolean createNotification(
            User recipient,
            Long referenceId) {

        return createNotification(
            recipient,
            referenceId,
            NotificationType.APPOINTMENT_CONFIRMED);
    }

    // ==========================================
    // HELPER: DEDUPLICATION KEY
    // ==========================================

    private String notificationKey(
            User recipient,
            Long referenceId,
            NotificationType type) {

        return "APPOINTMENT:"
            + referenceId
            + ":"
            + type.name()
            + ":USER:"
            + recipient.getId();
    }

    // ==========================================
    // HELPER: GET NOTIFICATION
    // ==========================================

    private Notification getNotification(
            User recipient,
            Long referenceId) {

        String key = notificationKey(
            recipient,
            referenceId,
            NotificationType.APPOINTMENT_CONFIRMED);

        return notificationRepository
            .findByDeduplicationKey(key)
            .orElseThrow();
    }

    // ==========================================
    // HELPER: CREATE AND GET NOTIFICATION ID
    // ==========================================

    private Long createAndGetNotificationId(
            User recipient,
            Long referenceId) {

        assertTrue(
            createNotification(recipient, referenceId));

        return getNotification(
            recipient,
            referenceId)
            .getId();
    }

    // ==========================================
    // HELPER: COUNT ALL NOTIFICATIONS
    // ==========================================

    private long countAllNotifications(User recipient) {

        Long count = jdbcTemplate.queryForObject(
            """
            SELECT COUNT(*)
            FROM notifications
            WHERE recipient_id = ?
            """,
            Long.class,
            recipient.getId());

        return count == null ? 0L : count;
    }

    // ==========================================
    // HELPER: COUNT ACTIVE NOTIFICATIONS
    // ==========================================

    private long countActiveNotifications(
            User recipient) {

        return notificationService
            .getNotifications(
                recipient.getEmail(),
                0,
                100)
            .getTotalElements();
    }

    // ==========================================
    // HELPER: COUNT UNREAD NOTIFICATIONS
    // ==========================================

    private long countUnreadNotifications(
            User recipient) {

        return notificationService
            .getUnreadCount(recipient.getEmail())
            .getUnreadCount();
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

                    // Thread hazir.

                    readyLatch.countDown();

                    // Diger thread'leri bekle.

                    boolean started = startLatch.await(
                        TIMEOUT_SECONDS,
                        TimeUnit.SECONDS);

                    if (!started) {

                        throw new IllegalStateException(
                            "Start latch timeout");
                    }

                    // Islemi baslat.

                    return task.call();
                });

                futures.add(future);
            }

            // Butun thread'lerin hazir olmasini bekle.

            assertTrue(
                readyLatch.await(
                    TIMEOUT_SECONDS,
                    TimeUnit.SECONDS),
                "Threads could not become ready");

            // Butun thread'leri serbest birak.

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
    // TEST 1: TWO THREADS SAME NOTIFICATION
    // ==========================================

    @Test
    void shouldCreateOnlyOneNotificationWithTwoThreads()
            throws Exception {

        List<Callable<Boolean>> tasks = List.of(

            () -> createNotification(
                customer,
                REFERENCE_ID),

            () -> createNotification(
                customer,
                REFERENCE_ID)
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(2, results.size());

        assertEquals(
            1L,
            countSuccessfulResults(results));

        assertEquals(
            1L,
            countAllNotifications(customer));

        assertEquals(
            1L,
            countActiveNotifications(customer));

        assertEquals(
            1L,
            countUnreadNotifications(customer));
    }

    // ==========================================
    // TEST 2: TEN THREADS SAME NOTIFICATION
    // ==========================================

    @Test
    void shouldCreateOnlyOneNotificationWithTenThreads()
            throws Exception {

        List<Callable<Boolean>> tasks =
            new ArrayList<>();

        for (int i = 0; i < 10; i++) {

            tasks.add(() ->
                createNotification(
                    customer,
                    REFERENCE_ID));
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

        assertEquals(
            1L,
            countAllNotifications(customer));

        assertEquals(
            1L,
            countUnreadNotifications(customer));
    }

    // ==========================================
    // TEST 3: DIFFERENT RECIPIENTS
    // ==========================================

    @Test
    void shouldCreateNotificationsForDifferentRecipients()
            throws Exception {

        List<Callable<Boolean>> tasks = List.of(

            () -> createNotification(
                customer,
                REFERENCE_ID),

            () -> createNotification(
                otherCustomer,
                REFERENCE_ID)
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(
            2L,
            countSuccessfulResults(results));

        assertEquals(
            1L,
            countAllNotifications(customer));

        assertEquals(
            1L,
            countAllNotifications(otherCustomer));

        Notification first =
            getNotification(
                customer,
                REFERENCE_ID);

        Notification second =
            getNotification(
                otherCustomer,
                REFERENCE_ID);

        assertNotEquals(
            first.getId(),
            second.getId());

        assertNotEquals(
            first.getDeduplicationKey(),
            second.getDeduplicationKey());
    }

    // ==========================================
    // TEST 4: DIFFERENT REFERENCES
    // ==========================================

    @Test
    void shouldCreateNotificationsForDifferentAppointments()
            throws Exception {

        List<Callable<Boolean>> tasks = List.of(

            () -> createNotification(
                customer,
                101L),

            () -> createNotification(
                customer,
                102L)
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(
            2L,
            countSuccessfulResults(results));

        assertEquals(
            2L,
            countAllNotifications(customer));

        assertEquals(
            2L,
            countUnreadNotifications(customer));

        assertNotEquals(
            getNotification(customer, 101L).getId(),
            getNotification(customer, 102L).getId());
    }

    // ==========================================
    // TEST 5: DIFFERENT NOTIFICATION TYPES
    // ==========================================

    @Test
    void shouldCreateDifferentNotificationTypesConcurrently()
            throws Exception {

        List<Callable<Boolean>> tasks = List.of(

            () -> createNotification(
                customer,
                REFERENCE_ID,
                NotificationType.APPOINTMENT_CONFIRMED),

            () -> createNotification(
                customer,
                REFERENCE_ID,
                NotificationType.APPOINTMENT_REMINDER)
        );

        List<Boolean> results =
            runConcurrently(tasks);

        assertEquals(
            2L,
            countSuccessfulResults(results));

        assertEquals(
            2L,
            countAllNotifications(customer));

        String confirmedKey = notificationKey(
            customer,
            REFERENCE_ID,
            NotificationType.APPOINTMENT_CONFIRMED);

        String reminderKey = notificationKey(
            customer,
            REFERENCE_ID,
            NotificationType.APPOINTMENT_REMINDER);

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(confirmedKey));

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(reminderKey));
    }

    // ==========================================
    // TEST 6: CONCURRENT MARK AS READ
    // ==========================================

    @Test
    void shouldMarkSameNotificationAsReadConcurrently()
            throws Exception {

        Long notificationId =
            createAndGetNotificationId(
                customer,
                REFERENCE_ID);

        assertEquals(
            1L,
            countUnreadNotifications(customer));

        List<Callable<NotificationResponse>> tasks =
            List.of(

                () -> notificationService.markAsRead(
                    notificationId,
                    customer.getEmail()),

                () -> notificationService.markAsRead(
                    notificationId,
                    customer.getEmail())
            );

        List<NotificationResponse> results =
            runConcurrently(tasks);

        assertEquals(2, results.size());

        NotificationResponse first =
            results.get(0);

        NotificationResponse second =
            results.get(1);

        assertTrue(first.isRead());

        assertTrue(second.isRead());

        assertNotNull(first.getReadAt());

        assertNotNull(second.getReadAt());

        // Okunma zamani degismemeli.

        assertEquals(
            first.getReadAt(),
            second.getReadAt());

        Notification saved =
            notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertTrue(saved.isRead());

        assertFalse(saved.isDeleted());

        assertEquals(
            first.getReadAt(),
            saved.getReadAt());

        assertEquals(
            0L,
            countUnreadNotifications(customer));

        assertEquals(
            1L,
            countAllNotifications(customer));
    }

    // ==========================================
    // TEST 7: CONCURRENT DELETE
    // ==========================================

    @Test
    void shouldDeleteSameNotificationOnlyOnce()
            throws Exception {

        Long notificationId =
            createAndGetNotificationId(
                customer,
                REFERENCE_ID);

        Callable<Boolean> deleteTask = () -> {

            try {

                notificationService.deleteNotification(
                    notificationId,
                    customer.getEmail());

                return true;

            } catch (ResourceNotFoundException exception) {

                assertEquals(
                    "NOTIFICATION_NOT_FOUND",
                    exception.getCode());

                return false;
            }
        };

        List<Boolean> results =
            runConcurrently(
                List.of(deleteTask, deleteTask));

        assertEquals(
            1L,
            countSuccessfulResults(results));

        assertEquals(
            1L,
            results.stream()
                .filter(Boolean.FALSE::equals)
                .count());

        Notification saved =
            notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertTrue(saved.isDeleted());

        assertNotNull(saved.getDeletedAt());

        // Soft delete oldugu icin kayit durmali.

        assertEquals(
            1L,
            countAllNotifications(customer));

        assertEquals(
            0L,
            countActiveNotifications(customer));

        assertEquals(
            0L,
            countUnreadNotifications(customer));
    }

    // ==========================================
    // TEST 8: CONCURRENT READ AND DELETE
    // ==========================================

    @Test
    void shouldHandleConcurrentReadAndDelete()
            throws Exception {

        Long notificationId =
            createAndGetNotificationId(
                customer,
                REFERENCE_ID);

        Callable<String> readTask = () -> {

            try {

                NotificationResponse response =
                    notificationService.markAsRead(
                        notificationId,
                        customer.getEmail());

                assertTrue(response.isRead());

                return "READ_SUCCESS";

            } catch (ResourceNotFoundException exception) {

                assertEquals(
                    "NOTIFICATION_NOT_FOUND",
                    exception.getCode());

                return "READ_NOT_FOUND";
            }
        };

        Callable<String> deleteTask = () -> {

            notificationService.deleteNotification(
                notificationId,
                customer.getEmail());

            return "DELETE_SUCCESS";
        };

        List<String> results =
            runConcurrently(
                List.of(readTask, deleteTask));

        assertTrue(
            results.contains("DELETE_SUCCESS"));

        assertTrue(
            results.contains("READ_SUCCESS")
                || results.contains("READ_NOT_FOUND"));

        Notification saved =
            notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertTrue(saved.isDeleted());

        assertNotNull(saved.getDeletedAt());

        if (results.contains("READ_SUCCESS")) {

            assertTrue(saved.isRead());

            assertNotNull(saved.getReadAt());

        } else {

            assertFalse(saved.isRead());

            assertNull(saved.getReadAt());
        }

        assertEquals(
            0L,
            countActiveNotifications(customer));

        assertEquals(
            0L,
            countUnreadNotifications(customer));

        assertEquals(
            1L,
            countAllNotifications(customer));
    }

    // ==========================================
    // TEST 9: CONCURRENT MARK ALL AS READ
    // ==========================================

    @Test
    void shouldMarkAllNotificationsAsReadConcurrently()
            throws Exception {

        for (long referenceId = 1;
                referenceId <= 5;
                referenceId++) {

            assertTrue(
                createNotification(
                    customer,
                    referenceId));
        }

        assertTrue(
            createNotification(
                otherCustomer,
                REFERENCE_ID));

        assertEquals(
            5L,
            countUnreadNotifications(customer));

        List<Callable<Integer>> tasks = List.of(

            () -> notificationService.markAllAsRead(
                customer.getEmail()),

            () -> notificationService.markAllAsRead(
                customer.getEmail())
        );

        List<Integer> results =
            runConcurrently(tasks);

        int totalUpdated =
            results.stream()
                .mapToInt(Integer::intValue)
                .sum();

        assertEquals(5, totalUpdated);

        assertEquals(
            0L,
            countUnreadNotifications(customer));

        assertEquals(
            5L,
            countActiveNotifications(customer));

        // Diger kullanicinin bildirimi etkilenmemeli.

        assertEquals(
            1L,
            countUnreadNotifications(otherCustomer));

        List<NotificationResponse> notifications =
            notificationService
                .getNotifications(
                    customer.getEmail(),
                    0,
                    100)
                .getContent();

        assertTrue(
            notifications.stream()
                .allMatch(NotificationResponse::isRead));

        assertTrue(
            notifications.stream()
                .allMatch(notification ->
                    notification.getReadAt() != null));
    }

    // ==========================================
    // TEST 10: RECREATE DELETED NOTIFICATION
    // ==========================================

    @Test
    void shouldNotRecreateDeletedNotificationConcurrently()
            throws Exception {

        Long notificationId =
            createAndGetNotificationId(
                customer,
                REFERENCE_ID);

        notificationService.deleteNotification(
            notificationId,
            customer.getEmail());

        Notification deletedNotification =
            notificationRepository
                .findById(notificationId)
                .orElseThrow();

        LocalDateTime originalDeletedAt =
            deletedNotification.getDeletedAt();

        assertNotNull(originalDeletedAt);

        List<Callable<Boolean>> tasks = List.of(

            () -> createNotification(
                customer,
                REFERENCE_ID),

            () -> createNotification(
                customer,
                REFERENCE_ID)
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
            1L,
            countAllNotifications(customer));

        assertEquals(
            0L,
            countActiveNotifications(customer));

        Notification saved =
            notificationRepository
                .findById(notificationId)
                .orElseThrow();

        assertTrue(saved.isDeleted());

        assertEquals(
            originalDeletedAt,
            saved.getDeletedAt());
    }
}