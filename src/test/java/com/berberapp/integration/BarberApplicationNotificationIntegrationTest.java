package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.context.transaction.TestTransaction;

import com.berberapp.dto.BarberApplicationRequest;
import com.berberapp.dto.NotificationResponse;

import com.berberapp.entity.BarberApplication;
import com.berberapp.entity.User;

import com.berberapp.enums.ApplicationStatus;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.ConflictException;

import com.berberapp.repository.BarberApplicationRepository;
import com.berberapp.repository.BarberShopRepository;
import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.service.BarberApplicationService;
import com.berberapp.service.BarberApplicationNotificationService;
import com.berberapp.service.NotificationService;

@Transactional
class BarberApplicationNotificationIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private BarberApplicationService applicationService;

    @Autowired
    private BarberApplicationNotificationService
        applicationNotificationService;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private BarberApplicationRepository applicationRepository;

    @Autowired
    private BarberShopRepository barberShopRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String SHOP_NAME =
        "Test Premium Barber";

    private static final String REJECTION_REASON =
        "Basvuru sartlari karsilanmadi.";

    // ==========================================
    // TEST USERS
    // ==========================================

    private User customer;

    private User otherCustomer;

    private User owner;

    private User admin1;

    private User admin2;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        customer = createUser(
            "Test Applicant",
            "CUSTOMER");

        otherCustomer = createUser(
            "Other Customer",
            "CUSTOMER");

        owner = createUser(
            "Test Owner",
            "BARBER_OWNER");

        admin1 = createUser(
            "Test Admin 1",
            "ADMIN");

        admin2 = createUser(
            "Test Admin 2",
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
    // HELPER: CREATE REQUEST
    // ==========================================

    private BarberApplicationRequest createRequest() {

        BarberApplicationRequest request =
            new BarberApplicationRequest();

        request.setShopName(SHOP_NAME);

        request.setCity("Samsun");

        request.setDistrict("Atakum");

        request.setAddress(
            "Test Mahallesi No 10");

        request.setPhone("05551234567");

        request.setDescription(
            "Test berber isletmesi.");

        return request;
    }

    // ==========================================
    // HELPER: CREATE APPLICATION
    // ==========================================

    private BarberApplication createApplication() {

        return applicationService.createApplication(
            createRequest(),
            customer.getEmail());
    }

    // ==========================================
    // HELPER: GET NOTIFICATIONS
    // ==========================================

    private List<NotificationResponse> getNotifications(
            User recipient) {

        return notificationService
            .getNotifications(
                recipient.getEmail(),
                0,
                100)
            .getContent();
    }

    // ==========================================
    // HELPER: COUNT NOTIFICATIONS
    // ==========================================

    private long countNotifications(
            User recipient,
            NotificationType type,
            Long applicationId) {

        return getNotifications(recipient)
            .stream()
            .filter(item ->
                item.getType() == type)
            .filter(item ->
                applicationId.equals(
                    item.getReferenceId()))
            .count();
    }

    // ==========================================
    // HELPER: ASSERT NOTIFICATION
    // ==========================================

    private NotificationResponse assertNotification(
            User recipient,
            NotificationType type,
            Long applicationId) {

        List<NotificationResponse> matching =
            getNotifications(recipient)
                .stream()
                .filter(item ->
                    item.getType() == type)
                .filter(item ->
                    applicationId.equals(
                        item.getReferenceId()))
                .toList();

        assertEquals(
            1,
            matching.size(),
            "Expected exactly one notification");

        NotificationResponse response =
            matching.get(0);

        assertEquals(
            NotificationReferenceType
                .BARBER_APPLICATION,
            response.getReferenceType());

        assertEquals(
            applicationId,
            response.getReferenceId());

        assertNotNull(response.getTitle());

        assertFalse(response.getTitle().isBlank());

        assertNotNull(response.getMessage());

        assertFalse(response.getMessage().isBlank());

        return response;
    }

    // ==========================================
    // HELPER: DEDUPLICATION KEY
    // ==========================================

    private String createDeduplicationKey(
            Long applicationId,
            NotificationType type,
            Long recipientId) {

        return "BARBER_APPLICATION:"
            + applicationId
            + ":"
            + type.name()
            + ":USER:"
            + recipientId;
    }

    // ==========================================
    // TEST 1: APPLICATION CREATED
    // ==========================================

    @Test
    void shouldNotifyAdminWhenApplicationCreated() {

        BarberApplication application =
            createApplication();

        assertEquals(
            ApplicationStatus.PENDING,
            application.getStatus());

        assertNotification(
            admin1,
            NotificationType.BARBER_APPLICATION_CREATED,
            application.getId());
    }

    // ==========================================
    // TEST 2: MULTIPLE ADMINS
    // ==========================================

    @Test
    void shouldNotifyAllAdminsWhenApplicationCreated() {

        BarberApplication application =
            createApplication();

        assertNotification(
            admin1,
            NotificationType.BARBER_APPLICATION_CREATED,
            application.getId());

        assertNotification(
            admin2,
            NotificationType.BARBER_APPLICATION_CREATED,
            application.getId());

        for (User admin :
                userRepository.findByRole("ADMIN")) {

            assertNotification(
                admin,
                NotificationType.BARBER_APPLICATION_CREATED,
                application.getId());
        }
    }

    // ==========================================
    // TEST 3: APPLICANT ISOLATION
    // ==========================================

    @Test
    void shouldNotNotifyApplicantWhenApplicationCreated() {

        BarberApplication application =
            createApplication();

        assertEquals(
            0L,
            countNotifications(
                customer,
                NotificationType.BARBER_APPLICATION_CREATED,
                application.getId()));

        assertTrue(
            getNotifications(customer).isEmpty());
    }

    // ==========================================
    // TEST 4: OTHER CUSTOMERS
    // ==========================================

    @Test
    void shouldNotNotifyOtherCustomers() {

        createApplication();

        assertTrue(
            getNotifications(otherCustomer).isEmpty());
    }

    // ==========================================
    // TEST 5: BARBER OWNERS
    // ==========================================

    @Test
    void shouldNotNotifyBarberOwnersWhenApplicationCreated() {

        createApplication();

        assertTrue(
            getNotifications(owner).isEmpty());
    }

    // ==========================================
    // TEST 6: APPLICATION APPROVED
    // ==========================================

    @Test
    void shouldNotifyApplicantWhenApplicationApproved() {

        BarberApplication application =
            createApplication();

        BarberApplication approved =
            applicationService.approveApplication(
                application.getId());

        assertEquals(
            ApplicationStatus.APPROVED,
            approved.getStatus());

        assertNotification(
            customer,
            NotificationType.BARBER_APPLICATION_APPROVED,
            application.getId());
    }

    // ==========================================
    // TEST 7: APPLICATION REJECTED
    // ==========================================

    @Test
    void shouldNotifyApplicantWhenApplicationRejected() {

        BarberApplication application =
            createApplication();

        BarberApplication rejected =
            applicationService.rejectApplication(
                application.getId(),
                REJECTION_REASON);

        assertEquals(
            ApplicationStatus.REJECTED,
            rejected.getStatus());

        assertNotification(
            customer,
            NotificationType.BARBER_APPLICATION_REJECTED,
            application.getId());
    }

    // ==========================================
    // TEST 8: APPROVED USER ROLE
    // ==========================================

    @Test
    void shouldPromoteApplicantAndCreateNotification() {

        BarberApplication application =
            createApplication();

        applicationService.approveApplication(
            application.getId());

        User updatedUser =
            userRepository
                .findById(customer.getId())
                .orElseThrow();

        assertEquals(
            "BARBER_OWNER",
            updatedUser.getRole());

        assertEquals(
            1,
            barberShopRepository
                .findByOwnerId(customer.getId())
                .size());

        assertNotification(
            customer,
            NotificationType.BARBER_APPLICATION_APPROVED,
            application.getId());
    }

    // ==========================================
    // TEST 9: REJECTED USER ROLE
    // ==========================================

    @Test
    void shouldPreserveCustomerRoleWhenRejected() {

        BarberApplication application =
            createApplication();

        applicationService.rejectApplication(
            application.getId(),
            REJECTION_REASON);

        User updatedUser =
            userRepository
                .findById(customer.getId())
                .orElseThrow();

        assertEquals(
            "CUSTOMER",
            updatedUser.getRole());

        assertTrue(
            barberShopRepository
                .findByOwnerId(customer.getId())
                .isEmpty());

        assertNotification(
            customer,
            NotificationType.BARBER_APPLICATION_REJECTED,
            application.getId());
    }

    // ==========================================
    // TEST 10: REFERENCE TYPE
    // ==========================================

    @Test
    void shouldUseBarberApplicationReferenceType() {

        BarberApplication application =
            createApplication();

        NotificationResponse response =
            assertNotification(
                admin1,
                NotificationType.BARBER_APPLICATION_CREATED,
                application.getId());

        assertEquals(
            NotificationReferenceType.BARBER_APPLICATION,
            response.getReferenceType());
    }

    // ==========================================
    // TEST 11: REFERENCE ID
    // ==========================================

    @Test
    void shouldUseCorrectApplicationReferenceId() {

        BarberApplication application =
            createApplication();

        NotificationResponse response =
            assertNotification(
                admin1,
                NotificationType.BARBER_APPLICATION_CREATED,
                application.getId());

        assertEquals(
            application.getId(),
            response.getReferenceId());
    }

    // ==========================================
    // TEST 12: NOTIFICATION CONTENT
    // ==========================================

    @Test
    void shouldCreateMeaningfulNotificationContent() {

        BarberApplication application =
            createApplication();

        NotificationResponse response =
            assertNotification(
                admin1,
                NotificationType.BARBER_APPLICATION_CREATED,
                application.getId());

        assertFalse(
            response.getTitle().isBlank());

        assertFalse(
            response.getMessage().isBlank());

        assertTrue(
            response.getMessage().contains(SHOP_NAME));

        assertNotNull(response.getCreatedAt());
    }

    // ==========================================
    // TEST 13: DEFAULT UNREAD STATUS
    // ==========================================

    @Test
    void shouldCreateApplicationNotificationAsUnread() {

        BarberApplication application =
            createApplication();

        NotificationResponse response =
            assertNotification(
                admin1,
                NotificationType.BARBER_APPLICATION_CREATED,
                application.getId());

        assertFalse(response.isRead());

        assertNull(response.getReadAt());

        assertEquals(
            1L,
            notificationService
                .getUnreadCount(admin1.getEmail())
                .getUnreadCount());
    }

    // ==========================================
    // TEST 14: DUPLICATE CREATED NOTIFICATION
    // ==========================================

    @Test
    void shouldPreventDuplicateCreatedNotifications() {

        BarberApplication application =
            createApplication();

        applicationNotificationService
            .notifyApplicationCreated(application);

        applicationNotificationService
            .notifyApplicationCreated(application);

        assertEquals(
            1L,
            countNotifications(
                admin1,
                NotificationType.BARBER_APPLICATION_CREATED,
                application.getId()));

        assertEquals(
            1L,
            countNotifications(
                admin2,
                NotificationType.BARBER_APPLICATION_CREATED,
                application.getId()));
    }

    // ==========================================
    // TEST 15: DUPLICATE APPROVED NOTIFICATION
    // ==========================================

    @Test
    void shouldPreventDuplicateApprovedNotifications() {

        BarberApplication application =
            createApplication();

        BarberApplication approved =
            applicationService.approveApplication(
                application.getId());

        applicationNotificationService
            .notifyApplicationApproved(approved);

        applicationNotificationService
            .notifyApplicationApproved(approved);

        assertEquals(
            1L,
            countNotifications(
                customer,
                NotificationType.BARBER_APPLICATION_APPROVED,
                application.getId()));
    }

    // ==========================================
    // TEST 16: DUPLICATE REJECTED NOTIFICATION
    // ==========================================

    @Test
    void shouldPreventDuplicateRejectedNotifications() {

        BarberApplication application =
            createApplication();

        BarberApplication rejected =
            applicationService.rejectApplication(
                application.getId(),
                REJECTION_REASON);

        applicationNotificationService
            .notifyApplicationRejected(rejected);

        applicationNotificationService
            .notifyApplicationRejected(rejected);

        assertEquals(
            1L,
            countNotifications(
                customer,
                NotificationType.BARBER_APPLICATION_REJECTED,
                application.getId()));
    }

    // ==========================================
    // TEST 17: DUPLICATE PENDING APPLICATION
    // ==========================================

    @Test
    void shouldNotNotifyForDuplicatePendingApplication() {

        BarberApplication application =
            createApplication();

        ConflictException exception =
            assertThrows(
                ConflictException.class,
                this::createApplication);

        assertEquals(
            "APPLICATION_ALREADY_PENDING",
            exception.getCode());

        assertEquals(
            1,
            getNotifications(admin1).size());

        assertEquals(
            1,
            getNotifications(admin2).size());

        assertNotification(
            admin1,
            NotificationType.BARBER_APPLICATION_CREATED,
            application.getId());
    }

    // ==========================================
    // TEST 18: REPEATED APPROVAL
    // ==========================================

    @Test
    void shouldNotNotifyWhenApprovedApplicationApprovedAgain() {

        BarberApplication application =
            createApplication();

        applicationService.approveApplication(
            application.getId());

        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> applicationService.approveApplication(
                    application.getId()));

        assertEquals(
            "APPLICATION_ALREADY_REVIEWED",
            exception.getCode());

        assertEquals(
            1L,
            countNotifications(
                customer,
                NotificationType.BARBER_APPLICATION_APPROVED,
                application.getId()));

        assertEquals(
            1,
            barberShopRepository
                .findByOwnerId(customer.getId())
                .size());
    }

    // ==========================================
    // TEST 19: REPEATED REJECTION
    // ==========================================

    @Test
    void shouldNotNotifyWhenRejectedApplicationRejectedAgain() {

        BarberApplication application =
            createApplication();

        applicationService.rejectApplication(
            application.getId(),
            REJECTION_REASON);

        ConflictException exception =
            assertThrows(
                ConflictException.class,
                () -> applicationService.rejectApplication(
                    application.getId(),
                    REJECTION_REASON));

        assertEquals(
            "APPLICATION_ALREADY_REVIEWED",
            exception.getCode());

        assertEquals(
            1L,
            countNotifications(
                customer,
                NotificationType.BARBER_APPLICATION_REJECTED,
                application.getId()));
    }

    // ==========================================
    // TEST 20: INVALID REJECTION REASON
    // ==========================================

    @Test
    void shouldNotNotifyWhenRejectionReasonIsInvalid() {

        BarberApplication application =
            createApplication();

        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> applicationService.rejectApplication(
                    application.getId(),
                    "   "));

        assertEquals(
            "REJECTION_REASON_REQUIRED",
            exception.getCode());

        assertTrue(
            getNotifications(customer).isEmpty());

        BarberApplication saved =
            applicationRepository
                .findById(application.getId())
                .orElseThrow();

        assertEquals(
            ApplicationStatus.PENDING,
            saved.getStatus());
    }

    // ==========================================
    // TEST 21: APPROVAL LIFECYCLE
    // ==========================================

    @Test
    void shouldCreateNotificationsDuringApprovalLifecycle() {

        BarberApplication application =
            createApplication();

        Long applicationId =
            application.getId();

        assertNotification(
            admin1,
            NotificationType.BARBER_APPLICATION_CREATED,
            applicationId);

        assertNotification(
            admin2,
            NotificationType.BARBER_APPLICATION_CREATED,
            applicationId);

        applicationService.approveApplication(
            applicationId);

        assertNotification(
            customer,
            NotificationType.BARBER_APPLICATION_APPROVED,
            applicationId);

        assertEquals(
            1,
            getNotifications(admin1).size());

        assertEquals(
            1,
            getNotifications(admin2).size());

        assertEquals(
            1,
            getNotifications(customer).size());

        assertTrue(
            getNotifications(otherCustomer).isEmpty());

        assertTrue(
            getNotifications(owner).isEmpty());
    }

    // ==========================================
    // TEST 22: REJECTION LIFECYCLE
    // ==========================================

    @Test
    void shouldCreateNotificationsDuringRejectionLifecycle() {

        BarberApplication application =
            createApplication();

        Long applicationId =
            application.getId();

        assertNotification(
            admin1,
            NotificationType.BARBER_APPLICATION_CREATED,
            applicationId);

        assertNotification(
            admin2,
            NotificationType.BARBER_APPLICATION_CREATED,
            applicationId);

        applicationService.rejectApplication(
            applicationId,
            REJECTION_REASON);

        assertNotification(
            customer,
            NotificationType.BARBER_APPLICATION_REJECTED,
            applicationId);

        assertEquals(
            1,
            getNotifications(admin1).size());

        assertEquals(
            1,
            getNotifications(admin2).size());

        assertEquals(
            1,
            getNotifications(customer).size());

        assertTrue(
            getNotifications(otherCustomer).isEmpty());

        assertTrue(
            getNotifications(owner).isEmpty());
    }

    // ==========================================
    // TEST 23: APPLICATION CREATION ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackApplicationAndNotificationsTogether() {

        BarberApplication application =
            createApplication();

        Long applicationId =
            application.getId();

        String admin1Key =
            createDeduplicationKey(
                applicationId,
                NotificationType.BARBER_APPLICATION_CREATED,
                admin1.getId());

        String admin2Key =
            createDeduplicationKey(
                applicationId,
                NotificationType.BARBER_APPLICATION_CREATED,
                admin2.getId());

        assertTrue(
            applicationRepository
                .existsById(applicationId));

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(admin1Key));

        assertTrue(
            notificationRepository
                .existsByDeduplicationKey(admin2Key));

        TestTransaction.flagForRollback();

        TestTransaction.end();

        TestTransaction.start();

        assertFalse(
            applicationRepository
                .existsById(applicationId));

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(admin1Key));

        assertFalse(
            notificationRepository
                .existsByDeduplicationKey(admin2Key));
    }

    // ==========================================
    // TEST 24: APPLICATION APPROVAL ROLLBACK
    // ==========================================

    @Test
    void shouldRollbackApprovalShopRoleAndNotificationTogether() {

        BarberApplication application =
            createApplication();

        Long applicationId =
            application.getId();

        Long customerId =
            customer.getId();

        String customerEmail =
            customer.getEmail();

        String approvedKey =
            createDeduplicationKey(
                applicationId,
                NotificationType.BARBER_APPLICATION_APPROVED,
                customerId);

        // Basvuruyu ve test kullanicilarini commit et.

        TestTransaction.flagForCommit();

        TestTransaction.end();

        try {

            // Onay islemini ayri transaction'da yap.

            TestTransaction.start();

            BarberApplication approved =
                applicationService.approveApplication(
                    applicationId);

            assertEquals(
                ApplicationStatus.APPROVED,
                approved.getStatus());

            assertEquals(
                "BARBER_OWNER",
                userRepository
                    .findById(customerId)
                    .orElseThrow()
                    .getRole());

            assertEquals(
                1,
                barberShopRepository
                    .findByOwnerId(customerId)
                    .size());

            assertTrue(
                notificationRepository
                    .existsByDeduplicationKey(approvedKey));

            // Sadece onay islemini rollback et.

            TestTransaction.flagForRollback();

            TestTransaction.end();

            // Yeni transaction ile kontrol et.

            TestTransaction.start();

            BarberApplication saved =
                applicationRepository
                    .findById(applicationId)
                    .orElseThrow();

            assertEquals(
                ApplicationStatus.PENDING,
                saved.getStatus());

            User savedUser =
                userRepository
                    .findById(customerId)
                    .orElseThrow();

            assertEquals(
                "CUSTOMER",
                savedUser.getRole());

            assertTrue(
                barberShopRepository
                    .findByOwnerId(customerId)
                    .isEmpty());

            assertFalse(
                notificationRepository
                    .existsByDeduplicationKey(approvedKey));

            assertTrue(
                notificationService
                    .getNotifications(
                        customerEmail,
                        0,
                        20)
                    .getContent()
                    .isEmpty());

        } finally {

            // Acik test transaction'i varsa rollback et.

            if (TestTransaction.isActive()) {

                TestTransaction.flagForRollback();

                TestTransaction.end();
            }

            // Commit edilen test verilerini temizle.

            TestTransaction.start();

            List<Long> userIds = List.of(
                customer.getId(),
                otherCustomer.getId(),
                owner.getId(),
                admin1.getId(),
                admin2.getId());

            List<com.berberapp.entity.Notification>
                notificationsToDelete =
                    notificationRepository
                        .findAll()
                        .stream()
                        .filter(item ->
                            userIds.contains(
                                item.getRecipient().getId())
                            ||
                            (
                                item.getReferenceType()
                                    ==
                                NotificationReferenceType
                                    .BARBER_APPLICATION
                                &&
                                applicationId.equals(
                                    item.getReferenceId())
                            ))
                        .toList();

            notificationRepository.deleteAll(
                notificationsToDelete);

            notificationRepository.flush();

            barberShopRepository.deleteAll(
                barberShopRepository
                    .findByOwnerId(customerId));

            barberShopRepository.flush();

            applicationRepository.deleteById(
                applicationId);

            applicationRepository.flush();

            userRepository.deleteAllById(userIds);

            userRepository.flush();

            TestTransaction.flagForCommit();

            TestTransaction.end();
        }
    }
}