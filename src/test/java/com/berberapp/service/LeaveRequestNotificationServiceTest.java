package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.berberapp.entity.BarberShop;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.entity.User;

import com.berberapp.enums.NotificationReferenceType;
import com.berberapp.enums.NotificationType;

@ExtendWith(MockitoExtension.class)
class LeaveRequestNotificationServiceTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long REQUEST_ID = 100L;

    private static final Long OWNER_ID = 10L;

    private static final Long EMPLOYEE_USER_ID = 20L;

    private static final LocalDateTime START_DATE =
            LocalDateTime.of(2030, 6, 15, 9, 0);

    private static final LocalDateTime END_DATE =
            LocalDateTime.of(2030, 6, 15, 17, 0);

    private static final NotificationReferenceType
            REFERENCE_TYPE =
            NotificationReferenceType.EMPLOYEE_LEAVE_REQUEST;

    // ==========================================
    // MOCKS
    // ==========================================

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private LeaveRequestNotificationService
            leaveRequestNotificationService;

    private EmployeeLeaveRequest request;

    private Employee employee;

    private BarberShop shop;

    private User owner;

    private User employeeUser;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        owner = spy(new User());

        lenient().doReturn(OWNER_ID)
                .when(owner).getId();

        owner.setRole("BARBER_OWNER");

        owner.setActive(true);

        employeeUser = spy(new User());

        lenient().doReturn(EMPLOYEE_USER_ID)
                .when(employeeUser).getId();

        employeeUser.setRole("EMPLOYEE");

        employeeUser.setActive(true);

        shop = new BarberShop();

        shop.setOwner(owner);

        employee = new Employee();

        employee.setName("Mehmet Yilmaz");

        employee.setActive(true);

        employee.setBarberShop(shop);

        employee.setUser(employeeUser);

        request = spy(new EmployeeLeaveRequest());

        lenient().doReturn(REQUEST_ID)
                .when(request).getId();

        request.setEmployee(employee);

        request.setStartDateTime(START_DATE);

        request.setEndDateTime(END_DATE);
    }

    // ==========================================
    // HELPER: MOCK SUCCESSFUL NOTIFICATION
    // ==========================================

    private void mockSuccessfulNotification() {

        when(notificationService.createNotification(

                anyLong(),

                any(NotificationType.class),

                anyString(),

                anyString(),

                eq(REFERENCE_TYPE),

                eq(REQUEST_ID)))

                .thenReturn(true);
    }

    // ==========================================
    // HELPER: VERIFY NOTIFICATION
    // ==========================================

    private void verifyNotification(

            Long recipientId,

            NotificationType type) {

        verify(notificationService)
                .createNotification(

                        eq(recipientId),

                        eq(type),

                        anyString(),

                        anyString(),

                        eq(REFERENCE_TYPE),

                        eq(REQUEST_ID));

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // TEST 1: REQUEST CREATED
    // ==========================================

    @Test
    void shouldNotifyOwnerWhenRequestCreated() {

        mockSuccessfulNotification();

        assertTrue(leaveRequestNotificationService
                .notifyRequestCreated(request));

        verifyNotification(

                OWNER_ID,

                NotificationType.LEAVE_REQUEST_CREATED);
    }

    // ==========================================
    // TEST 2: REQUEST UPDATED
    // ==========================================

    @Test
    void shouldNotifyOwnerWhenRequestUpdated() {

        mockSuccessfulNotification();

        assertTrue(leaveRequestNotificationService
                .notifyRequestUpdated(request));

        verifyNotification(

                OWNER_ID,

                NotificationType.LEAVE_REQUEST_UPDATED);
    }

    // ==========================================
    // TEST 3: REQUEST CANCELLED
    // ==========================================

    @Test
    void shouldNotifyOwnerWhenRequestCancelled() {

        mockSuccessfulNotification();

        assertTrue(leaveRequestNotificationService
                .notifyRequestCancelled(request));

        verifyNotification(

                OWNER_ID,

                NotificationType.LEAVE_REQUEST_CANCELLED);
    }

    // ==========================================
    // TEST 4: REQUEST APPROVED
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenRequestApproved() {

        mockSuccessfulNotification();

        assertTrue(leaveRequestNotificationService
                .notifyRequestApproved(request));

        verifyNotification(

                EMPLOYEE_USER_ID,

                NotificationType.LEAVE_REQUEST_APPROVED);
    }

    // ==========================================
    // TEST 5: REQUEST REJECTED
    // ==========================================

    @Test
    void shouldNotifyEmployeeWhenRequestRejected() {

        mockSuccessfulNotification();

        assertTrue(leaveRequestNotificationService
                .notifyRequestRejected(request));

        verifyNotification(

                EMPLOYEE_USER_ID,

                NotificationType.LEAVE_REQUEST_REJECTED);
    }

    // ==========================================
    // TEST 6: NULL REQUEST
    // ==========================================

    @Test
    void shouldSkipNullRequest() {

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(null));

        assertFalse(leaveRequestNotificationService
                .notifyRequestUpdated(null));

        assertFalse(leaveRequestNotificationService
                .notifyRequestCancelled(null));

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(null));

        assertFalse(leaveRequestNotificationService
                .notifyRequestRejected(null));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 7: NULL REQUEST ID
    // ==========================================

    @Test
    void shouldSkipRequestWithoutId() {

        doReturn(null).when(request).getId();

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 8: INVALID REQUEST ID
    // ==========================================

    @Test
    void shouldSkipInvalidRequestId() {

        doReturn(0L).when(request).getId();

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        doReturn(-1L).when(request).getId();

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 9: MISSING EMPLOYEE
    // ==========================================

    @Test
    void shouldSkipRequestWithoutEmployee() {

        request.setEmployee(null);

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 10: MISSING SHOP
    // ==========================================

    @Test
    void shouldSkipOwnerNotificationWithoutShop() {

        employee.setBarberShop(null);

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 11: MISSING OWNER
    // ==========================================

    @Test
    void shouldSkipMissingOwner() {

        shop.setOwner(null);

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 12: INACTIVE OWNER
    // ==========================================

    @Test
    void shouldSkipInactiveOwner() {

        owner.setActive(false);

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        assertFalse(leaveRequestNotificationService
                .notifyRequestUpdated(request));

        assertFalse(leaveRequestNotificationService
                .notifyRequestCancelled(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 13: INVALID OWNER ROLE
    // ==========================================

    @Test
    void shouldSkipInvalidOwnerRole() {

        owner.setRole("CUSTOMER");

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 14: NULL OWNER ID
    // ==========================================

    @Test
    void shouldSkipOwnerWithoutId() {

        doReturn(null).when(owner).getId();

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 15: INVALID OWNER ID
    // ==========================================

    @Test
    void shouldSkipInvalidOwnerId() {

        doReturn(0L).when(owner).getId();

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 16: INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldSkipInactiveEmployee() {

        employee.setActive(false);

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        assertFalse(leaveRequestNotificationService
                .notifyRequestRejected(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 17: MISSING EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldSkipMissingEmployeeAccount() {

        employee.setUser(null);

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 18: INACTIVE EMPLOYEE ACCOUNT
    // ==========================================

    @Test
    void shouldSkipInactiveEmployeeAccount() {

        employeeUser.setActive(false);

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        assertFalse(leaveRequestNotificationService
                .notifyRequestRejected(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 19: INVALID EMPLOYEE ROLE
    // ==========================================

    @Test
    void shouldSkipInvalidEmployeeRole() {

        employeeUser.setRole("CUSTOMER");

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 20: NULL EMPLOYEE USER ID
    // ==========================================

    @Test
    void shouldSkipEmployeeAccountWithoutId() {

        doReturn(null).when(employeeUser).getId();

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 21: INVALID EMPLOYEE USER ID
    // ==========================================

    @Test
    void shouldSkipInvalidEmployeeUserId() {

        doReturn(-1L).when(employeeUser).getId();

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        verifyNoInteractions(notificationService);
    }

    // ==========================================
    // TEST 22: DUPLICATE OWNER NOTIFICATION
    // ==========================================

    @Test
    void shouldReturnFalseWhenOwnerNotificationNotCreated() {

        when(notificationService.createNotification(

                eq(OWNER_ID),

                eq(NotificationType.LEAVE_REQUEST_CREATED),

                anyString(),

                anyString(),

                eq(REFERENCE_TYPE),

                eq(REQUEST_ID)))

                .thenReturn(false);

        assertFalse(leaveRequestNotificationService
                .notifyRequestCreated(request));

        verifyNotification(

                OWNER_ID,

                NotificationType.LEAVE_REQUEST_CREATED);
    }

    // ==========================================
    // TEST 23: DUPLICATE EMPLOYEE NOTIFICATION
    // ==========================================

    @Test
    void shouldReturnFalseWhenEmployeeNotificationNotCreated() {

        when(notificationService.createNotification(

                eq(EMPLOYEE_USER_ID),

                eq(NotificationType.LEAVE_REQUEST_APPROVED),

                anyString(),

                anyString(),

                eq(REFERENCE_TYPE),

                eq(REQUEST_ID)))

                .thenReturn(false);

        assertFalse(leaveRequestNotificationService
                .notifyRequestApproved(request));

        verifyNotification(

                EMPLOYEE_USER_ID,

                NotificationType.LEAVE_REQUEST_APPROVED);
    }

    // ==========================================
    // TEST 24: NOTIFICATION FAILURE
    // ==========================================

    @Test
    void shouldPropagateNotificationException() {

        RuntimeException expected =
                new RuntimeException("Database error");

        when(notificationService.createNotification(

                anyLong(),

                any(NotificationType.class),

                anyString(),

                anyString(),

                eq(REFERENCE_TYPE),

                eq(REQUEST_ID)))

                .thenThrow(expected);

        RuntimeException actual = assertThrows(

                RuntimeException.class,

                () -> leaveRequestNotificationService
                        .notifyRequestCreated(request));

        assertSame(expected, actual);
    }

    // ==========================================
    // TEST 25: LEAVE REASON PRIVACY
    // ==========================================

    @Test
    void shouldNotIncludePrivateLeaveReason() {

        String privateReason =
                "PRIVATE_MEDICAL_INFORMATION";

        request.setReason(privateReason);

        mockSuccessfulNotification();

        assertTrue(leaveRequestNotificationService
                .notifyRequestCreated(request));

        ArgumentCaptor<String> titleCaptor =
                ArgumentCaptor.forClass(String.class);

        ArgumentCaptor<String> messageCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(notificationService)
                .createNotification(

                        eq(OWNER_ID),

                        eq(NotificationType.LEAVE_REQUEST_CREATED),

                        titleCaptor.capture(),

                        messageCaptor.capture(),

                        eq(REFERENCE_TYPE),

                        eq(REQUEST_ID));

        String title = titleCaptor.getValue();

        String message = messageCaptor.getValue();

        assertFalse(title.contains(privateReason));

        assertFalse(message.contains(privateReason));

        assertTrue(message.contains("Mehmet Yilmaz"));

        assertTrue(message.contains("15.06.2030 09:00"));

        assertTrue(message.contains("15.06.2030 17:00"));
    }

    // ==========================================
    // TEST 26: REJECTION REASON PRIVACY
    // ==========================================

    @Test
    void shouldNotIncludePrivateRejectionReason() {

        String privateReason =
                "PRIVATE_REJECTION_INFORMATION";

        request.setRejectionReason(privateReason);

        mockSuccessfulNotification();

        assertTrue(leaveRequestNotificationService
                .notifyRequestRejected(request));

        ArgumentCaptor<String> titleCaptor =
                ArgumentCaptor.forClass(String.class);

        ArgumentCaptor<String> messageCaptor =
                ArgumentCaptor.forClass(String.class);

        verify(notificationService)
                .createNotification(

                        eq(EMPLOYEE_USER_ID),

                        eq(NotificationType.LEAVE_REQUEST_REJECTED),

                        titleCaptor.capture(),

                        messageCaptor.capture(),

                        eq(REFERENCE_TYPE),

                        eq(REQUEST_ID));

        assertFalse(titleCaptor.getValue()
                .contains(privateReason));

        assertFalse(messageCaptor.getValue()
                .contains(privateReason));
    }
}