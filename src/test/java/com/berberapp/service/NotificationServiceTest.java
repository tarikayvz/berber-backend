package com.berberapp.service;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import com.berberapp.dto.NotificationResponse;
import com.berberapp.dto.NotificationPageResponse;
import com.berberapp.dto.NotificationUnreadCountResponse;
import com.berberapp.entity.Notification;
import com.berberapp.entity.User;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;
import com.berberapp.exception.BadRequestException;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.exception.ResourceNotFoundException;
import com.berberapp.repository.NotificationRepository;
import com.berberapp.repository.UserRepository;

import java.util.UUID;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {
    // ==========================================
    // MOCK DEPENDENCIES
    // ==========================================
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private NotificationService notificationService;
    // ==========================================
    // TEST DATA
    // ==========================================
    private User customer;
    private Notification notification;
    private static final Long USER_ID = 1L;
    private static final Long NOTIFICATION_ID = 10L;
    private static final Long REFERENCE_ID = 100L;
    private static final String EMAIL =
        "customer@example.com";
    private static final String TITLE =
        "Randevunuz onaylandi";
    private static final String MESSAGE =
        "Test bildirim mesaji";
    private static final LocalDateTime NOW =
        LocalDateTime.of(2030, 1, 15, 14, 0);
    // ==========================================
    // SETUP
    // ==========================================
    @BeforeEach
    void setUp() {
        customer = mock(User.class);
        notification = mock(Notification.class);
    }
    // ==========================================
    // HELPER: MOCK CURRENT USER
    // ==========================================
    private void mockCurrentUser() {
        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(customer));
        when(customer.getId())
            .thenReturn(USER_ID);
    }
    // ==========================================
    // HELPER: MOCK NOTIFICATION RESPONSE
    // ==========================================
    private void mockNotificationResponse() {
        when(notification.getId())
            .thenReturn(NOTIFICATION_ID);
    }
    // ==========================================
    // HELPER: CREATE VALID NOTIFICATION
    // ==========================================
    private boolean createValidNotification() {
        return notificationService.createNotification(
            USER_ID,
            NotificationType.APPOINTMENT_CONFIRMED,
            TITLE,
            MESSAGE,
            NotificationReferenceType.APPOINTMENT,
            REFERENCE_ID);
    }
    // ==========================================
    // HELPER: MOCK NATIVE INSERT
    // ==========================================
    private void mockInsertResult(int result) {
        when(notificationRepository
            .insertNotificationIfAbsent(
                anyLong(),
                anyString(),
                anyString(),
                anyString(),
                nullable(String.class),
                nullable(Long.class),
                anyString(),
                any(LocalDateTime.class)))
            .thenReturn(result);
    }
    // ==========================================
    // TEST 1: CREATE NOTIFICATION
    // ==========================================
    @Test
    void shouldCreateNotificationSuccessfully() {
        when(userRepository.existsById(USER_ID))
            .thenReturn(true);
        mockInsertResult(1);
        boolean result = createValidNotification();
        assertTrue(result);
        verify(notificationRepository)
            .insertNotificationIfAbsent(
                eq(USER_ID),
                eq("APPOINTMENT_CONFIRMED"),
                eq(TITLE),
                eq(MESSAGE),
                eq("APPOINTMENT"),
                eq(REFERENCE_ID),
                anyString(),
                any(LocalDateTime.class));
    }
    // ==========================================
    // TEST 2: DUPLICATE NOTIFICATION
    // ==========================================
    @Test
    void shouldReturnFalseForDuplicateNotification() {
        when(userRepository.existsById(USER_ID))
            .thenReturn(true);
        mockInsertResult(0);
        boolean result = createValidNotification();
        assertFalse(result);
    }
    // ==========================================
    // TEST 3: INVALID RECIPIENT ID
    // ==========================================
    @Test
    void shouldRejectInvalidRecipientId() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    -1L,
                    NotificationType.APPOINTMENT_CONFIRMED,
                    TITLE,
                    MESSAGE,
                    NotificationReferenceType.APPOINTMENT,
                    REFERENCE_ID));
        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());
        assertEquals(
            "INVALID_RECIPIENT_ID",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 4: NULL NOTIFICATION TYPE
    // ==========================================
    @Test
    void shouldRejectNullNotificationType() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    null,
                    TITLE,
                    MESSAGE,
                    NotificationReferenceType.APPOINTMENT,
                    REFERENCE_ID));
        assertEquals(
            "NOTIFICATION_TYPE_REQUIRED",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 5: BLANK TITLE
    // ==========================================
    @Test
    void shouldRejectBlankTitle() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    NotificationType.APPOINTMENT_CONFIRMED,
                    "   ",
                    MESSAGE,
                    NotificationReferenceType.APPOINTMENT,
                    REFERENCE_ID));
        assertEquals(
            "NOTIFICATION_TITLE_REQUIRED",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 6: TITLE TOO LONG
    // ==========================================
    @Test
    void shouldRejectTitleLongerThan255Characters() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    NotificationType.APPOINTMENT_CONFIRMED,
                    "A".repeat(256),
                    MESSAGE,
                    NotificationReferenceType.APPOINTMENT,
                    REFERENCE_ID));
        assertEquals(
            "INVALID_NOTIFICATION_TITLE",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 7: BLANK MESSAGE
    // ==========================================
    @Test
    void shouldRejectBlankMessage() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    NotificationType.APPOINTMENT_CONFIRMED,
                    TITLE,
                    "   ",
                    NotificationReferenceType.APPOINTMENT,
                    REFERENCE_ID));
        assertEquals(
            "NOTIFICATION_MESSAGE_REQUIRED",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 8: MESSAGE TOO LONG
    // ==========================================
    @Test
    void shouldRejectMessageLongerThan2000Characters() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    NotificationType.APPOINTMENT_CONFIRMED,
                    TITLE,
                    "A".repeat(2001),
                    NotificationReferenceType.APPOINTMENT,
                    REFERENCE_ID));
        assertEquals(
            "INVALID_NOTIFICATION_MESSAGE",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 9: INVALID REFERENCE COMBINATION
    // ==========================================
    @Test
    void shouldRejectInvalidReferenceCombination() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    NotificationType.APPOINTMENT_CONFIRMED,
                    TITLE,
                    MESSAGE,
                    NotificationReferenceType.APPOINTMENT,
                    null));
        assertEquals(
            "INVALID_NOTIFICATION_REFERENCE",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 10: NEGATIVE REFERENCE ID
    // ==========================================
    @Test
    void shouldRejectNegativeReferenceId() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    NotificationType.APPOINTMENT_CONFIRMED,
                    TITLE,
                    MESSAGE,
                    NotificationReferenceType.APPOINTMENT,
                    -100L));
        assertEquals(
            "INVALID_REFERENCE_ID",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 11: INVALID APPOINTMENT REFERENCE
    // ==========================================
    @Test
    void shouldRejectWrongAppointmentReferenceType() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    NotificationType.APPOINTMENT_CONFIRMED,
                    TITLE,
                    MESSAGE,
                    NotificationReferenceType.BARBER_APPLICATION,
                    REFERENCE_ID));
        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 12: INVALID APPLICATION REFERENCE
    // ==========================================
    @Test
    void shouldRejectWrongApplicationReferenceType() {
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.createNotification(
                    USER_ID,
                    NotificationType.BARBER_APPLICATION_APPROVED,
                    TITLE,
                    MESSAGE,
                    NotificationReferenceType.APPOINTMENT,
                    REFERENCE_ID));
        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 13: RECIPIENT NOT FOUND
    // ==========================================
    @Test
    void shouldRejectMissingRecipient() {
        when(userRepository.existsById(USER_ID))
            .thenReturn(false);
        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                this::createValidNotification);
        assertEquals(
            "RECIPIENT_NOT_FOUND",
            exception.getCode());
        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.getStatus());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 14: DEDUPLICATION KEY
    // ==========================================
    @Test
    void shouldGenerateCorrectDeduplicationKey() {
        when(userRepository.existsById(USER_ID))
            .thenReturn(true);
        mockInsertResult(1);
        createValidNotification();
        String expectedKey =
            "APPOINTMENT:100:"
            + "APPOINTMENT_CONFIRMED:USER:1";
        verify(notificationRepository)
            .insertNotificationIfAbsent(
                eq(USER_ID),
                eq("APPOINTMENT_CONFIRMED"),
                eq(TITLE),
                eq(MESSAGE),
                eq("APPOINTMENT"),
                eq(REFERENCE_ID),
                eq(expectedKey),
                any(LocalDateTime.class));
    }
    // ==========================================
    // TEST 15: SYSTEM ANNOUNCEMENT KEYS
    // ==========================================
    @Test
    void shouldGenerateDifferentSystemAnnouncementKeys() {
        when(userRepository.existsById(USER_ID))
            .thenReturn(true);
        mockInsertResult(1);
        for (int i = 0; i < 2; i++) {
            assertTrue(
                notificationService.createNotification(
                    USER_ID,
                    NotificationType.SYSTEM_ANNOUNCEMENT,
                    "Sistem duyurusu",
                    "Bakim calismasi yapilacak",
                    null,
                    null));
        }
        ArgumentCaptor<String> keyCaptor =
            ArgumentCaptor.forClass(String.class);
        verify(notificationRepository, times(2))
            .insertNotificationIfAbsent(
                eq(USER_ID),
                eq("SYSTEM_ANNOUNCEMENT"),
                eq("Sistem duyurusu"),
                eq("Bakim calismasi yapilacak"),
                isNull(),
                isNull(),
                keyCaptor.capture(),
                any(LocalDateTime.class));
        List<String> keys =
            keyCaptor.getAllValues();
        assertEquals(2, keys.size());
        assertNotEquals(
            keys.get(0),
            keys.get(1));
        assertTrue(
            keys.get(0).startsWith("SYSTEM:"));
        assertTrue(
            keys.get(1).startsWith("SYSTEM:"));
        assertTrue(
            keys.get(0).endsWith(":USER:1"));
        assertTrue(
            keys.get(1).endsWith(":USER:1"));
    }
    // ==========================================
    // TEST 16: LIST NOTIFICATIONS
    // ==========================================
    @Test
    void shouldReturnNotifications() {
        mockCurrentUser();
        mockNotificationResponse();
        PageRequest pageable =
            PageRequest.of(0, 20);
        when(notificationRepository
            .findByRecipientIdAndDeletedFalseOrderByCreatedAtDescIdDesc(
                USER_ID,
                pageable))
            .thenReturn(
                new PageImpl<>(
                    List.of(notification),
                    pageable,
                    1));
        NotificationPageResponse response =
            notificationService.getNotifications(
                EMAIL,
                0,
                20);
        assertEquals(
            1,
            response.getTotalElements());
        assertEquals(
            1,
            response.getContent().size());
        assertEquals(
            NOTIFICATION_ID,
            response.getContent().get(0).getId());
        assertEquals(
            0,
            response.getPage());
        assertEquals(
            20,
            response.getSize());
    }
    // ==========================================
    // TEST 17: LIST UNREAD NOTIFICATIONS
    // ==========================================
    @Test
    void shouldReturnUnreadNotifications() {
        mockCurrentUser();
        mockNotificationResponse();
        PageRequest pageable =
            PageRequest.of(0, 20);
        when(notificationRepository
            .findByRecipientIdAndDeletedFalseAndReadFalseOrderByCreatedAtDescIdDesc(
                USER_ID,
                pageable))
            .thenReturn(
                new PageImpl<>(
                    List.of(notification),
                    pageable,
                    1));
        NotificationPageResponse response =
            notificationService.getUnreadNotifications(
                EMAIL,
                0,
                20);
        assertEquals(
            1,
            response.getTotalElements());
        assertEquals(
            NOTIFICATION_ID,
            response.getContent().get(0).getId());
        assertFalse(
            response.getContent().get(0).isRead());
    }
    // ==========================================
    // TEST 18: UNREAD COUNT
    // ==========================================
    @Test
    void shouldReturnUnreadCount() {
        mockCurrentUser();
        when(notificationRepository
            .countByRecipientIdAndDeletedFalseAndReadFalse(
                USER_ID))
            .thenReturn(5L);
        NotificationUnreadCountResponse response =
            notificationService.getUnreadCount(EMAIL);
        assertEquals(
            5L,
            response.getUnreadCount());
    }
    // ==========================================
    // TEST 19: NEGATIVE PAGE NUMBER
    // ==========================================
    @Test
    void shouldRejectNegativePageNumber() {
        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(customer));
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.getNotifications(
                    EMAIL,
                    -1,
                    20));
        assertEquals(
            "INVALID_PAGE_NUMBER",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 20: MAXIMUM PAGE NUMBER
    // ==========================================
    @Test
    void shouldRejectPageNumberAboveMaximum() {
        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(customer));
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.getNotifications(
                    EMAIL,
                    10001,
                    20));
        assertEquals(
            "INVALID_PAGE_NUMBER",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 21: INVALID PAGE SIZE
    // ==========================================
    @Test
    void shouldRejectZeroPageSize() {
        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(customer));
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.getNotifications(
                    EMAIL,
                    0,
                    0));
        assertEquals(
            "INVALID_PAGE_SIZE",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 22: MAXIMUM PAGE SIZE
    // ==========================================
    @Test
    void shouldRejectPageSizeAboveMaximum() {
        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(customer));
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.getNotifications(
                    EMAIL,
                    0,
                    101));
        assertEquals(
            "INVALID_PAGE_SIZE",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 23: CURRENT USER NOT FOUND
    // ==========================================
    @Test
    void shouldRejectMissingCurrentUser() {
        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.empty());
        UnauthorizedException exception =
            assertThrows(
                UnauthorizedException.class,
                () -> notificationService.getUnreadCount(
                    EMAIL));
        assertEquals(
            "USER_NOT_FOUND",
            exception.getCode());
        assertEquals(
            HttpStatus.UNAUTHORIZED,
            exception.getStatus());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 24: GET NOTIFICATION DETAIL
    // ==========================================
    @Test
    void shouldReturnOwnedNotification() {
        mockCurrentUser();
        mockNotificationResponse();
        when(notificationRepository
            .findByIdAndRecipientIdAndDeletedFalse(
                NOTIFICATION_ID,
                USER_ID))
            .thenReturn(Optional.of(notification));
        NotificationResponse response =
            notificationService.getNotificationById(
                NOTIFICATION_ID,
                EMAIL);
        assertEquals(
            NOTIFICATION_ID,
            response.getId());
        verify(notificationRepository)
            .findByIdAndRecipientIdAndDeletedFalse(
                NOTIFICATION_ID,
                USER_ID);
    }
    // ==========================================
    // TEST 25: OTHER USER NOTIFICATION
    // ==========================================
    @Test
    void shouldRejectAccessToOtherUsersNotification() {
        mockCurrentUser();
        when(notificationRepository
            .findByIdAndRecipientIdAndDeletedFalse(
                NOTIFICATION_ID,
                USER_ID))
            .thenReturn(Optional.empty());
        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> notificationService.getNotificationById(
                    NOTIFICATION_ID,
                    EMAIL));
        assertEquals(
            "NOTIFICATION_NOT_FOUND",
            exception.getCode());
        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.getStatus());
    }
    // ==========================================
    // TEST 26: INVALID NOTIFICATION ID
    // DUZELTILEN TEST
    // ==========================================
    @Test
    void shouldRejectInvalidNotificationId() {
        when(userRepository.findByEmail(EMAIL))
            .thenReturn(Optional.of(customer));
        BadRequestException exception =
            assertThrows(
                BadRequestException.class,
                () -> notificationService.getNotificationById(
                    -1L,
                    EMAIL));
        assertEquals(
            HttpStatus.BAD_REQUEST,
            exception.getStatus());
        assertEquals(
            "INVALID_NOTIFICATION_ID",
            exception.getCode());
        verifyNoInteractions(notificationRepository);
    }
    // ==========================================
    // TEST 27: MARK AS READ
    // ==========================================
    @Test
    void shouldMarkNotificationAsRead() {
        mockCurrentUser();
        mockNotificationResponse();
        when(notification.isRead())
            .thenReturn(true);
        when(notification.getReadAt())
            .thenReturn(NOW);
        when(notificationRepository.markAsRead(
            eq(NOTIFICATION_ID),
            eq(USER_ID),
            any(LocalDateTime.class)))
            .thenReturn(1);
        when(notificationRepository
            .findByIdAndRecipientIdAndDeletedFalse(
                NOTIFICATION_ID,
                USER_ID))
            .thenReturn(Optional.of(notification));
        NotificationResponse response =
            notificationService.markAsRead(
                NOTIFICATION_ID,
                EMAIL);
        assertTrue(response.isRead());
        assertEquals(
            NOW,
            response.getReadAt());
        verify(notificationRepository)
            .markAsRead(
                eq(NOTIFICATION_ID),
                eq(USER_ID),
                any(LocalDateTime.class));
    }
    // ==========================================
    // TEST 28: ALREADY READ
    // ==========================================
    @Test
    void shouldReturnAlreadyReadNotification() {
        mockCurrentUser();
        mockNotificationResponse();
        when(notification.isRead())
            .thenReturn(true);
        when(notification.getReadAt())
            .thenReturn(NOW);
        when(notificationRepository.markAsRead(
            eq(NOTIFICATION_ID),
            eq(USER_ID),
            any(LocalDateTime.class)))
            .thenReturn(0);
        when(notificationRepository
            .findByIdAndRecipientIdAndDeletedFalse(
                NOTIFICATION_ID,
                USER_ID))
            .thenReturn(Optional.of(notification));
        NotificationResponse response =
            notificationService.markAsRead(
                NOTIFICATION_ID,
                EMAIL);
        assertTrue(response.isRead());
        assertEquals(
            NOW,
            response.getReadAt());
    }
    // ==========================================
    // TEST 29: READ OTHER USER NOTIFICATION
    // ==========================================
    @Test
    void shouldRejectReadingOtherUsersNotification() {
        mockCurrentUser();
        when(notificationRepository.markAsRead(
            eq(NOTIFICATION_ID),
            eq(USER_ID),
            any(LocalDateTime.class)))
            .thenReturn(0);
        when(notificationRepository
            .findByIdAndRecipientIdAndDeletedFalse(
                NOTIFICATION_ID,
                USER_ID))
            .thenReturn(Optional.empty());
        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> notificationService.markAsRead(
                    NOTIFICATION_ID,
                    EMAIL));
        assertEquals(
            "NOTIFICATION_NOT_FOUND",
            exception.getCode());
    }
    // ==========================================
    // TEST 30: MARK ALL AS READ
    // ==========================================
    @Test
    void shouldMarkAllNotificationsAsRead() {
        mockCurrentUser();
        when(notificationRepository.markAllAsRead(
            eq(USER_ID),
            any(LocalDateTime.class)))
            .thenReturn(5);
        int updatedCount =
            notificationService.markAllAsRead(EMAIL);
        assertEquals(
            5,
            updatedCount);
        verify(notificationRepository)
            .markAllAsRead(
                eq(USER_ID),
                any(LocalDateTime.class));
    }
    // ==========================================
    // TEST 31: DELETE NOTIFICATION
    // ==========================================
    @Test
    void shouldDeleteOwnedNotification() {
        mockCurrentUser();
        when(notificationRepository.softDelete(
            eq(NOTIFICATION_ID),
            eq(USER_ID),
            any(LocalDateTime.class)))
            .thenReturn(1);
        assertDoesNotThrow(
            () -> notificationService.deleteNotification(
                NOTIFICATION_ID,
                EMAIL));
        verify(notificationRepository)
            .softDelete(
                eq(NOTIFICATION_ID),
                eq(USER_ID),
                any(LocalDateTime.class));
    }
    // ==========================================
    // TEST 32: DELETE OTHER USER NOTIFICATION
    // ==========================================
    @Test
    void shouldRejectDeletingOtherUsersNotification() {
        mockCurrentUser();
        when(notificationRepository.softDelete(
            eq(NOTIFICATION_ID),
            eq(USER_ID),
            any(LocalDateTime.class)))
            .thenReturn(0);
        ResourceNotFoundException exception =
            assertThrows(
                ResourceNotFoundException.class,
                () -> notificationService.deleteNotification(
                    NOTIFICATION_ID,
                    EMAIL));
        assertEquals(
            "NOTIFICATION_NOT_FOUND",
            exception.getCode());
        assertEquals(
            HttpStatus.NOT_FOUND,
            exception.getStatus());
    }
    // ==========================================
    // TEST 33-40: VALID EMPLOYEE REFERENCES
    // ==========================================

    @ParameterizedTest
    @CsvSource({
        "EMPLOYEE_WORKING_HOURS_UPDATED, EMPLOYEE_WORKING_HOURS",
        "EMPLOYEE_WORKING_HOURS_UPDATED, EMPLOYEE",
        "EMPLOYEE_LEAVE_CREATED, EMPLOYEE_LEAVE",
        "EMPLOYEE_LEAVE_UPDATED, EMPLOYEE_LEAVE",
        "EMPLOYEE_LEAVE_DELETED, EMPLOYEE_LEAVE",
        "EMPLOYEE_SERVICE_ASSIGNED, BARBER_SERVICE",
        "EMPLOYEE_SERVICE_REMOVED, BARBER_SERVICE",
        "EMPLOYEE_PROFILE_UPDATED, EMPLOYEE"
    })
    void shouldAcceptValidEmployeeNotificationReference(

            NotificationType type,

            NotificationReferenceType referenceType) {

        when(userRepository.existsById(USER_ID))
            .thenReturn(true);

        mockInsertResult(1);

        boolean result = notificationService
            .createNotification(

                USER_ID,

                type,

                TITLE,

                MESSAGE,

                referenceType,

                REFERENCE_ID);

        assertTrue(result);

        verify(notificationRepository)
            .insertNotificationIfAbsent(

                eq(USER_ID),

                eq(type.name()),

                eq(TITLE),

                eq(MESSAGE),

                eq(referenceType.name()),

                eq(REFERENCE_ID),

                anyString(),

                any(LocalDateTime.class));

        verifyNoMoreInteractions(notificationRepository);
    }

    // ==========================================
    // TEST 41-47: INVALID EMPLOYEE REFERENCES
    // ==========================================

    @ParameterizedTest
    @CsvSource({
        "EMPLOYEE_WORKING_HOURS_UPDATED, APPOINTMENT",
        "EMPLOYEE_LEAVE_CREATED, EMPLOYEE",
        "EMPLOYEE_LEAVE_UPDATED, BARBER_SERVICE",
        "EMPLOYEE_LEAVE_DELETED, BARBER_SHOP",
        "EMPLOYEE_SERVICE_ASSIGNED, EMPLOYEE_LEAVE",
        "EMPLOYEE_SERVICE_REMOVED, USER",
        "EMPLOYEE_PROFILE_UPDATED, EMPLOYEE_WORKING_HOURS"
    })
    void shouldRejectInvalidEmployeeNotificationReference(

            NotificationType type,

            NotificationReferenceType referenceType) {

        BadRequestException exception =

            assertThrows(

                BadRequestException.class,

                () -> notificationService
                    .createNotification(

                        USER_ID,

                        type,

                        TITLE,

                        MESSAGE,

                        referenceType,

                        REFERENCE_ID));

        assertEquals(

            "INVALID_NOTIFICATION_REFERENCE",

            exception.getCode());

        assertEquals(

            HttpStatus.BAD_REQUEST,

            exception.getStatus());

        verifyNoInteractions(notificationRepository);

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TEST 48: BOTH REFERENCES MISSING
    // ==========================================

    @Test
    void shouldRejectEmployeeNotificationWithoutReference() {

        BadRequestException exception =

            assertThrows(

                BadRequestException.class,

                () -> notificationService
                    .createNotification(

                        USER_ID,

                        NotificationType
                            .EMPLOYEE_PROFILE_UPDATED,

                        TITLE,

                        MESSAGE,

                        null,

                        null));

        assertEquals(

            "INVALID_NOTIFICATION_REFERENCE",

            exception.getCode());

        verifyNoInteractions(notificationRepository);

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TEST 49: REFERENCE TYPE MISSING
    // ==========================================

    @Test
    void shouldRejectEmployeeNotificationWithoutReferenceType() {

        BadRequestException exception =

            assertThrows(

                BadRequestException.class,

                () -> notificationService
                    .createNotification(

                        USER_ID,

                        NotificationType
                            .EMPLOYEE_LEAVE_CREATED,

                        TITLE,

                        MESSAGE,

                        null,

                        REFERENCE_ID));

        assertEquals(

            "INVALID_NOTIFICATION_REFERENCE",

            exception.getCode());

        verifyNoInteractions(notificationRepository);

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TEST 50: REFERENCE ID MISSING
    // ==========================================

    @Test
    void shouldRejectEmployeeNotificationWithoutReferenceId() {

        BadRequestException exception =

            assertThrows(

                BadRequestException.class,

                () -> notificationService
                    .createNotification(

                        USER_ID,

                        NotificationType
                            .EMPLOYEE_SERVICE_ASSIGNED,

                        TITLE,

                        MESSAGE,

                        NotificationReferenceType
                            .BARBER_SERVICE,

                        null));

        assertEquals(

            "INVALID_NOTIFICATION_REFERENCE",

            exception.getCode());

        verifyNoInteractions(notificationRepository);

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TEST 51-52: INVALID REFERENCE IDS
    // ==========================================

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void shouldRejectInvalidEmployeeReferenceId(

            long referenceId) {

        BadRequestException exception =

            assertThrows(

                BadRequestException.class,

                () -> notificationService
                    .createNotification(

                        USER_ID,

                        NotificationType
                            .EMPLOYEE_PROFILE_UPDATED,

                        TITLE,

                        MESSAGE,

                        NotificationReferenceType.EMPLOYEE,

                        referenceId));

        assertEquals(

            "INVALID_REFERENCE_ID",

            exception.getCode());

        verifyNoInteractions(notificationRepository);

        verifyNoInteractions(userRepository);
    }

    // ==========================================
    // TEST 53-59: UNIQUE EMPLOYEE EVENT KEYS
    // ==========================================

    @ParameterizedTest
    @CsvSource({
        "EMPLOYEE_WORKING_HOURS_UPDATED, EMPLOYEE_WORKING_HOURS",
        "EMPLOYEE_LEAVE_CREATED, EMPLOYEE_LEAVE",
        "EMPLOYEE_LEAVE_UPDATED, EMPLOYEE_LEAVE",
        "EMPLOYEE_LEAVE_DELETED, EMPLOYEE_LEAVE",
        "EMPLOYEE_SERVICE_ASSIGNED, BARBER_SERVICE",
        "EMPLOYEE_SERVICE_REMOVED, BARBER_SERVICE",
        "EMPLOYEE_PROFILE_UPDATED, EMPLOYEE"
    })
    void shouldGenerateUniqueEmployeeNotificationKeys(

            NotificationType type,

            NotificationReferenceType referenceType) {

        when(userRepository.existsById(USER_ID))
            .thenReturn(true);

        mockInsertResult(1);

        // Ayni referansa ait iki ayri olay.

        for (int i = 0; i < 2; i++) {

            assertTrue(

                notificationService.createNotification(

                    USER_ID,

                    type,

                    TITLE,

                    MESSAGE,

                    referenceType,

                    REFERENCE_ID));
        }

        ArgumentCaptor<String> keyCaptor =

            ArgumentCaptor.forClass(String.class);

        verify(notificationRepository, times(2))

            .insertNotificationIfAbsent(

                eq(USER_ID),

                eq(type.name()),

                eq(TITLE),

                eq(MESSAGE),

                eq(referenceType.name()),

                eq(REFERENCE_ID),

                keyCaptor.capture(),

                any(LocalDateTime.class));

        List<String> keys =

            keyCaptor.getAllValues();

        assertEquals(2, keys.size());

        // Her olay icin farkli anahtar.

        assertNotEquals(

            keys.get(0),

            keys.get(1));

        String expectedPrefix =

            referenceType.name()

                + ":" + REFERENCE_ID

                + ":" + type.name()

                + ":USER:" + USER_ID

                + ":EVENT:";

        for (String key : keys) {

            assertTrue(

                key.startsWith(expectedPrefix));

            // Veritabani kolon uzunlugu.

            assertTrue(key.length() <= 255);

            // EVENT sonrasinda gecerli UUID olmali.

            String eventId =

                key.substring(expectedPrefix.length());

            UUID uuid = assertDoesNotThrow(

                () -> UUID.fromString(eventId));

            assertEquals(

                uuid.toString(),

                eventId);
        }

        verifyNoMoreInteractions(notificationRepository);
    }

    // ==========================================
    // TEST 60: APPOINTMENT DEDUPLICATION
    // ==========================================

    @Test
    void shouldPreserveAppointmentDeduplicationKey() {

        when(userRepository.existsById(USER_ID))
            .thenReturn(true);

        when(notificationRepository
            .insertNotificationIfAbsent(

                anyLong(),

                anyString(),

                anyString(),

                anyString(),

                nullable(String.class),

                nullable(Long.class),

                anyString(),

                any(LocalDateTime.class)))

            .thenReturn(1, 0);

        assertTrue(createValidNotification());

        assertFalse(createValidNotification());

        ArgumentCaptor<String> keyCaptor =

            ArgumentCaptor.forClass(String.class);

        verify(notificationRepository, times(2))

            .insertNotificationIfAbsent(

                eq(USER_ID),

                eq("APPOINTMENT_CONFIRMED"),

                eq(TITLE),

                eq(MESSAGE),

                eq("APPOINTMENT"),

                eq(REFERENCE_ID),

                keyCaptor.capture(),

                any(LocalDateTime.class));

        List<String> keys =

            keyCaptor.getAllValues();

        String expectedKey =

            "APPOINTMENT:100:"

                + "APPOINTMENT_CONFIRMED:USER:1";

        assertEquals(2, keys.size());

        assertEquals(expectedKey, keys.get(0));

        assertEquals(expectedKey, keys.get(1));

        verifyNoMoreInteractions(notificationRepository);
    }

    // ==========================================
    // TEST 61: APPLICATION DEDUPLICATION
    // ==========================================

    @Test
    void shouldPreserveApplicationDeduplicationKey() {

        when(userRepository.existsById(USER_ID))
            .thenReturn(true);

        when(notificationRepository
            .insertNotificationIfAbsent(

                anyLong(),

                anyString(),

                anyString(),

                anyString(),

                nullable(String.class),

                nullable(Long.class),

                anyString(),

                any(LocalDateTime.class)))

            .thenReturn(1, 0);

        boolean firstResult =

            notificationService.createNotification(

                USER_ID,

                NotificationType
                    .BARBER_APPLICATION_APPROVED,

                TITLE,

                MESSAGE,

                NotificationReferenceType
                    .BARBER_APPLICATION,

                REFERENCE_ID);

        boolean secondResult =

            notificationService.createNotification(

                USER_ID,

                NotificationType
                    .BARBER_APPLICATION_APPROVED,

                TITLE,

                MESSAGE,

                NotificationReferenceType
                    .BARBER_APPLICATION,

                REFERENCE_ID);

        assertTrue(firstResult);

        assertFalse(secondResult);

        ArgumentCaptor<String> keyCaptor =

            ArgumentCaptor.forClass(String.class);

        verify(notificationRepository, times(2))

            .insertNotificationIfAbsent(

                eq(USER_ID),

                eq("BARBER_APPLICATION_APPROVED"),

                eq(TITLE),

                eq(MESSAGE),

                eq("BARBER_APPLICATION"),

                eq(REFERENCE_ID),

                keyCaptor.capture(),

                any(LocalDateTime.class));

        List<String> keys =

            keyCaptor.getAllValues();

        String expectedKey =

            "BARBER_APPLICATION:100:"

                + "BARBER_APPLICATION_APPROVED:USER:1";

        assertEquals(2, keys.size());

        assertEquals(expectedKey, keys.get(0));

        assertEquals(expectedKey, keys.get(1));

        verifyNoMoreInteractions(notificationRepository);
    }

    // ==========================================
    // TEST 62: SYSTEM ANNOUNCEMENT KEY FORMAT
    // ==========================================

    @Test
    void shouldPreserveSystemAnnouncementKeyFormat() {

        when(userRepository.existsById(USER_ID))
            .thenReturn(true);

        mockInsertResult(1);

        boolean result =

            notificationService.createNotification(

                USER_ID,

                NotificationType.SYSTEM_ANNOUNCEMENT,

                TITLE,

                MESSAGE,

                null,

                null);

        assertTrue(result);

        ArgumentCaptor<String> keyCaptor =

            ArgumentCaptor.forClass(String.class);

        verify(notificationRepository)

            .insertNotificationIfAbsent(

                eq(USER_ID),

                eq("SYSTEM_ANNOUNCEMENT"),

                eq(TITLE),

                eq(MESSAGE),

                isNull(),

                isNull(),

                keyCaptor.capture(),

                any(LocalDateTime.class));

        String key = keyCaptor.getValue();

        String[] parts = key.split(":");

        assertEquals(4, parts.length);

        assertEquals("SYSTEM", parts[0]);

        assertDoesNotThrow(

            () -> UUID.fromString(parts[1]));

        assertEquals("USER", parts[2]);

        assertEquals(

            USER_ID.toString(),

            parts[3]);

        assertTrue(key.length() <= 255);

        verifyNoMoreInteractions(notificationRepository);
    }
}