package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.junit.jupiter.api.extension.ExtendWith;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;

import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.berberapp.entity.BarberService;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeLeave;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.User;

import com.berberapp.enums.LeaveType;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeNotificationServiceTest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final Long EMPLOYEE_ID = 10L;

    private static final Long USER_ID = 20L;

    private static final Long WORKING_HOURS_ID = 30L;

    private static final Long LEAVE_ID = 40L;

    private static final Long SERVICE_ID = 50L;

    private static final LocalDateTime LEAVE_START =
        LocalDateTime.of(2026, 12, 10, 9, 0);

    private static final LocalDateTime LEAVE_END =
        LocalDateTime.of(2026, 12, 12, 18, 0);

    // ==========================================
    // MOCKS
    // ==========================================

    @Mock
    private NotificationService notificationService;

    @Mock
    private Employee employee;

    @Mock
    private User employeeAccount;

    @Mock
    private EmployeeWorkingHours workingHours;

    @Mock
    private EmployeeLeave leave;

    @Mock
    private BarberService barberService;

    @InjectMocks
    private EmployeeNotificationService
        employeeNotificationService;

    // ==========================================
    // SETUP
    // ==========================================

    @BeforeEach
    void setUp() {

        when(employee.getId())
            .thenReturn(EMPLOYEE_ID);

        when(employee.isActive())
            .thenReturn(true);

        when(employee.getUser())
            .thenReturn(employeeAccount);

        when(employeeAccount.getId())
            .thenReturn(USER_ID);

        when(employeeAccount.isActive())
            .thenReturn(true);

        when(employeeAccount.getRole())
            .thenReturn("EMPLOYEE");

        // Working hours

        when(workingHours.getId())
            .thenReturn(WORKING_HOURS_ID);

        when(workingHours.getEmployee())
            .thenReturn(employee);

        when(workingHours.isWorkingDay())
            .thenReturn(true);

        when(workingHours.getDayOfWeek())
            .thenReturn(DayOfWeek.MONDAY);

        when(workingHours.getStartTime())
            .thenReturn(LocalTime.of(9, 0));

        when(workingHours.getEndTime())
            .thenReturn(LocalTime.of(18, 0));

        // Leave

        when(leave.getId())
            .thenReturn(LEAVE_ID);

        when(leave.getEmployee())
            .thenReturn(employee);

        when(leave.getLeaveType())
            .thenReturn(LeaveType.ANNUAL_LEAVE);

        when(leave.getStartDateTime())
            .thenReturn(LEAVE_START);

        when(leave.getEndDateTime())
            .thenReturn(LEAVE_END);

        // Service

        when(barberService.getId())
            .thenReturn(SERVICE_ID);

        when(barberService.getName())
            .thenReturn("Sac Kesimi");

        // Notification

        when(notificationService.createNotification(

                anyLong(),

                any(NotificationType.class),

                anyString(),

                anyString(),

                any(NotificationReferenceType.class),

                anyLong()))

            .thenReturn(true);
    }

    // ==========================================
    // HELPER METHODS
    // ==========================================

    private void verifyNotification(

            NotificationType type,

            String title,

            String message,

            NotificationReferenceType referenceType,

            Long referenceId) {

        verify(notificationService, times(1))

            .createNotification(

                USER_ID,

                type,

                title,

                message,

                referenceType,

                referenceId);

        verifyNoMoreInteractions(notificationService);
    }

    private void verifyNotificationNotCreated() {

        verifyNoInteractions(notificationService);
    }

    private boolean executeNotification(int operation) {

        return switch (operation) {

            case 1 -> employeeNotificationService
                .notifyWorkingHoursUpdated(workingHours);

            case 2 -> employeeNotificationService
                .notifyWeeklyScheduleUpdated(employee);

            case 3 -> employeeNotificationService
                .notifyLeaveCreated(leave);

            case 4 -> employeeNotificationService
                .notifyLeaveUpdated(leave);

            case 5 -> employeeNotificationService
                .notifyLeaveDeleted(leave);

            case 6 -> employeeNotificationService
                .notifyServiceAssigned(
                    employee, barberService);

            case 7 -> employeeNotificationService
                .notifyServiceRemoved(
                    employee, barberService);

            case 8 -> employeeNotificationService
                .notifyProfileUpdated(employee);

            default -> throw new IllegalArgumentException(
                "Invalid notification operation");
        };
    }

    // ==========================================
    // 1-7. WORKING HOURS - ALL DAYS
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "MONDAY, Pazartesi",

        "TUESDAY, Sali",

        "WEDNESDAY, Carsamba",

        "THURSDAY, Persembe",

        "FRIDAY, Cuma",

        "SATURDAY, Cumartesi",

        "SUNDAY, Pazar"
    })
    void shouldNotifyWorkingHoursForEveryDay(

            DayOfWeek day,

            String turkishDay) {

        when(workingHours.getDayOfWeek())
            .thenReturn(day);

        boolean result = employeeNotificationService

            .notifyWorkingHoursUpdated(workingHours);

        assertTrue(result);

        verifyNotification(

            NotificationType
                .EMPLOYEE_WORKING_HOURS_UPDATED,

            "Mesai saatleriniz guncellendi",

            turkishDay
                + " gunu mesai saatleriniz "
                + "09:00 - 18:00 olarak guncellendi.",

            NotificationReferenceType
                .EMPLOYEE_WORKING_HOURS,

            WORKING_HOURS_ID);
    }

    // ==========================================
    // 8. DAY OFF NOTIFICATION
    // ==========================================

    @Test
    void shouldNotifyWhenDayIsClosed() {

        when(workingHours.isWorkingDay())
            .thenReturn(false);

        when(workingHours.getStartTime())
            .thenReturn(null);

        when(workingHours.getEndTime())
            .thenReturn(null);

        boolean result = employeeNotificationService

            .notifyWorkingHoursUpdated(workingHours);

        assertTrue(result);

        verifyNotification(

            NotificationType
                .EMPLOYEE_WORKING_HOURS_UPDATED,

            "Mesai saatleriniz guncellendi",

            "Pazartesi gunu tatil olarak belirlendi.",

            NotificationReferenceType
                .EMPLOYEE_WORKING_HOURS,

            WORKING_HOURS_ID);
    }

    // ==========================================
    // 9. WEEKLY SCHEDULE
    // ==========================================

    @Test
    void shouldNotifyWeeklyScheduleUpdated() {

        boolean result = employeeNotificationService

            .notifyWeeklyScheduleUpdated(employee);

        assertTrue(result);

        verifyNotification(

            NotificationType
                .EMPLOYEE_WORKING_HOURS_UPDATED,

            "Haftalik mesai programiniz guncellendi",

            "Haftalik calisma programiniz "
                + "isletme sahibi tarafindan guncellendi. "
                + "Yeni programinizi kontrol edebilirsiniz.",

            NotificationReferenceType.EMPLOYEE,

            EMPLOYEE_ID);
    }

    // ==========================================
    // 10-13. LEAVE CREATED - ALL TYPES
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "ANNUAL_LEAVE, Yillik izin",

        "SICK_LEAVE, Hastalik izni",

        "PERSONAL_LEAVE, Kisisel izin",

        "HOURLY_LEAVE, Saatlik izin"
    })
    void shouldNotifyLeaveCreatedForEveryType(

            LeaveType leaveType,

            String turkishLeaveType) {

        when(leave.getLeaveType())
            .thenReturn(leaveType);

        boolean result = employeeNotificationService

            .notifyLeaveCreated(leave);

        assertTrue(result);

        verifyNotification(

            NotificationType.EMPLOYEE_LEAVE_CREATED,

            "Yeni izin tanimlandi",

            "10.12.2026 09:00 - 12.12.2026 18:00 "
                + "tarihleri arasinda "
                + turkishLeaveType
                + " tanimlandi.",

            NotificationReferenceType.EMPLOYEE_LEAVE,

            LEAVE_ID);

        // Ozel izin gerekcesi okunmamali.

        verify(leave, never()).getReason();
    }

    // ==========================================
    // 14-17. LEAVE UPDATED - ALL TYPES
    // ==========================================

    @ParameterizedTest
    @CsvSource({

        "ANNUAL_LEAVE, Yillik izin",

        "SICK_LEAVE, Hastalik izni",

        "PERSONAL_LEAVE, Kisisel izin",

        "HOURLY_LEAVE, Saatlik izin"
    })
    void shouldNotifyLeaveUpdatedForEveryType(

            LeaveType leaveType,

            String turkishLeaveType) {

        when(leave.getLeaveType())
            .thenReturn(leaveType);

        boolean result = employeeNotificationService

            .notifyLeaveUpdated(leave);

        assertTrue(result);

        verifyNotification(

            NotificationType.EMPLOYEE_LEAVE_UPDATED,

            "Izin bilgileriniz guncellendi",

            "Izin bilgileriniz guncellendi. "
                + "Yeni izin araligi: "
                + "10.12.2026 09:00 - 12.12.2026 18:00"
                + ". Izin tipi: "
                + turkishLeaveType
                + ".",

            NotificationReferenceType.EMPLOYEE_LEAVE,

            LEAVE_ID);

        verify(leave, never()).getReason();
    }

    // ==========================================
    // 18. LEAVE DELETED
    // ==========================================

    @Test
    void shouldNotifyLeaveDeleted() {

        boolean result = employeeNotificationService

            .notifyLeaveDeleted(leave);

        assertTrue(result);

        verifyNotification(

            NotificationType.EMPLOYEE_LEAVE_DELETED,

            "Izniniz kaldirildi",

            "10.12.2026 09:00 - 12.12.2026 18:00 "
                + "tarihleri arasindaki izniniz kaldirildi.",

            NotificationReferenceType.EMPLOYEE_LEAVE,

            LEAVE_ID);

        verify(leave, never()).getReason();
    }

    // ==========================================
    // 19. SERVICE ASSIGNED
    // ==========================================

    @Test
    void shouldNotifyServiceAssigned() {

        boolean result = employeeNotificationService

            .notifyServiceAssigned(

                employee,

                barberService);

        assertTrue(result);

        verifyNotification(

            NotificationType.EMPLOYEE_SERVICE_ASSIGNED,

            "Yeni hizmet atandi",

            "Sac Kesimi hizmeti size atandi.",

            NotificationReferenceType.BARBER_SERVICE,

            SERVICE_ID);
    }

    // ==========================================
    // 20. SERVICE REMOVED
    // ==========================================

    @Test
    void shouldNotifyServiceRemoved() {

        boolean result = employeeNotificationService

            .notifyServiceRemoved(

                employee,

                barberService);

        assertTrue(result);

        verifyNotification(

            NotificationType.EMPLOYEE_SERVICE_REMOVED,

            "Hizmet atamasi kaldirildi",

            "Sac Kesimi hizmeti hizmet listenizden kaldirildi.",

            NotificationReferenceType.BARBER_SERVICE,

            SERVICE_ID);
    }

    // ==========================================
    // 21. PROFILE UPDATED
    // ==========================================

    @Test
    void shouldNotifyProfileUpdated() {

        boolean result = employeeNotificationService

            .notifyProfileUpdated(employee);

        assertTrue(result);

        verifyNotification(

            NotificationType.EMPLOYEE_PROFILE_UPDATED,

            "Profil bilgileriniz guncellendi",

            "Profil bilgileriniz isletme sahibi "
                + "tarafindan guncellendi. "
                + "Yeni bilgilerinizi kontrol edebilirsiniz.",

            NotificationReferenceType.EMPLOYEE,

            EMPLOYEE_ID);
    }

    // ==========================================
    // 22. NULL EMPLOYEE
    // ==========================================

    @Test
    void shouldSkipWhenEmployeeIsNull() {

        boolean result = employeeNotificationService

            .notifyServiceAssigned(

                null,

                barberService);

        assertFalse(result);

        verifyNotificationNotCreated();
    }

    // ==========================================
    // 23. INACTIVE EMPLOYEE
    // ==========================================

    @Test
    void shouldSkipInactiveEmployee() {

        when(employee.isActive())
            .thenReturn(false);

        boolean result = employeeNotificationService

            .notifyProfileUpdated(employee);

        assertFalse(result);

        verifyNotificationNotCreated();
    }

    // ==========================================
    // 24. EMPLOYEE WITHOUT ACCOUNT
    // ==========================================

    @Test
    void shouldSkipEmployeeWithoutAccount() {

        when(employee.getUser())
            .thenReturn(null);

        boolean result = employeeNotificationService

            .notifyWeeklyScheduleUpdated(employee);

        assertFalse(result);

        verifyNotificationNotCreated();
    }

    // ==========================================
    // 25. NULL USER ID
    // ==========================================

    @Test
    void shouldSkipWhenUserIdIsNull() {

        when(employeeAccount.getId())
            .thenReturn(null);

        boolean result = employeeNotificationService

            .notifyProfileUpdated(employee);

        assertFalse(result);

        verifyNotificationNotCreated();
    }

    // ==========================================
    // 26-27. INVALID USER IDS
    // ==========================================

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void shouldSkipInvalidUserId(long userId) {

        when(employeeAccount.getId())
            .thenReturn(userId);

        boolean result = employeeNotificationService

            .notifyProfileUpdated(employee);

        assertFalse(result);

        verifyNotificationNotCreated();
    }

    // ==========================================
    // 28. INACTIVE ACCOUNT
    // ==========================================

    @Test
    void shouldSkipInactiveAccount() {

        when(employeeAccount.isActive())
            .thenReturn(false);

        boolean result = employeeNotificationService

            .notifyLeaveCreated(leave);

        assertFalse(result);

        verifyNotificationNotCreated();
    }

    // ==========================================
    // 29-31. INVALID ROLES
    // ==========================================

    @ParameterizedTest
    @ValueSource(strings = {

        "CUSTOMER",

        "BARBER_OWNER",

        "ADMIN"
    })
    void shouldSkipInvalidUserRole(String role) {

        when(employeeAccount.getRole())
            .thenReturn(role);

        boolean result = employeeNotificationService

            .notifyProfileUpdated(employee);

        assertFalse(result);

        verifyNotificationNotCreated();
    }

    // ==========================================
    // 32. NULL ROLE
    // ==========================================

    @Test
    void shouldSkipWhenRoleIsNull() {

        when(employeeAccount.getRole())
            .thenReturn(null);

        boolean result = employeeNotificationService

            .notifyProfileUpdated(employee);

        assertFalse(result);

        verifyNotificationNotCreated();
    }

    // ==========================================
    // 33-40. NOTIFICATION SERVICE RETURNS FALSE
    // ==========================================

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8})
    void shouldReturnFalseWhenNotificationNotCreated(

            int operation) {

        when(notificationService.createNotification(

                anyLong(),

                any(NotificationType.class),

                anyString(),

                anyString(),

                any(NotificationReferenceType.class),

                anyLong()))

            .thenReturn(false);

        boolean result = executeNotification(operation);

        assertFalse(result);

        verify(notificationService, times(1))

            .createNotification(

                eq(USER_ID),

                any(NotificationType.class),

                anyString(),

                anyString(),

                any(NotificationReferenceType.class),

                anyLong());

        verifyNoMoreInteractions(notificationService);
    }

    // ==========================================
    // 41-45. EXCEPTION PROPAGATION
    // ==========================================

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3, 6, 8})
    void shouldPropagateNotificationException(

            int operation) {

        RuntimeException expectedException =

            new RuntimeException(
                "Notification database error");

        when(notificationService.createNotification(

                anyLong(),

                any(NotificationType.class),

                anyString(),

                anyString(),

                any(NotificationReferenceType.class),

                anyLong()))

            .thenThrow(expectedException);

        RuntimeException actualException =

            assertThrows(

                RuntimeException.class,

                () -> executeNotification(operation));

        assertSame(

            expectedException,

            actualException);

        verify(notificationService, times(1))

            .createNotification(

                eq(USER_ID),

                any(NotificationType.class),

                anyString(),

                anyString(),

                any(NotificationReferenceType.class),

                anyLong());

        verifyNoMoreInteractions(notificationService);
    }
}