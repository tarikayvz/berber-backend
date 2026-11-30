package com.berberapp.integration;

import static org.junit.jupiter.api.Assertions.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;

import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import org.springframework.transaction.annotation.Transactional;

import com.berberapp.entity.Notification;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

import com.berberapp.security.JwtService;
import com.berberapp.service.NotificationService;

@AutoConfigureMockMvc
@Transactional
class NotificationApiIntegrationTest
        extends BaseIntegrationTest {

    // ==========================================
    // DEPENDENCIES
    // ==========================================

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final String BASE_URL =
        "/api/notifications";

    private static final String TITLE =
        "Randevunuz onaylandi";

    private static final String MESSAGE =
        "Randevunuz basariyla onaylandi.";

    private static final Long REFERENCE_ID = 100L;

    // ==========================================
    // TEST USERS
    // ==========================================

    private User customer1;

    private User customer2;

    private User owner;

    private User admin;

    private String customer1Token;

    private String customer2Token;

    private String ownerToken;

    private String adminToken;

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

        customer1Token =
            "Bearer " + jwtService.generateToken(customer1);

        customer2Token =
            "Bearer " + jwtService.generateToken(customer2);

        ownerToken =
            "Bearer " + jwtService.generateToken(owner);

        adminToken =
            "Bearer " + jwtService.generateToken(admin);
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
            passwordEncoder.encode("TestPassword123!"));

        user.setPhone("05551234567");

        user.setRole(role);

        return userRepository.saveAndFlush(user);
    }

    // ==========================================
    // HELPER: CREATE NOTIFICATION
    // ==========================================

    private Long createNotification(
            User recipient,
            Long referenceId) {

        boolean created =
            notificationService.createNotification(

                recipient.getId(),

                NotificationType.APPOINTMENT_CONFIRMED,

                TITLE,

                MESSAGE,

                NotificationReferenceType.APPOINTMENT,

                referenceId);

        assertTrue(created);

        String key =
            "APPOINTMENT:"
            + referenceId
            + ":APPOINTMENT_CONFIRMED:USER:"
            + recipient.getId();

        return notificationRepository
            .findByDeduplicationKey(key)
            .orElseThrow()
            .getId();
    }

    // ==========================================
    // HELPER: GET NOTIFICATION
    // ==========================================

    private Notification getNotification(Long id) {

        return notificationRepository
            .findById(id)
            .orElseThrow();
    }

    // ==========================================
    // HELPER: CREATE MULTIPLE NOTIFICATIONS
    // ==========================================

    private void createNotifications(
            User recipient,
            int count) {

        for (long i = 1; i <= count; i++) {

            createNotification(
                recipient,
                i);
        }
    }

    // ==========================================
    // TEST 1: WITHOUT TOKEN
    // ==========================================

    @Test
    void shouldRejectRequestWithoutToken()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL))

            .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // TEST 2: INVALID TOKEN
    // ==========================================

    @Test
    void shouldRejectInvalidToken()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    "Bearer invalid-token"))

            .andExpect(status().isUnauthorized());
    }

    // ==========================================
    // TEST 3: CUSTOMER ACCESS
    // ==========================================

    @Test
    void shouldAllowCustomerToListNotifications()
            throws Exception {

        createNotification(
            customer1,
            REFERENCE_ID);

        mockMvc.perform(
            get(BASE_URL)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.totalElements").value(1))

            .andExpect(
                jsonPath("$.content.length()").value(1));
    }

    // ==========================================
    // TEST 4: OWNER ACCESS
    // ==========================================

    @Test
    void shouldAllowOwnerToListNotifications()
            throws Exception {

        createNotification(
            owner,
            REFERENCE_ID);

        mockMvc.perform(
            get(BASE_URL)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    ownerToken))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.totalElements").value(1));
    }

    // ==========================================
    // TEST 5: ADMIN ACCESS
    // ==========================================

    @Test
    void shouldAllowAdminToListNotifications()
            throws Exception {

        createNotification(
            admin,
            REFERENCE_ID);

        mockMvc.perform(
            get(BASE_URL)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    adminToken))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.totalElements").value(1));
    }

    // ==========================================
    // TEST 6: RECIPIENT ISOLATION
    // ==========================================

    @Test
    void shouldReturnOnlyCurrentUsersNotifications()
            throws Exception {

        Long ownId =
            createNotification(customer1, 101L);

        createNotification(customer2, 102L);

        createNotification(owner, 103L);

        createNotification(admin, 104L);

        mockMvc.perform(
            get(BASE_URL)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.totalElements").value(1))

            .andExpect(
                jsonPath("$.content.length()").value(1))

            .andExpect(
                jsonPath("$.content[0].id")
                    .value(ownId.intValue()));
    }

    // ==========================================
    // TEST 7: EMPTY LIST
    // ==========================================

    @Test
    void shouldReturnEmptyNotificationList()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.totalElements").value(0))

            .andExpect(
                jsonPath("$.content").isEmpty())

            .andExpect(
                jsonPath("$.empty").value(true));
    }

    // ==========================================
    // TEST 8: DEFAULT PAGINATION
    // ==========================================

    @Test
    void shouldUseDefaultPagination()
            throws Exception {

        createNotifications(customer1, 3);

        mockMvc.perform(
            get(BASE_URL)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.page").value(0))

            .andExpect(
                jsonPath("$.size").value(20))

            .andExpect(
                jsonPath("$.totalElements").value(3))

            .andExpect(
                jsonPath("$.totalPages").value(1));
    }

    // ==========================================
    // TEST 9: CUSTOM PAGINATION
    // ==========================================

    @Test
    void shouldSupportCustomPagination()
            throws Exception {

        createNotifications(customer1, 5);

        mockMvc.perform(
            get(BASE_URL)

                .param("page", "1")

                .param("size", "2")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.page").value(1))

            .andExpect(
                jsonPath("$.size").value(2))

            .andExpect(
                jsonPath("$.totalElements").value(5))

            .andExpect(
                jsonPath("$.totalPages").value(3))

            .andExpect(
                jsonPath("$.content.length()").value(2))

            .andExpect(
                jsonPath("$.hasNext").value(true))

            .andExpect(
                jsonPath("$.hasPrevious").value(true));
    }

    // ==========================================
    // TEST 10: NEGATIVE PAGE
    // ==========================================

    @Test
    void shouldRejectNegativePageNumber()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL)

                .param("page", "-1")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isBadRequest())

            .andExpect(
                jsonPath("$.code")
                    .value("INVALID_PAGE_NUMBER"));
    }

    // ==========================================
    // TEST 11: MAXIMUM PAGE NUMBER
    // ==========================================

    @Test
    void shouldRejectPageNumberAboveMaximum()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL)

                .param("page", "10001")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isBadRequest())

            .andExpect(
                jsonPath("$.code")
                    .value("INVALID_PAGE_NUMBER"));
    }

    // ==========================================
    // TEST 12: ZERO PAGE SIZE
    // ==========================================

    @Test
    void shouldRejectZeroPageSize()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL)

                .param("size", "0")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isBadRequest())

            .andExpect(
                jsonPath("$.code")
                    .value("INVALID_PAGE_SIZE"));
    }

    // ==========================================
    // TEST 13: MAXIMUM PAGE SIZE
    // ==========================================

    @Test
    void shouldRejectPageSizeAboveMaximum()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL)

                .param("size", "101")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isBadRequest())

            .andExpect(
                jsonPath("$.code")
                    .value("INVALID_PAGE_SIZE"));
    }

    // ==========================================
    // TEST 14: INVALID PARAMETER TYPE
    // ==========================================

    @Test
    void shouldRejectInvalidPageParameterType()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL)

                .param("page", "abc")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isBadRequest())

            .andExpect(
                jsonPath("$.code")
                    .value("INVALID_PARAMETER"));
    }

    // ==========================================
    // TEST 15: UNREAD NOTIFICATIONS
    // ==========================================

    @Test
    void shouldReturnOnlyUnreadNotifications()
            throws Exception {

        Long readId =
            createNotification(customer1, 101L);

        Long unreadId =
            createNotification(customer1, 102L);

        createNotification(customer2, 103L);

        notificationService.markAsRead(
            readId,
            customer1.getEmail());

        mockMvc.perform(
            get(BASE_URL + "/unread")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.totalElements").value(1))

            .andExpect(
                jsonPath("$.content[0].id")
                    .value(unreadId.intValue()))

            .andExpect(
                jsonPath("$.content[0].read")
                    .value(false));
    }

    // ==========================================
    // TEST 16: UNREAD COUNT
    // ==========================================

    @Test
    void shouldReturnCorrectUnreadCount()
            throws Exception {

        Long readId =
            createNotification(customer1, 101L);

        createNotification(customer1, 102L);

        createNotification(customer1, 103L);

        createNotification(customer2, 104L);

        notificationService.markAsRead(
            readId,
            customer1.getEmail());

        mockMvc.perform(
            get(BASE_URL + "/unread-count")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.unreadCount").value(2));
    }

    // ==========================================
    // TEST 17: ZERO UNREAD COUNT
    // ==========================================

    @Test
    void shouldReturnZeroUnreadCount()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL + "/unread-count")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.unreadCount").value(0));
    }

    // ==========================================
    // TEST 18: NOTIFICATION DETAIL
    // ==========================================

    @Test
    void shouldReturnOwnedNotificationDetail()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            get(BASE_URL + "/{id}", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.id").value(id.intValue()))

            .andExpect(
                jsonPath("$.title").value(TITLE))

            .andExpect(
                jsonPath("$.message").value(MESSAGE));
    }

    // ==========================================
    // TEST 19: OTHER USER DETAIL
    // ==========================================

    @Test
    void shouldRejectOtherUsersNotificationDetail()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            get(BASE_URL + "/{id}", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer2Token))

            .andExpect(status().isNotFound())

            .andExpect(
                jsonPath("$.code")
                    .value("NOTIFICATION_NOT_FOUND"));
    }

    // ==========================================
    // TEST 20: NOTIFICATION NOT FOUND
    // ==========================================

    @Test
    void shouldReturnNotFoundForMissingNotification()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL + "/{id}", Long.MAX_VALUE)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isNotFound())

            .andExpect(
                jsonPath("$.code")
                    .value("NOTIFICATION_NOT_FOUND"));
    }

    // ==========================================
    // TEST 21: INVALID NOTIFICATION ID
    // ==========================================

    @Test
    void shouldRejectInvalidNotificationId()
            throws Exception {

        mockMvc.perform(
            get(BASE_URL + "/{id}", -1L)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isBadRequest())

            .andExpect(
                jsonPath("$.code")
                    .value("INVALID_NOTIFICATION_ID"));
    }

    // ==========================================
    // TEST 22: MARK AS READ
    // ==========================================

    @Test
    void shouldMarkNotificationAsRead()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            patch(BASE_URL + "/{id}/read", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.read").value(true))

            .andExpect(
                jsonPath("$.readAt").isNotEmpty());

        Notification saved =
            getNotification(id);

        assertTrue(saved.isRead());

        assertNotNull(saved.getReadAt());
    }

    // ==========================================
    // TEST 23: IDEMPOTENT MARK AS READ
    // ==========================================

    @Test
    void shouldPreserveOriginalReadTimestamp()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        MvcResult firstResult =
            mockMvc.perform(
                patch(BASE_URL + "/{id}/read", id)

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        customer1Token))

                .andExpect(status().isOk())

                .andExpect(
                    jsonPath("$.read").value(true))

                .andReturn();

        MvcResult secondResult =
            mockMvc.perform(
                patch(BASE_URL + "/{id}/read", id)

                    .header(
                        HttpHeaders.AUTHORIZATION,
                        customer1Token))

                .andExpect(status().isOk())

                .andExpect(
                    jsonPath("$.read").value(true))

                .andReturn();

        assertEquals(

            firstResult.getResponse()
                .getContentAsString(),

            secondResult.getResponse()
                .getContentAsString());
    }

    // ==========================================
    // TEST 24: READ OTHER USERS NOTIFICATION
    // ==========================================

    @Test
    void shouldRejectReadingOtherUsersNotification()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            patch(BASE_URL + "/{id}/read", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer2Token))

            .andExpect(status().isNotFound())

            .andExpect(
                jsonPath("$.code")
                    .value("NOTIFICATION_NOT_FOUND"));

        assertFalse(
            getNotification(id).isRead());
    }

    // ==========================================
    // TEST 25: MARK ALL AS READ
    // ==========================================

    @Test
    void shouldMarkAllOwnedNotificationsAsRead()
            throws Exception {

        createNotifications(customer1, 3);

        Long otherId =
            createNotification(customer2, 100L);

        mockMvc.perform(
            patch(BASE_URL + "/read-all")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.updatedCount").value(3));

        assertEquals(

            0L,

            notificationService
                .getUnreadCount(customer1.getEmail())
                .getUnreadCount());

        assertFalse(
            getNotification(otherId).isRead());
    }

    // ==========================================
    // TEST 26: MARK ALL WITH EMPTY LIST
    // ==========================================

    @Test
    void shouldReturnZeroWhenNoUnreadNotifications()
            throws Exception {

        mockMvc.perform(
            patch(BASE_URL + "/read-all")

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.updatedCount").value(0));
    }

    // ==========================================
    // TEST 27: SOFT DELETE
    // ==========================================

    @Test
    void shouldSoftDeleteOwnedNotification()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            delete(BASE_URL + "/{id}", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isNoContent())

            .andExpect(content().string(""));

        Notification saved =
            getNotification(id);

        assertTrue(saved.isDeleted());

        assertNotNull(saved.getDeletedAt());

        assertTrue(
            notificationRepository.existsById(id));
    }

    // ==========================================
    // TEST 28: EXCLUDE DELETED NOTIFICATIONS
    // ==========================================

    @Test
    void shouldExcludeDeletedNotificationsFromList()
            throws Exception {

        Long deletedId =
            createNotification(customer1, 101L);

        Long activeId =
            createNotification(customer1, 102L);

        notificationService.deleteNotification(
            deletedId,
            customer1.getEmail());

        mockMvc.perform(
            get(BASE_URL)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.totalElements").value(1))

            .andExpect(
                jsonPath("$.content[0].id")
                    .value(activeId.intValue()));
    }

    // ==========================================
    // TEST 29: DELETED NOTIFICATION DETAIL
    // ==========================================

    @Test
    void shouldRejectDeletedNotificationDetail()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        notificationService.deleteNotification(
            id,
            customer1.getEmail());

        mockMvc.perform(
            get(BASE_URL + "/{id}", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isNotFound())

            .andExpect(
                jsonPath("$.code")
                    .value("NOTIFICATION_NOT_FOUND"));
    }

    // ==========================================
    // TEST 30: REPEATED DELETE
    // ==========================================

    @Test
    void shouldRejectRepeatedDelete()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            delete(BASE_URL + "/{id}", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isNoContent());

        mockMvc.perform(
            delete(BASE_URL + "/{id}", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isNotFound())

            .andExpect(
                jsonPath("$.code")
                    .value("NOTIFICATION_NOT_FOUND"));
    }

    // ==========================================
    // TEST 31: DELETE OTHER USERS NOTIFICATION
    // ==========================================

    @Test
    void shouldRejectDeletingOtherUsersNotification()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            delete(BASE_URL + "/{id}", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer2Token))

            .andExpect(status().isNotFound())

            .andExpect(
                jsonPath("$.code")
                    .value("NOTIFICATION_NOT_FOUND"));

        assertFalse(
            getNotification(id).isDeleted());
    }

    // ==========================================
    // TEST 32: MARK AS READ WITHOUT TOKEN
    // ==========================================

    @Test
    void shouldRejectMarkAsReadWithoutToken()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            patch(BASE_URL + "/{id}/read", id))

            .andExpect(status().isUnauthorized());

        assertFalse(
            getNotification(id).isRead());
    }

    // ==========================================
    // TEST 33: DELETE WITHOUT TOKEN
    // ==========================================

    @Test
    void shouldRejectDeleteWithoutToken()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            delete(BASE_URL + "/{id}", id))

            .andExpect(status().isUnauthorized());

        assertFalse(
            getNotification(id).isDeleted());
    }

    // ==========================================
    // TEST 34: READ DELETED NOTIFICATION
    // ==========================================

    @Test
    void shouldRejectReadingDeletedNotification()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        notificationService.deleteNotification(
            id,
            customer1.getEmail());

        mockMvc.perform(
            patch(BASE_URL + "/{id}/read", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isNotFound())

            .andExpect(
                jsonPath("$.code")
                    .value("NOTIFICATION_NOT_FOUND"));

        assertFalse(
            getNotification(id).isRead());
    }

    // ==========================================
    // TEST 35: JSON RESPONSE CONTRACT
    // ==========================================

    @Test
    void shouldReturnCorrectNotificationJsonFields()
            throws Exception {

        Long id =
            createNotification(
                customer1,
                REFERENCE_ID);

        mockMvc.perform(
            get(BASE_URL + "/{id}", id)

                .header(
                    HttpHeaders.AUTHORIZATION,
                    customer1Token))

            .andExpect(status().isOk())

            .andExpect(
                jsonPath("$.id").value(id.intValue()))

            .andExpect(
                jsonPath("$.type")
                    .value("APPOINTMENT_CONFIRMED"))

            .andExpect(
                jsonPath("$.title").value(TITLE))

            .andExpect(
                jsonPath("$.message").value(MESSAGE))

            .andExpect(
                jsonPath("$.referenceType")
                    .value("APPOINTMENT"))

            .andExpect(
                jsonPath("$.referenceId")
                    .value(REFERENCE_ID.intValue()))

            .andExpect(
                jsonPath("$.read").value(false))

            .andExpect(
                jsonPath("$.readAt").doesNotExist())

            .andExpect(
                jsonPath("$.createdAt").isNotEmpty())

            .andExpect(
                jsonPath("$.recipient").doesNotHaveJsonPath())

            .andExpect(
                jsonPath("$.recipientId").doesNotHaveJsonPath())

            .andExpect(
                jsonPath("$.deduplicationKey")
                    .doesNotHaveJsonPath())

            .andExpect(
                jsonPath("$.deleted").doesNotHaveJsonPath())

            .andExpect(
                jsonPath("$.deletedAt").doesNotHaveJsonPath())

            .andExpect(
                jsonPath("$.password").doesNotHaveJsonPath());
    }
}