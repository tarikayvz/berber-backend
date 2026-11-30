package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityManager;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import org.springframework.jdbc.core.JdbcTemplate;

import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.Notification;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

@Transactional
class NotificationRepositoryTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User customer1;

    private User customer2;

    private static final LocalDateTime NOW =
        LocalDateTime.of(2030, 1, 15, 14, 0);

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        customer1 = createUser("Test Customer 1");

        customer2 = createUser("Test Customer 2");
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

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE NOTIFICATION
    // ==========================================

    private Notification createNotification(
            User recipient) {

        Notification notification =
            new Notification();

        notification.setRecipient(recipient);

        notification.setType(
            NotificationType.APPOINTMENT_CONFIRMED);

        notification.setTitle(
            "Randevunuz onaylandi");

        notification.setMessage(
            "Test bildirim mesaji");

        notification.setReferenceType(
            NotificationReferenceType.APPOINTMENT);

        notification.setReferenceId(100L);

        notification.setDeduplicationKey(
            UUID.randomUUID().toString());

        return notificationRepository
            .saveAndFlush(notification);
    }

    // ==========================================
    // HELPER: NATIVE INSERT
    // ==========================================

    private int insertNotification(

            Long recipientId,

            Long referenceId,

            String deduplicationKey,

            LocalDateTime createdAt) {

        return notificationRepository
            .insertNotificationIfAbsent(

                recipientId,

                NotificationType
                    .APPOINTMENT_REMINDER.name(),

                "Randevu hatirlatmasi",

                "Randevunuz yaklasiyor",

                NotificationReferenceType
                    .APPOINTMENT.name(),

                referenceId,

                deduplicationKey,

                createdAt);
    }

    // ==========================================
    // HELPER: RELOAD NOTIFICATION
    // ==========================================

    private Notification reloadNotification(Long id) {

        entityManager.flush();

        entityManager.clear();

        return notificationRepository
            .findById(id)
            .orElseThrow();
    }

    // ==========================================
    // TEST 1: SAVE NOTIFICATION
    // ==========================================

    @Test
    void shouldSaveNotification() {

        Notification notification =
            createNotification(customer1);

        assertNotNull(notification.getId());

        Notification saved =
            reloadNotification(notification.getId());

        assertEquals(
            customer1.getId(),
            saved.getRecipient().getId());

        assertEquals(
            NotificationType.APPOINTMENT_CONFIRMED,
            saved.getType());

        assertEquals(
            "Randevunuz onaylandi",
            saved.getTitle());

        assertEquals(
            "Test bildirim mesaji",
            saved.getMessage());

        assertEquals(
            NotificationReferenceType.APPOINTMENT,
            saved.getReferenceType());

        assertEquals(
            100L,
            saved.getReferenceId());
    }

    // ==========================================
    // TEST 2: DEFAULT VALUES
    // ==========================================

    @Test
    void shouldSetDefaultValues() {

        Notification notification =
            createNotification(customer1);

        Notification saved =
            reloadNotification(notification.getId());

        assertFalse(saved.isRead());

        assertNull(saved.getReadAt());

        assertFalse(saved.isDeleted());

        assertNull(saved.getDeletedAt());

        assertNotNull(saved.getCreatedAt());
    }

    // ==========================================
    // TEST 3: FIND OWN NOTIFICATIONS
    // ==========================================

    @Test
    void shouldFindOnlyRecipientNotifications() {

        createNotification(customer1);

        createNotification(customer1);

        createNotification(customer2);

        Page<Notification> result =
            notificationRepository
                .findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(

                    customer1.getId(),

                    PageRequest.of(0, 20));

        assertEquals(
            2,
            result.getTotalElements());

        assertTrue(

            result.getContent()
                .stream()
                .allMatch(notification ->
                    notification.getRecipient()
                        .getId()
                        .equals(customer1.getId()))
        );
    }

    // ==========================================
    // TEST 4: EXCLUDE DELETED NOTIFICATIONS
    // ==========================================

    @Test
    void shouldExcludeDeletedNotifications() {

        createNotification(customer1);

        Notification deletedNotification =
            createNotification(customer1);

        deletedNotification.markAsDeleted();

        notificationRepository
            .saveAndFlush(deletedNotification);

        Page<Notification> result =
            notificationRepository
                .findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(

                    customer1.getId(),

                    PageRequest.of(0, 20));

        assertEquals(
            1,
            result.getTotalElements());

        assertFalse(
            result.getContent().get(0).isDeleted());
    }

    // ==========================================
    // TEST 5: SORT NOTIFICATIONS
    // ==========================================

    @Test
    void shouldSortNotificationsByCreatedAtAndId() {

        String key1 = UUID.randomUUID().toString();

        String key2 = UUID.randomUUID().toString();

        String key3 = UUID.randomUUID().toString();

        insertNotification(
            customer1.getId(),
            101L,
            key1,
            NOW.minusMinutes(10));

        insertNotification(
            customer1.getId(),
            102L,
            key2,
            NOW);

        insertNotification(
            customer1.getId(),
            103L,
            key3,
            NOW);

        Page<Notification> result =
            notificationRepository
                .findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(

                    customer1.getId(),

                    PageRequest.of(0, 20));

        List<Notification> notifications =
            result.getContent();

        assertEquals(
            3,
            notifications.size());

        assertEquals(
            key3,
            notifications.get(0)
                .getDeduplicationKey());

        assertEquals(
            key2,
            notifications.get(1)
                .getDeduplicationKey());

        assertEquals(
            key1,
            notifications.get(2)
                .getDeduplicationKey());
    }

    // ==========================================
    // TEST 6: PAGINATION
    // ==========================================

    @Test
    void shouldPaginateNotifications() {

        for (int i = 0; i < 5; i++) {

            createNotification(customer1);
        }

        Page<Notification> firstPage =
            notificationRepository
                .findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(

                    customer1.getId(),

                    PageRequest.of(0, 2));

        Page<Notification> secondPage =
            notificationRepository
                .findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(

                    customer1.getId(),

                    PageRequest.of(1, 2));

        Page<Notification> lastPage =
            notificationRepository
                .findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(

                    customer1.getId(),

                    PageRequest.of(2, 2));

        assertEquals(
            5,
            firstPage.getTotalElements());

        assertEquals(
            3,
            firstPage.getTotalPages());

        assertEquals(
            2,
            firstPage.getNumberOfElements());

        assertEquals(
            2,
            secondPage.getNumberOfElements());

        assertEquals(
            1,
            lastPage.getNumberOfElements());

        assertTrue(firstPage.isFirst());

        assertTrue(firstPage.hasNext());

        assertTrue(lastPage.isLast());

        assertFalse(lastPage.hasNext());

        assertNotEquals(

            firstPage.getContent().get(0).getId(),

            secondPage.getContent().get(0).getId());
    }

    // ==========================================
    // TEST 7: FIND UNREAD NOTIFICATIONS
    // ==========================================

    @Test
    void shouldFindOnlyUnreadNotifications() {

        Notification unread =
            createNotification(customer1);

        Notification read =
            createNotification(customer1);

        read.markAsRead();

        notificationRepository.saveAndFlush(read);

        Notification deleted =
            createNotification(customer1);

        deleted.markAsDeleted();

        notificationRepository.saveAndFlush(deleted);

        createNotification(customer2);

        Page<Notification> result =
            notificationRepository
                .findByRecipientIdAndDeletedFalseAndReadFalseOrderByCreatedAtDescIdDesc(

                    customer1.getId(),

                    PageRequest.of(0, 20));

        assertEquals(
            1,
            result.getTotalElements());

        assertEquals(

            unread.getId(),

            result.getContent().get(0).getId());
    }

    // ==========================================
    // TEST 8: COUNT UNREAD
    // ==========================================

    @Test
    void shouldCountOnlyUnreadAndActiveNotifications() {

        createNotification(customer1);

        createNotification(customer1);

        Notification read =
            createNotification(customer1);

        read.markAsRead();

        notificationRepository.saveAndFlush(read);

        Notification deleted =
            createNotification(customer1);

        deleted.markAsDeleted();

        notificationRepository.saveAndFlush(deleted);

        createNotification(customer2);

        long count =
            notificationRepository
                .countByRecipientIdAndDeletedFalseAndReadFalse(

                    customer1.getId());

        assertEquals(2, count);
    }

    // ==========================================
    // TEST 9: FIND OWN NOTIFICATION BY ID
    // ==========================================

    @Test
    void shouldFindOwnedNotificationById() {

        Notification notification =
            createNotification(customer1);

        Notification result =
            notificationRepository
                .findByIdAndRecipientIdAndDeletedFalse(

                    notification.getId(),

                    customer1.getId())

                .orElseThrow();

        assertEquals(

            notification.getId(),

            result.getId());
    }

    // ==========================================
    // TEST 10: OTHER USER ACCESS
    // ==========================================

    @Test
    void shouldNotFindOtherUsersNotification() {

        Notification notification =
            createNotification(customer1);

        assertTrue(

            notificationRepository
                .findByIdAndRecipientIdAndDeletedFalse(

                    notification.getId(),

                    customer2.getId())

                .isEmpty());
    }

    // ==========================================
    // TEST 11: DELETED NOTIFICATION ACCESS
    // ==========================================

    @Test
    void shouldNotFindDeletedNotification() {

        Notification notification =
            createNotification(customer1);

        notification.markAsDeleted();

        notificationRepository
            .saveAndFlush(notification);

        assertTrue(

            notificationRepository
                .findByIdAndRecipientIdAndDeletedFalse(

                    notification.getId(),

                    customer1.getId())

                .isEmpty());
    }

    // ==========================================
    // TEST 12: MARK AS READ
    // ==========================================

    @Test
    void shouldMarkNotificationAsRead() {

        Notification notification =
            createNotification(customer1);

        int updated =
            notificationRepository.markAsRead(

                notification.getId(),

                customer1.getId(),

                NOW);

        assertEquals(1, updated);

        Notification saved =
            reloadNotification(notification.getId());

        assertTrue(saved.isRead());

        assertEquals(
            NOW,
            saved.getReadAt());
    }

    // ==========================================
    // TEST 13: MARK AS READ IDEMPOTENCY
    // ==========================================

    @Test
    void shouldNotChangeReadAtWhenAlreadyRead() {

        Notification notification =
            createNotification(customer1);

        int firstUpdate =
            notificationRepository.markAsRead(

                notification.getId(),

                customer1.getId(),

                NOW);

        int secondUpdate =
            notificationRepository.markAsRead(

                notification.getId(),

                customer1.getId(),

                NOW.plusMinutes(10));

        assertEquals(1, firstUpdate);

        assertEquals(0, secondUpdate);

        Notification saved =
            reloadNotification(notification.getId());

        assertTrue(saved.isRead());

        assertEquals(
            NOW,
            saved.getReadAt());
    }

    // ==========================================
    // TEST 14: READ OTHER USER NOTIFICATION
    // ==========================================

    @Test
    void shouldNotMarkOtherUsersNotificationAsRead() {

        Notification notification =
            createNotification(customer1);

        int updated =
            notificationRepository.markAsRead(

                notification.getId(),

                customer2.getId(),

                NOW);

        assertEquals(0, updated);

        Notification saved =
            reloadNotification(notification.getId());

        assertFalse(saved.isRead());

        assertNull(saved.getReadAt());
    }

    // ==========================================
    // TEST 15: MARK ALL AS READ
    // ==========================================

    @Test
    void shouldMarkOnlyOwnedActiveNotificationsAsRead() {

        Notification first =
            createNotification(customer1);

        Notification second =
            createNotification(customer1);

        Notification alreadyRead =
            createNotification(customer1);

        alreadyRead.markAsRead();

        notificationRepository
            .saveAndFlush(alreadyRead);

        Notification deleted =
            createNotification(customer1);

        deleted.markAsDeleted();

        notificationRepository
            .saveAndFlush(deleted);

        Notification other =
            createNotification(customer2);

        int updated =
            notificationRepository.markAllAsRead(

                customer1.getId(),

                NOW);

        assertEquals(2, updated);

        assertTrue(
            reloadNotification(first.getId()).isRead());

        assertTrue(
            reloadNotification(second.getId()).isRead());

        assertFalse(
            reloadNotification(deleted.getId()).isRead());

        assertFalse(
            reloadNotification(other.getId()).isRead());

        assertEquals(

            0,

            notificationRepository
                .countByRecipientIdAndDeletedFalseAndReadFalse(

                    customer1.getId()));
    }

    // ==========================================
    // TEST 16: SOFT DELETE
    // ==========================================

    @Test
    void shouldSoftDeleteNotification() {

        Notification notification =
            createNotification(customer1);

        int updated =
            notificationRepository.softDelete(

                notification.getId(),

                customer1.getId(),

                NOW);

        assertEquals(1, updated);

        Notification saved =
            reloadNotification(notification.getId());

        assertTrue(saved.isDeleted());

        assertEquals(
            NOW,
            saved.getDeletedAt());

        assertTrue(

            notificationRepository
                .existsById(notification.getId()));

        assertTrue(

            notificationRepository
                .findByIdAndRecipientIdAndDeletedFalse(

                    notification.getId(),

                    customer1.getId())

                .isEmpty());
    }

    // ==========================================
    // TEST 17: DOUBLE DELETE
    // ==========================================

    @Test
    void shouldNotDeleteNotificationTwice() {

        Notification notification =
            createNotification(customer1);

        int firstDelete =
            notificationRepository.softDelete(

                notification.getId(),

                customer1.getId(),

                NOW);

        int secondDelete =
            notificationRepository.softDelete(

                notification.getId(),

                customer1.getId(),

                NOW.plusMinutes(10));

        assertEquals(1, firstDelete);

        assertEquals(0, secondDelete);

        Notification saved =
            reloadNotification(notification.getId());

        assertEquals(
            NOW,
            saved.getDeletedAt());
    }

    // ==========================================
    // TEST 18: DELETE OTHER USER NOTIFICATION
    // ==========================================

    @Test
    void shouldNotDeleteOtherUsersNotification() {

        Notification notification =
            createNotification(customer1);

        int updated =
            notificationRepository.softDelete(

                notification.getId(),

                customer2.getId(),

                NOW);

        assertEquals(0, updated);

        Notification saved =
            reloadNotification(notification.getId());

        assertFalse(saved.isDeleted());

        assertNull(saved.getDeletedAt());
    }

    // ==========================================
    // TEST 19: DEDUPLICATION KEY LOOKUP
    // ==========================================

    @Test
    void shouldFindNotificationByDeduplicationKey() {

        Notification notification =
            createNotification(customer1);

        String key =
            notification.getDeduplicationKey();

        assertTrue(

            notificationRepository
                .existsByDeduplicationKey(key));

        Notification result =
            notificationRepository
                .findByDeduplicationKey(key)
                .orElseThrow();

        assertEquals(

            notification.getId(),

            result.getId());

        assertFalse(

            notificationRepository
                .existsByDeduplicationKey(
                    UUID.randomUUID().toString()));
    }

    // ==========================================
    // TEST 20: NATIVE INSERT
    // ==========================================

    @Test
    void shouldInsertNotificationUsingNativeQuery() {

        String key =
            UUID.randomUUID().toString();

        int inserted =
            insertNotification(

                customer1.getId(),

                200L,

                key,

                NOW);

        assertEquals(1, inserted);

        Notification saved =
            notificationRepository
                .findByDeduplicationKey(key)
                .orElseThrow();

        assertEquals(

            NotificationType.APPOINTMENT_REMINDER,

            saved.getType());

        assertEquals(
            200L,
            saved.getReferenceId());

        assertEquals(
            NOW,
            saved.getCreatedAt());

        assertFalse(saved.isRead());

        assertFalse(saved.isDeleted());

        assertNull(saved.getReadAt());

        assertNull(saved.getDeletedAt());
    }

    // ==========================================
    // TEST 21: DUPLICATE INSERT
    // ==========================================

    @Test
    void shouldPreventDuplicateNotificationInsert() {

        String key =
            UUID.randomUUID().toString();

        int firstInsert =
            insertNotification(

                customer1.getId(),

                200L,

                key,

                NOW);

        int secondInsert =
            insertNotification(

                customer1.getId(),

                200L,

                key,

                NOW.plusMinutes(1));

        assertEquals(1, firstInsert);

        assertEquals(0, secondInsert);

        Long count =
            jdbcTemplate.queryForObject(

                """
                SELECT COUNT(*)
                FROM notifications
                WHERE deduplication_key = ?
                """,

                Long.class,

                key);

        assertEquals(1L, count);

        Notification saved =
            notificationRepository
                .findByDeduplicationKey(key)
                .orElseThrow();

        assertEquals(
            NOW,
            saved.getCreatedAt());
    }

    // ==========================================
    // TEST 22: DELETED NOTIFICATION DUPLICATE
    // ==========================================

    @Test
    void shouldNotRecreateDeletedNotification() {

        String key =
            UUID.randomUUID().toString();

        insertNotification(

            customer1.getId(),

            200L,

            key,

            NOW);

        Notification notification =
            notificationRepository
                .findByDeduplicationKey(key)
                .orElseThrow();

        notificationRepository.softDelete(

            notification.getId(),

            customer1.getId(),

            NOW.plusMinutes(1));

        int inserted =
            insertNotification(

                customer1.getId(),

                200L,

                key,

                NOW.plusMinutes(2));

        assertEquals(0, inserted);

        Notification saved =
            reloadNotification(notification.getId());

        assertTrue(saved.isDeleted());

        assertEquals(

            NOW.plusMinutes(1),

            saved.getDeletedAt());
    }

    // ==========================================
    // TEST 23: SAME EVENT DIFFERENT RECIPIENTS
    // ==========================================

    @Test
    void shouldAllowSameEventForDifferentRecipients() {

        String key1 =
            "APPOINTMENT:200:APPOINTMENT_REMINDER:USER:"
            + customer1.getId();

        String key2 =
            "APPOINTMENT:200:APPOINTMENT_REMINDER:USER:"
            + customer2.getId();

        int firstInsert =
            insertNotification(

                customer1.getId(),

                200L,

                key1,

                NOW);

        int secondInsert =
            insertNotification(

                customer2.getId(),

                200L,

                key2,

                NOW);

        assertEquals(1, firstInsert);

        assertEquals(1, secondInsert);

        assertTrue(

            notificationRepository
                .existsByDeduplicationKey(key1));

        assertTrue(

            notificationRepository
                .existsByDeduplicationKey(key2));
    }

    // ==========================================
    // TEST 24: INVALID REFERENCE
    // ==========================================

    @Test
    void shouldRejectInvalidReferenceCombination() {

        assertThrows(

            DataIntegrityViolationException.class,

            () -> notificationRepository
                .insertNotificationIfAbsent(

                    customer1.getId(),

                    NotificationType
                        .APPOINTMENT_REMINDER.name(),

                    "Test title",

                    "Test message",

                    NotificationReferenceType
                        .APPOINTMENT.name(),

                    null,

                    UUID.randomUUID().toString(),

                    NOW)
        );
    }

    // ==========================================
    // TEST 25: NEGATIVE REFERENCE ID
    // ==========================================

    @Test
    void shouldRejectNegativeReferenceId() {

        assertThrows(

            DataIntegrityViolationException.class,

            () -> insertNotification(

                customer1.getId(),

                -1L,

                UUID.randomUUID().toString(),

                NOW)
        );
    }

    // ==========================================
    // TEST 26: INVALID READ STATUS
    // ==========================================

    @Test
    void shouldRejectInconsistentReadStatus() {

        Notification notification =
            createNotification(customer1);

        assertThrows(

            DataIntegrityViolationException.class,

            () -> jdbcTemplate.update(

                """
                UPDATE notifications
                SET is_read = true,
                    read_at = NULL
                WHERE id = ?
                """,

                notification.getId())
        );
    }

    // ==========================================
    // TEST 27: INVALID DELETE STATUS
    // ==========================================

    @Test
    void shouldRejectInconsistentDeleteStatus() {

        Notification notification =
            createNotification(customer1);

        assertThrows(

            DataIntegrityViolationException.class,

            () -> jdbcTemplate.update(

                """
                UPDATE notifications
                SET deleted = true,
                    deleted_at = NULL
                WHERE id = ?
                """,

                notification.getId())
        );
    }
}