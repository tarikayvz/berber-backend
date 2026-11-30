package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import com.berberapp.dto.NotificationPageResponse;
import com.berberapp.dto.NotificationResponse;

import com.berberapp.entity.Notification;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.exception.ResourceNotFoundException;

import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.service.NotificationService;

@Transactional
class NotificationIntegrationTest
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
    private PasswordEncoder passwordEncoder;

    @Autowired
    private PlatformTransactionManager transactionManager;

    // ==========================================
    // TEST DATA
    // ==========================================

    private User customer1;

    private User customer2;

    private User owner;

    private User admin;

    private static final Long REFERENCE_ID = 100L;

    private static final String TITLE =
        "Randevunuz onaylandi";

    private static final String MESSAGE =
        "Randevunuz basariyla onaylandi.";

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        customer1 = createUser(
            "Test Customer 1",
            "CUSTOMER");

        customer2 = createUser(
            "Test Customer 2",
            "CUSTOMER");

        owner = createUser(
            "Test Owner",
            "BARBER_OWNER");

        admin = createUser(
            "Test Admin",
            "ADMIN");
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

        user.setPassword(
            passwordEncoder.encode(
                "TestPassword123!"));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE NOTIFICATION
    // ==========================================

    private boolean createNotification(
            User recipient,
            Long referenceId) {

        return notificationService.createNotification(

            recipient.getId(),

            NotificationType.APPOINTMENT_CONFIRMED,

            TITLE,

            MESSAGE,

            NotificationReferenceType.APPOINTMENT,

            referenceId);
    }

    // ==========================================
    // HELPER: CREATE AND RETURN NOTIFICATION
    // ==========================================

    private NotificationResponse createAndGetNotification(
            User recipient,
            Long referenceId) {

        assertTrue(
            createNotification(
                recipient,
                referenceId));

        String key =
            "APPOINTMENT:"
            + referenceId
            + ":APPOINTMENT_CONFIRMED:USER:"
            + recipient.getId();

        Notification notification =
            notificationRepository
                .findByDeduplicationKey(key)
                .orElseThrow();

        return notificationService.getNotificationById(
            notification.getId(),
            recipient.getEmail());
    }

    // ==========================================
    // HELPER: CREATE SYSTEM ANNOUNCEMENT
    // ==========================================

    private boolean createSystemAnnouncement(
            User recipient) {

        return notificationService.createNotification(

            recipient.getId(),

            NotificationType.SYSTEM_ANNOUNCEMENT,

            "Sistem duyurusu",

            "Bakim calismasi yapilacaktir.",

            null,

            null);
    }

    // ==========================================
    // TEST 1: CREATE NOTIFICATION
    // ==========================================

    @Test
    void shouldCreateNotificationSuccessfully() {

        boolean result =
            createNotification(
                customer1,
                REFERENCE_ID);

        assertTrue(result);

        assertEquals(

            1L,

            notificationService
                .getNotifications(
                    customer1.getEmail(),
                    0,
                    20)
                .getTotalElements());
    }

    // ==========================================
    // TEST 2: NOTIFICATION CONTENT
    // ==========================================

    @Test
    void shouldPersistNotificationContentCorrectly() {

        NotificationResponse response =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        Notification saved =
            notificationRepository
                .findById(response.getId())
                .orElseThrow();

        assertNotNull(saved.getId());

        assertEquals(
            customer1.getId(),
            saved.getRecipient().getId());

        assertEquals(
            NotificationType.APPOINTMENT_CONFIRMED,
            saved.getType());

        assertEquals(
            TITLE,
            saved.getTitle());

        assertEquals(
            MESSAGE,
            saved.getMessage());

        assertEquals(
            NotificationReferenceType.APPOINTMENT,
            saved.getReferenceType());

        assertEquals(
            REFERENCE_ID,
            saved.getReferenceId());

        assertFalse(saved.isRead());

        assertNull(saved.getReadAt());

        assertFalse(saved.isDeleted());

        assertNull(saved.getDeletedAt());

        assertNotNull(saved.getCreatedAt());

        assertNotNull(saved.getDeduplicationKey());
    }

    // ==========================================
    // TEST 3: DUPLICATE PROTECTION
    // ==========================================

    @Test
    void shouldPreventDuplicateNotification() {

        assertTrue(
            createNotification(
                customer1,
                REFERENCE_ID));

        assertFalse(
            createNotification(
                customer1,
                REFERENCE_ID));

        NotificationPageResponse response =
            notificationService.getNotifications(
                customer1.getEmail(),
                0,
                20);

        assertEquals(
            1L,
            response.getTotalElements());
    }

    // ==========================================
    // TEST 4: DIFFERENT RECIPIENTS
    // ==========================================

    @Test
    void shouldAllowSameNotificationForDifferentRecipients() {

        assertTrue(
            createNotification(
                customer1,
                REFERENCE_ID));

        assertTrue(
            createNotification(
                customer2,
                REFERENCE_ID));

        assertEquals(

            1L,

            notificationService
                .getUnreadCount(customer1.getEmail())
                .getUnreadCount());

        assertEquals(

            1L,

            notificationService
                .getUnreadCount(customer2.getEmail())
                .getUnreadCount());
    }

    // ==========================================
    // TEST 5: DIFFERENT NOTIFICATION TYPES
    // ==========================================

    @Test
    void shouldAllowDifferentTypesForSameReference() {

        assertTrue(
            createNotification(
                customer1,
                REFERENCE_ID));

        boolean result =
            notificationService.createNotification(

                customer1.getId(),

                NotificationType.APPOINTMENT_COMPLETED,

                "Randevunuz tamamlandi",

                "Isleminiz tamamlanmistir.",

                NotificationReferenceType.APPOINTMENT,

                REFERENCE_ID);

        assertTrue(result);

        assertEquals(

            2L,

            notificationService
                .getNotifications(
                    customer1.getEmail(),
                    0,
                    20)
                .getTotalElements());
    }

    // ==========================================
    // TEST 6: SYSTEM ANNOUNCEMENT
    // ==========================================

    @Test
    void shouldCreateSystemAnnouncement() {

        assertTrue(
            createSystemAnnouncement(admin));

        NotificationPageResponse response =
            notificationService.getNotifications(
                admin.getEmail(),
                0,
                20);

        assertEquals(
            1L,
            response.getTotalElements());

        NotificationResponse notification =
            response.getContent().get(0);

        assertEquals(
            NotificationType.SYSTEM_ANNOUNCEMENT,
            notification.getType());

        assertNull(
            notification.getReferenceType());

        assertNull(
            notification.getReferenceId());
    }

    // ==========================================
    // TEST 7: MULTIPLE SYSTEM ANNOUNCEMENTS
    // ==========================================

    @Test
    void shouldAllowMultipleSystemAnnouncements() {

        assertTrue(
            createSystemAnnouncement(owner));

        assertTrue(
            createSystemAnnouncement(owner));

        NotificationPageResponse response =
            notificationService.getNotifications(
                owner.getEmail(),
                0,
                20);

        assertEquals(
            2L,
            response.getTotalElements());

        Long firstId =
            response.getContent().get(0).getId();

        Long secondId =
            response.getContent().get(1).getId();

        Notification first =
            notificationRepository
                .findById(firstId)
                .orElseThrow();

        Notification second =
            notificationRepository
                .findById(secondId)
                .orElseThrow();

        assertNotEquals(

            first.getDeduplicationKey(),

            second.getDeduplicationKey());
    }

    // ==========================================
    // TEST 8: RECIPIENT ISOLATION
    // ==========================================

    @Test
    void shouldReturnOnlyCurrentUsersNotifications() {

        createNotification(customer1, 101L);

        createNotification(customer1, 102L);

        createNotification(customer2, 103L);

        createSystemAnnouncement(owner);

        createSystemAnnouncement(admin);

        NotificationPageResponse response =
            notificationService.getNotifications(
                customer1.getEmail(),
                0,
                20);

        assertEquals(
            2L,
            response.getTotalElements());

        assertEquals(
            2,
            response.getContent().size());

        for (NotificationResponse item :
                response.getContent()) {

            Notification saved =
                notificationRepository
                    .findById(item.getId())
                    .orElseThrow();

            assertEquals(

                customer1.getId(),

                saved.getRecipient().getId());
        }
    }

    // ==========================================
    // TEST 9: NOTIFICATION ORDER
    // ==========================================

    @Test
    void shouldReturnNotificationsNewestFirst() {

        LocalDateTime fixedTime =
            LocalDateTime.of(
                2030, 1, 15, 14, 0);

        Long recipientId =
            customer1.getId();

        assertEquals(

            1,

            notificationRepository
                .insertNotificationIfAbsent(

                    recipientId,

                    "APPOINTMENT_CONFIRMED",

                    TITLE,

                    MESSAGE,

                    "APPOINTMENT",

                    101L,

                    UUID.randomUUID().toString(),

                    fixedTime.minusMinutes(10)));

        assertEquals(

            1,

            notificationRepository
                .insertNotificationIfAbsent(

                    recipientId,

                    "APPOINTMENT_CONFIRMED",

                    TITLE,

                    MESSAGE,

                    "APPOINTMENT",

                    102L,

                    UUID.randomUUID().toString(),

                    fixedTime.minusMinutes(5)));

        assertEquals(

            1,

            notificationRepository
                .insertNotificationIfAbsent(

                    recipientId,

                    "APPOINTMENT_CONFIRMED",

                    TITLE,

                    MESSAGE,

                    "APPOINTMENT",

                    103L,

                    UUID.randomUUID().toString(),

                    fixedTime));

        NotificationPageResponse response =
            notificationService.getNotifications(
                customer1.getEmail(),
                0,
                20);

        List<NotificationResponse> content =
            response.getContent();

        assertEquals(3, content.size());

        assertEquals(
            103L,
            content.get(0).getReferenceId());

        assertEquals(
            102L,
            content.get(1).getReferenceId());

        assertEquals(
            101L,
            content.get(2).getReferenceId());
    }

    // ==========================================
    // TEST 10: PAGINATION
    // ==========================================

    @Test
    void shouldPaginateNotificationsCorrectly() {

        for (long i = 1; i <= 5; i++) {

            assertTrue(
                createNotification(
                    customer1,
                    i));
        }

        NotificationPageResponse firstPage =
            notificationService.getNotifications(
                customer1.getEmail(),
                0,
                2);

        NotificationPageResponse secondPage =
            notificationService.getNotifications(
                customer1.getEmail(),
                1,
                2);

        NotificationPageResponse thirdPage =
            notificationService.getNotifications(
                customer1.getEmail(),
                2,
                2);

        assertEquals(
            5L,
            firstPage.getTotalElements());

        assertEquals(
            3,
            firstPage.getTotalPages());

        assertEquals(
            2,
            firstPage.getContent().size());

        assertEquals(
            2,
            secondPage.getContent().size());

        assertEquals(
            1,
            thirdPage.getContent().size());

        assertTrue(firstPage.isFirst());

        assertFalse(firstPage.isLast());

        assertTrue(firstPage.isHasNext());

        assertFalse(firstPage.isHasPrevious());

        assertTrue(thirdPage.isLast());

        assertFalse(thirdPage.isHasNext());

        assertTrue(thirdPage.isHasPrevious());

        List<Long> firstPageIds =
            firstPage.getContent()
                .stream()
                .map(NotificationResponse::getId)
                .toList();

        List<Long> secondPageIds =
            secondPage.getContent()
                .stream()
                .map(NotificationResponse::getId)
                .toList();

        assertTrue(

            firstPageIds.stream()
                .noneMatch(secondPageIds::contains));
    }

    // ==========================================
    // TEST 11: EMPTY NOTIFICATION LIST
    // ==========================================

    @Test
    void shouldReturnEmptyNotificationPage() {

        NotificationPageResponse response =
            notificationService.getNotifications(
                customer1.getEmail(),
                0,
                20);

        assertTrue(response.isEmpty());

        assertTrue(response.getContent().isEmpty());

        assertEquals(
            0L,
            response.getTotalElements());

        assertEquals(
            0,
            response.getTotalPages());
    }

    // ==========================================
    // TEST 12: UNREAD COUNT
    // ==========================================

    @Test
    void shouldReturnCorrectUnreadCount() {

        createNotification(customer1, 101L);

        createNotification(customer1, 102L);

        createNotification(customer1, 103L);

        createNotification(customer2, 104L);

        long unreadCount =
            notificationService
                .getUnreadCount(customer1.getEmail())
                .getUnreadCount();

        assertEquals(
            3L,
            unreadCount);
    }

    // ==========================================
    // TEST 13: UNREAD NOTIFICATION LIST
    // ==========================================

    @Test
    void shouldReturnOnlyUnreadNotifications() {

        NotificationResponse first =
            createAndGetNotification(
                customer1,
                101L);

        createNotification(customer1, 102L);

        createNotification(customer1, 103L);

        notificationService.markAsRead(
            first.getId(),
            customer1.getEmail());

        NotificationPageResponse response =
            notificationService.getUnreadNotifications(
                customer1.getEmail(),
                0,
                20);

        assertEquals(
            2L,
            response.getTotalElements());

        assertTrue(

            response.getContent()
                .stream()
                .noneMatch(NotificationResponse::isRead));

        assertTrue(

            response.getContent()
                .stream()
                .noneMatch(item ->
                    item.getId().equals(first.getId())));
    }

    // ==========================================
    // TEST 14: NOTIFICATION DETAIL
    // ==========================================

    @Test
    void shouldReturnOwnedNotificationDetail() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        NotificationResponse response =
            notificationService.getNotificationById(
                created.getId(),
                customer1.getEmail());

        assertEquals(
            created.getId(),
            response.getId());

        assertEquals(
            TITLE,
            response.getTitle());

        assertEquals(
            MESSAGE,
            response.getMessage());

        assertEquals(
            REFERENCE_ID,
            response.getReferenceId());
    }

    // ==========================================
    // TEST 15: OTHER USER DETAIL ACCESS
    // ==========================================

    @Test
    void shouldRejectOtherUsersNotificationDetail() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> notificationService
                    .getNotificationById(

                        created.getId(),

                        customer2.getEmail()));

        assertEquals(

            "NOTIFICATION_NOT_FOUND",

            exception.getCode());
    }

    // ==========================================
    // TEST 16: MARK AS READ
    // ==========================================

    @Test
    void shouldMarkNotificationAsRead() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        assertFalse(created.isRead());

        NotificationResponse response =
            notificationService.markAsRead(
                created.getId(),
                customer1.getEmail());

        assertTrue(response.isRead());

        assertNotNull(response.getReadAt());

        Notification saved =
            notificationRepository
                .findById(created.getId())
                .orElseThrow();

        assertTrue(saved.isRead());

        assertNotNull(saved.getReadAt());

        assertEquals(

            0L,

            notificationService
                .getUnreadCount(customer1.getEmail())
                .getUnreadCount());
    }

    // ==========================================
    // TEST 17: IDEMPOTENT MARK AS READ
    // ==========================================

    @Test
    void shouldPreserveOriginalReadTimestamp() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        NotificationResponse firstRead =
            notificationService.markAsRead(
                created.getId(),
                customer1.getEmail());

        NotificationResponse secondRead =
            notificationService.markAsRead(
                created.getId(),
                customer1.getEmail());

        assertTrue(firstRead.isRead());

        assertTrue(secondRead.isRead());

        assertNotNull(firstRead.getReadAt());

        assertEquals(

            firstRead.getReadAt(),

            secondRead.getReadAt());
    }

    // ==========================================
    // TEST 18: MARK ALL AS READ
    // ==========================================

    @Test
    void shouldMarkAllOwnedNotificationsAsRead() {

        createNotification(customer1, 101L);

        createNotification(customer1, 102L);

        createNotification(customer1, 103L);

        createNotification(customer2, 104L);

        int updatedCount =
            notificationService.markAllAsRead(
                customer1.getEmail());

        assertEquals(
            3,
            updatedCount);

        assertEquals(

            0L,

            notificationService
                .getUnreadCount(customer1.getEmail())
                .getUnreadCount());

        assertEquals(

            1L,

            notificationService
                .getUnreadCount(customer2.getEmail())
                .getUnreadCount());

        NotificationPageResponse response =
            notificationService.getNotifications(
                customer1.getEmail(),
                0,
                20);

        assertTrue(

            response.getContent()
                .stream()
                .allMatch(NotificationResponse::isRead));

        assertEquals(

            0,

            notificationService.markAllAsRead(
                customer1.getEmail()));
    }

    // ==========================================
    // TEST 19: OTHER USER MARK AS READ
    // ==========================================

    @Test
    void shouldRejectReadingOtherUsersNotification() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> notificationService.markAsRead(

                    created.getId(),

                    customer2.getEmail()));

        assertEquals(

            "NOTIFICATION_NOT_FOUND",

            exception.getCode());

        Notification saved =
            notificationRepository
                .findById(created.getId())
                .orElseThrow();

        assertFalse(saved.isRead());

        assertNull(saved.getReadAt());
    }

    // ==========================================
    // TEST 20: SOFT DELETE
    // ==========================================

    @Test
    void shouldSoftDeleteNotification() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        notificationService.deleteNotification(
            created.getId(),
            customer1.getEmail());

        Notification saved =
            notificationRepository
                .findById(created.getId())
                .orElseThrow();

        assertTrue(saved.isDeleted());

        assertNotNull(saved.getDeletedAt());

        assertNotNull(saved.getDeduplicationKey());

        assertTrue(

            notificationRepository.existsById(
                created.getId()));
    }

    // ==========================================
    // TEST 21: DELETED NOTIFICATIONS
    // ==========================================

    @Test
    void shouldExcludeDeletedNotificationsFromLists() {

        NotificationResponse first =
            createAndGetNotification(
                customer1,
                101L);

        createNotification(customer1, 102L);

        createNotification(customer1, 103L);

        notificationService.deleteNotification(
            first.getId(),
            customer1.getEmail());

        NotificationPageResponse all =
            notificationService.getNotifications(
                customer1.getEmail(),
                0,
                20);

        NotificationPageResponse unread =
            notificationService.getUnreadNotifications(
                customer1.getEmail(),
                0,
                20);

        assertEquals(
            2L,
            all.getTotalElements());

        assertEquals(
            2L,
            unread.getTotalElements());

        assertEquals(

            2L,

            notificationService
                .getUnreadCount(customer1.getEmail())
                .getUnreadCount());

        assertTrue(

            all.getContent()
                .stream()
                .noneMatch(item ->
                    item.getId().equals(first.getId())));
    }

    // ==========================================
    // TEST 22: DELETED NOTIFICATION DETAIL
    // ==========================================

    @Test
    void shouldRejectAccessToDeletedNotification() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        notificationService.deleteNotification(
            created.getId(),
            customer1.getEmail());

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> notificationService
                    .getNotificationById(

                        created.getId(),

                        customer1.getEmail()));

        assertEquals(

            "NOTIFICATION_NOT_FOUND",

            exception.getCode());
    }

    // ==========================================
    // TEST 23: DUPLICATE AFTER SOFT DELETE
    // ==========================================

    @Test
    void shouldPreventDuplicateAfterSoftDelete() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        notificationService.deleteNotification(
            created.getId(),
            customer1.getEmail());

        boolean result =
            createNotification(
                customer1,
                REFERENCE_ID);

        assertFalse(result);

        assertEquals(

            0L,

            notificationService
                .getNotifications(
                    customer1.getEmail(),
                    0,
                    20)
                .getTotalElements());

        Notification saved =
            notificationRepository
                .findById(created.getId())
                .orElseThrow();

        assertTrue(saved.isDeleted());
    }

    // ==========================================
    // TEST 24: OTHER USER DELETE
    // ==========================================

    @Test
    void shouldRejectDeletingOtherUsersNotification() {

        NotificationResponse created =
            createAndGetNotification(
                customer1,
                REFERENCE_ID);

        ResourceNotFoundException exception =
            assertThrows(

                ResourceNotFoundException.class,

                () -> notificationService
                    .deleteNotification(

                        created.getId(),

                        customer2.getEmail()));

        assertEquals(

            "NOTIFICATION_NOT_FOUND",

            exception.getCode());

        Notification saved =
            notificationRepository
                .findById(created.getId())
                .orElseThrow();

        assertFalse(saved.isDeleted());

        assertNull(saved.getDeletedAt());
    }

    // ==========================================
    // TEST 25: TRANSACTION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackNotificationWhenTransactionFails() {

        TransactionTemplate transactionTemplate =
            new TransactionTemplate(
                transactionManager);

        transactionTemplate.setPropagationBehavior(

            TransactionDefinition
                .PROPAGATION_REQUIRES_NEW);

        String email =
            UUID.randomUUID() + "@example.com";

        // Bagimsiz transaction ile kullanici olustur.

        Long recipientId =
            transactionTemplate.execute(status -> {

                User user = new User();

                user.setName("Rollback Test User");

                user.setEmail(email);

                user.setPassword(
                    passwordEncoder.encode(
                        "TestPassword123!"));

                user.setPhone("05551234567");

                user.setRole("CUSTOMER");

                return userRepository
                    .saveAndFlush(user)
                    .getId();
            });

        assertNotNull(recipientId);

        String deduplicationKey =
            "APPOINTMENT:"
            + REFERENCE_ID
            + ":APPOINTMENT_CONFIRMED:USER:"
            + recipientId;

        try {

            // Bildirim olustur ve transaction'i
            // bilerek basarisiz hale getir.

            assertThrows(

                IllegalStateException.class,

                () -> transactionTemplate
                    .executeWithoutResult(status -> {

                        boolean created =
                            notificationService
                                .createNotification(

                                    recipientId,

                                    NotificationType
                                        .APPOINTMENT_CONFIRMED,

                                    TITLE,

                                    MESSAGE,

                                    NotificationReferenceType
                                        .APPOINTMENT,

                                    REFERENCE_ID);

                        assertTrue(created);

                        assertTrue(

                            notificationRepository
                                .existsByDeduplicationKey(
                                    deduplicationKey));

                        throw new IllegalStateException(
                            "Intentional rollback");
                    }));

            // Yeni transaction ile rollback sonucunu
            // veritabanindan kontrol et.

            Boolean exists =
                transactionTemplate.execute(status ->

                    notificationRepository
                        .existsByDeduplicationKey(
                            deduplicationKey));

            assertEquals(
                Boolean.FALSE,
                exists);

        } finally {

            // Bagimsiz transaction ile olusturulan
            // test verilerini temizle.

            transactionTemplate.executeWithoutResult(
                status -> {

                    notificationRepository
                        .findByDeduplicationKey(
                            deduplicationKey)
                        .ifPresent(
                            notificationRepository::delete);

                    notificationRepository.flush();

                    userRepository.deleteById(
                        recipientId);

                    userRepository.flush();
                });
        }
    }
}