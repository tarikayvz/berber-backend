package com.berberapp.service;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import com.berberapp.dto.*;
import com.berberapp.entity.*;
import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.EmployeeWorkStatus;
import com.berberapp.enums.LeaveType;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.exception.UnauthorizedException;
import com.berberapp.exception.ForbiddenException;
import com.berberapp.projection.EmployeeAppointmentStatisticsProjection;
import com.berberapp.projection.EmployeeDailyStatisticsProjection;
import com.berberapp.repository.*;
import com.berberapp.security.AuthenticatedUserPrincipal;
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EmployeeDashboardServiceTest {
    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");
    private static final Long USER_ID = 10L;
    private static final Long EMPLOYEE_ID = 20L;
    private static final Long SHOP_ID = 30L;
    private static final String EMAIL =
            "employee@test.com";
    private static final LocalDateTime DEFAULT_NOW =
            LocalDateTime.of(2026, 11, 26, 12, 0);
    @Mock
    private UserRepository userRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private AppointmentRepository appointmentRepository;
    @Mock
    private EmployeeWorkingHoursRepository
            workingHoursRepository;
    @Mock
    private EmployeeServiceAssignmentRepository
            assignmentRepository;
    @Mock
    private EmployeeLeaveRepository leaveRepository;
    @Mock
    private NotificationService notificationService;

    @Mock
    private EmployeeLeaveRequestRepository leaveRequestRepository;
    private EmployeeDashboardService dashboardService;
    private AuthenticatedUserPrincipal principal;
    private User user;
    private Employee employee;
    private BarberShop shop;
    // ==========================================
    // SETUP
    // ==========================================
    @BeforeEach
    void setUp() {
        user = mock(User.class);
        employee = mock(Employee.class);
        shop = mock(BarberShop.class);
        principal = new AuthenticatedUserPrincipal(
                USER_ID,
                EMAIL,
                "EMPLOYEE",
                0L
        );
        setTime(DEFAULT_NOW);
    }
    // ==========================================
    // HELPER METHODS
    // ==========================================
    private void setTime(LocalDateTime now) {
        Clock clock = Clock.fixed(
                now.atZone(ZONE_ID).toInstant(),
                ZONE_ID
        );
        dashboardService = new EmployeeDashboardService(
                userRepository,
                employeeRepository,
                appointmentRepository,
                workingHoursRepository,
                assignmentRepository,
                leaveRepository,
                notificationService,
                clock,
               leaveRequestRepository
        );
    }
    private void prepareValidUser() {
        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(USER_ID);
        when(user.getEmail()).thenReturn(EMAIL);
        when(user.getTokenVersion()).thenReturn(0L);
        when(user.isActive()).thenReturn(true);
        when(user.getRole()).thenReturn("EMPLOYEE");
        when(user.isPasswordChangeRequired())
                .thenReturn(false);
    }
    private void prepareValidEmployee() {
        prepareValidUser();
        when(employeeRepository.findByUserId(USER_ID))
                .thenReturn(Optional.of(employee));
        when(employee.isActive()).thenReturn(true);
        when(employee.getUser()).thenReturn(user);
        when(employee.getId()).thenReturn(EMPLOYEE_ID);
    }
    private void prepareDashboard() {
        prepareValidEmployee();
        when(employee.getName())
                .thenReturn("Mehmet Yilmaz");
        when(employee.getSpecialization())
                .thenReturn("Sac Kesimi");
        when(employee.getBarberShop())
                .thenReturn(shop);
        when(shop.getId()).thenReturn(SHOP_ID);
        when(shop.getName())
                .thenReturn("Elite Premium Barber");
        NotificationUnreadCountResponse notificationResponse =
                mock(NotificationUnreadCountResponse.class);
        when(notificationService.getUnreadCount(EMAIL))
                .thenReturn(notificationResponse);
    }
    private EmployeeWorkingHours createWorkingHours(
            boolean workingDay,
            LocalTime startTime,
            LocalTime endTime) {
        EmployeeWorkingHours hours =
                new EmployeeWorkingHours();
        hours.setWorkingDay(workingDay);
        hours.setStartTime(startTime);
        hours.setEndTime(endTime);
        return hours;
    }
    private EmployeeLeave createLeave(
            LocalDateTime start,
            LocalDateTime end) {
        EmployeeLeave leave = new EmployeeLeave();
        leave.setEmployee(employee);
        leave.setLeaveType(LeaveType.HOURLY_LEAVE);
        leave.setStartDateTime(start);
        leave.setEndDateTime(end);
        leave.setReason("Test izni");
        return leave;
    }
    private EmployeeAppointmentStatisticsProjection
            createStatistics() {
        EmployeeAppointmentStatisticsProjection projection =
                mock(EmployeeAppointmentStatisticsProjection.class);
        when(projection.getTotalAppointments())
                .thenReturn(10L);
        when(projection.getPendingAppointments())
                .thenReturn(2L);
        when(projection.getConfirmedAppointments())
                .thenReturn(2L);
        when(projection.getInProgressAppointments())
                .thenReturn(1L);
        when(projection.getCompletedAppointments())
                .thenReturn(2L);
        when(projection.getCancelledAppointments())
                .thenReturn(1L);
        when(projection.getRejectedAppointments())
                .thenReturn(1L);
        when(projection.getNoShowAppointments())
                .thenReturn(1L);
        when(projection.getExpectedRevenue())
                .thenReturn(new BigDecimal("2450.00"));
        when(projection.getCompletedRevenue())
                .thenReturn(new BigDecimal("700.00"));
        return projection;
    }
    // ==========================================
    // 1. PRINCIPAL AND IDENTITY TESTS
    // 10 TESTS
    // ==========================================
    @Test
    void shouldRejectNullPrincipal() {
        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> dashboardService
                                .getDailyStatistics(null)
                );
        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode()
        );
        verifyNoInteractions(userRepository);
    }
    @ParameterizedTest
    @ValueSource(longs = {0L, -1L, -100L})
    void shouldRejectInvalidUserId(long invalidId) {
        AuthenticatedUserPrincipal invalidPrincipal =
                new AuthenticatedUserPrincipal(
                        invalidId,
                        EMAIL,
                        "EMPLOYEE",
                        0L
                );
        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> dashboardService
                                .getDailyStatistics(invalidPrincipal)
                );
        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode()
        );
    }
    @Test
    void shouldRejectNullUserId() {
        AuthenticatedUserPrincipal invalidPrincipal =
                mock(AuthenticatedUserPrincipal.class);
        when(invalidPrincipal.getUserId())
                .thenReturn(null);
        assertThrows(
                UnauthorizedException.class,
                () -> dashboardService
                        .getDailyStatistics(invalidPrincipal)
        );
    }
    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void shouldRejectInvalidEmail(String email) {
        AuthenticatedUserPrincipal invalidPrincipal =
                mock(AuthenticatedUserPrincipal.class);
        when(invalidPrincipal.getUserId())
                .thenReturn(USER_ID);
        when(invalidPrincipal.getUsername())
                .thenReturn(email);
        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> dashboardService
                                .getDailyStatistics(invalidPrincipal)
                );
        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode()
        );
    }
    @Test
    void shouldRejectMissingUser() {
        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.empty());
        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> dashboardService
                                .getDailyStatistics(principal)
                );
        assertEquals(
                "USER_NOT_FOUND",
                exception.getCode()
        );
    }
    @Test
    void shouldRejectMismatchedEmail() {
        when(userRepository.findById(USER_ID))
                .thenReturn(Optional.of(user));
        when(user.getId()).thenReturn(USER_ID);
        when(user.getEmail())
                .thenReturn("other@test.com");
        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> dashboardService
                                .getDailyStatistics(principal)
                );
        assertEquals(
                "INVALID_AUTHENTICATED_USER",
                exception.getCode()
        );
    }
    // ==========================================
    // 2. ACCOUNT AND EMPLOYEE SECURITY
    // 6 TESTS
    // ==========================================
    @Test
    void shouldRejectOldTokenVersion() {
        prepareValidUser();
        when(user.getTokenVersion()).thenReturn(1L);
        UnauthorizedException exception =
                assertThrows(
                        UnauthorizedException.class,
                        () -> dashboardService
                                .getDailyStatistics(principal)
                );
        assertEquals(
                "TOKEN_VERSION_MISMATCH",
                exception.getCode()
        );
        verifyNoInteractions(appointmentRepository);
    }
    @Test
    void shouldRejectInactiveAccount() {
        prepareValidUser();
        when(user.isActive()).thenReturn(false);
        ForbiddenException exception =
                assertThrows(
                        ForbiddenException.class,
                        () -> dashboardService
                                .getDailyStatistics(principal)
                );
        assertEquals(
                "ACCOUNT_INACTIVE",
                exception.getCode()
        );
    }
    @Test
    void shouldRejectNonEmployeeRole() {
        prepareValidUser();
        when(user.getRole()).thenReturn("CUSTOMER");
        ForbiddenException exception =
                assertThrows(
                        ForbiddenException.class,
                        () -> dashboardService
                                .getDailyStatistics(principal)
                );
        assertEquals(
                "EMPLOYEE_ROLE_REQUIRED",
                exception.getCode()
        );
    }
    @Test
    void shouldRejectRequiredPasswordChange() {
        prepareValidUser();
        when(user.isPasswordChangeRequired())
                .thenReturn(true);
        ForbiddenException exception =
                assertThrows(
                        ForbiddenException.class,
                        () -> dashboardService
                                .getDailyStatistics(principal)
                );
        assertEquals(
                "PASSWORD_CHANGE_REQUIRED",
                exception.getCode()
        );
    }
    @Test
    void shouldRejectUnlinkedEmployee() {
        prepareValidUser();
        when(employeeRepository.findByUserId(USER_ID))
                .thenReturn(Optional.empty());
        ForbiddenException exception =
                assertThrows(
                        ForbiddenException.class,
                        () -> dashboardService
                                .getDailyStatistics(principal)
                );
        assertEquals(
                "EMPLOYEE_ACCOUNT_NOT_LINKED",
                exception.getCode()
        );
    }
    @Test
    void shouldRejectInactiveEmployee() {
        prepareValidEmployee();
        when(employee.isActive()).thenReturn(false);
        ForbiddenException exception =
                assertThrows(
                        ForbiddenException.class,
                        () -> dashboardService
                                .getDailyStatistics(principal)
                );
        assertEquals(
                "EMPLOYEE_INACTIVE",
                exception.getCode()
        );
    }
    // ==========================================
    // 3. DAILY STATISTICS
    // 5 TESTS
    // ==========================================
    @Test
    void shouldReturnDailyAppointmentCounts() {
        prepareValidEmployee();
        EmployeeAppointmentStatisticsProjection projection =
                createStatistics();
        when(appointmentRepository
                .findEmployeeAppointmentStatistics(
                        eq(EMPLOYEE_ID),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class)
                ))
                .thenReturn(projection);
        EmployeeAppointmentStatisticsResponse response =
                dashboardService.getDailyStatistics(principal);
        assertEquals(10L, response.getTotalAppointments());
        assertEquals(2L, response.getPendingAppointments());
        assertEquals(2L, response.getConfirmedAppointments());
        assertEquals(1L, response.getInProgressAppointments());
        assertEquals(2L, response.getCompletedAppointments());
        assertEquals(1L, response.getCancelledAppointments());
        assertEquals(1L, response.getRejectedAppointments());
        assertEquals(1L, response.getNoShowAppointments());
    }
    @Test
    void shouldReturnDailyRevenue() {
        prepareValidEmployee();
        EmployeeAppointmentStatisticsProjection projection =
                createStatistics();
        when(appointmentRepository
                .findEmployeeAppointmentStatistics(
                        eq(EMPLOYEE_ID),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class)
                ))
                .thenReturn(projection);
        EmployeeAppointmentStatisticsResponse response =
                dashboardService.getDailyStatistics(principal);
        assertEquals(
                new BigDecimal("2450.00"),
                response.getExpectedRevenue()
        );
        assertEquals(
                new BigDecimal("700.00"),
                response.getCompletedRevenue()
        );
    }
    @Test
    void shouldReturnZeroForMissingStatistics() {
        prepareValidEmployee();
        EmployeeAppointmentStatisticsResponse response =
                dashboardService.getDailyStatistics(principal);
        assertEquals(0L, response.getTotalAppointments());
        assertEquals(
                BigDecimal.ZERO,
                response.getExpectedRevenue()
        );
        assertEquals(
                BigDecimal.ZERO,
                response.getCompletedRevenue()
        );
    }
    @Test
    void shouldUseCorrectDailyDateRange() {
        prepareValidEmployee();
        dashboardService.getDailyStatistics(principal);
        verify(appointmentRepository)
                .findEmployeeAppointmentStatistics(
                        EMPLOYEE_ID,
                        LocalDateTime.of(
                                2026, 11, 26, 0, 0
                        ),
                        LocalDateTime.of(
                                2026, 11, 27, 0, 0
                        )
                );
    }
    @Test
    void shouldOnlyQueryCurrentEmployeeStatistics() {
        prepareValidEmployee();
        dashboardService.getDailyStatistics(principal);
        verify(appointmentRepository)
                .findEmployeeAppointmentStatistics(
                        eq(EMPLOYEE_ID),
                        any(LocalDateTime.class),
                        any(LocalDateTime.class)
                );
        verifyNoMoreInteractions(appointmentRepository);
    }
    // ==========================================
    // 4. WEEKLY PERFORMANCE
    // 5 TESTS
    // ==========================================
    @Test
    void shouldStartWeekOnMonday() {
        prepareValidEmployee();
        EmployeePeriodPerformanceResponse response =
                dashboardService.getWeeklyPerformance(principal);
        assertEquals(
                DayOfWeek.MONDAY,
                response.getStartDate().getDayOfWeek()
        );
    }
    @Test
    void shouldEndWeekOnSunday() {
        prepareValidEmployee();
        EmployeePeriodPerformanceResponse response =
                dashboardService.getWeeklyPerformance(principal);
        assertEquals(
                DayOfWeek.SUNDAY,
                response.getEndDate().getDayOfWeek()
        );
    }
    @Test
    void shouldReturnSevenDailyRecords() {
        prepareValidEmployee();
        EmployeePeriodPerformanceResponse response =
                dashboardService.getWeeklyPerformance(principal);
        assertEquals(
                7,
                response.getDailyPerformance().size()
        );
    }
    @Test
    void shouldFillMissingWeekDaysWithZero() {
        prepareValidEmployee();
        EmployeeDailyStatisticsProjection projection =
                mock(EmployeeDailyStatisticsProjection.class);
        when(projection.getDate())
                .thenReturn(LocalDate.of(2026, 11, 25));
        when(projection.getTotalAppointments())
                .thenReturn(8L);
        when(appointmentRepository.findEmployeeDailyStatistics(
                eq(EMPLOYEE_ID),
                any(LocalDateTime.class),
                any(LocalDateTime.class)
        )).thenReturn(List.of(projection));
        EmployeePeriodPerformanceResponse response =
                dashboardService.getWeeklyPerformance(principal);
        assertEquals(
                8L,
                response.getDailyPerformance()
                        .get(2)
                        .getTotalAppointments()
        );
        assertEquals(
                0L,
                response.getDailyPerformance()
                        .get(0)
                        .getTotalAppointments()
        );
        assertEquals(
                0L,
                response.getDailyPerformance()
                        .get(6)
                        .getTotalAppointments()
        );
    }
    @Test
    void shouldHandleWeekCrossingYearBoundary() {
        setTime(LocalDateTime.of(
                2027, 1, 1, 12, 0
        ));
        prepareValidEmployee();
        EmployeePeriodPerformanceResponse response =
                dashboardService.getWeeklyPerformance(principal);
        assertEquals(
                LocalDate.of(2026, 12, 28),
                response.getStartDate()
        );
        assertEquals(
                LocalDate.of(2027, 1, 3),
                response.getEndDate()
        );
    }
    // ==========================================
    // 5. MONTHLY PERFORMANCE
    // 6 TESTS
    // ==========================================
    @ParameterizedTest
    @CsvSource({
            "2026, 2, 28",
            "2028, 2, 29",
            "2026, 4, 30",
            "2026, 1, 31"
    })
    void shouldReturnCorrectMonthLength(
            int year,
            int month,
            int expectedDays) {
        setTime(LocalDateTime.of(
                year, month, 15, 12, 0
        ));
        prepareValidEmployee();
        EmployeePeriodPerformanceResponse response =
                dashboardService.getMonthlyPerformance(principal);
        assertEquals(
                expectedDays,
                response.getDailyPerformance().size()
        );
        assertEquals(
                LocalDate.of(year, month, 1),
                response.getStartDate()
        );
        assertEquals(
                LocalDate.of(year, month, expectedDays),
                response.getEndDate()
        );
    }
    @Test
    void shouldUseExclusiveNextMonthBoundary() {
        prepareValidEmployee();
        dashboardService.getMonthlyPerformance(principal);
        verify(appointmentRepository)
                .findEmployeeAppointmentStatistics(
                        EMPLOYEE_ID,
                        LocalDateTime.of(
                                2026, 11, 1, 0, 0
                        ),
                        LocalDateTime.of(
                                2026, 12, 1, 0, 0
                        )
                );
        verify(appointmentRepository)
                .findEmployeeDailyStatistics(
                        EMPLOYEE_ID,
                        LocalDateTime.of(
                                2026, 11, 1, 0, 0
                        ),
                        LocalDateTime.of(
                                2026, 12, 1, 0, 0
                        )
                );
    }
    @Test
    void shouldReturnMonthlyDaysInAscendingOrder() {
        prepareValidEmployee();
        EmployeePeriodPerformanceResponse response =
                dashboardService.getMonthlyPerformance(principal);
        for (int i = 0;
                i < response.getDailyPerformance().size();
                i++) {
            assertEquals(
                    LocalDate.of(2026, 11, i + 1),
                    response.getDailyPerformance()
                            .get(i)
                            .getDate()
            );
        }
    }
    // ==========================================
    // 6. WORK STATUS
    // 12 TESTS
    // ==========================================
    @ParameterizedTest
    @CsvSource({
            "08:59, BEFORE_SHIFT",
            "09:00, WORKING",
            "09:01, WORKING",
            "12:00, WORKING",
            "17:59, WORKING",
            "18:00, AFTER_SHIFT",
            "19:00, AFTER_SHIFT"
    })
    void shouldCalculateWorkStatus(
            String time,
            EmployeeWorkStatus expectedStatus) {
        LocalDateTime now = LocalDateTime.of(
                DEFAULT_NOW.toLocalDate(),
                LocalTime.parse(time)
        );
        setTime(now);
        prepareDashboard();
        EmployeeWorkingHours hours =
                createWorkingHours(
                        true,
                        LocalTime.of(9, 0),
                        LocalTime.of(18, 0)
                );
        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID,
                        now.getDayOfWeek()
                ))
                .thenReturn(Optional.of(hours));
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                expectedStatus,
                response.getWorkStatus().getStatus()
        );
        assertTrue(
                response.getWorkStatus()
                        .isScheduleConfigured()
        );
    }
    @Test
    void shouldReturnNotConfiguredWithoutSchedule() {
        prepareDashboard();
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                EmployeeWorkStatus.NOT_CONFIGURED,
                response.getWorkStatus().getStatus()
        );
        assertFalse(
                response.getWorkStatus()
                        .isScheduleConfigured()
        );
    }
    @Test
    void shouldReturnDayOff() {
        prepareDashboard();
        EmployeeWorkingHours hours =
                createWorkingHours(
                        false,
                        null,
                        null
                );
        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID,
                        DEFAULT_NOW.getDayOfWeek()
                ))
                .thenReturn(Optional.of(hours));
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                EmployeeWorkStatus.DAY_OFF,
                response.getWorkStatus().getStatus()
        );
    }
    @Test
    void shouldReturnNotConfiguredForMissingStartTime() {
        prepareDashboard();
        EmployeeWorkingHours hours =
                createWorkingHours(
                        true,
                        null,
                        LocalTime.of(18, 0)
                );
        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID,
                        DEFAULT_NOW.getDayOfWeek()
                ))
                .thenReturn(Optional.of(hours));
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                EmployeeWorkStatus.NOT_CONFIGURED,
                response.getWorkStatus().getStatus()
        );
    }
    @Test
    void shouldReturnNotConfiguredForInvalidShift() {
        prepareDashboard();
        EmployeeWorkingHours hours =
                createWorkingHours(
                        true,
                        LocalTime.of(18, 0),
                        LocalTime.of(9, 0)
                );
        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID,
                        DEFAULT_NOW.getDayOfWeek()
                ))
                .thenReturn(Optional.of(hours));
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                EmployeeWorkStatus.NOT_CONFIGURED,
                response.getWorkStatus().getStatus()
        );
    }
    @Test
    void shouldPrioritizeCurrentLeaveOverWorkingHours() {
        prepareDashboard();
        EmployeeWorkingHours hours =
                createWorkingHours(
                        true,
                        LocalTime.of(9, 0),
                        LocalTime.of(18, 0)
                );
        EmployeeLeave leave = createLeave(
                DEFAULT_NOW.minusHours(1),
                DEFAULT_NOW.plusHours(1)
        );
        when(workingHoursRepository
                .findByEmployeeIdAndDayOfWeek(
                        EMPLOYEE_ID,
                        DEFAULT_NOW.getDayOfWeek()
                ))
                .thenReturn(Optional.of(hours));
        when(leaveRepository.findCurrentLeaves(
                EMPLOYEE_ID,
                DEFAULT_NOW
        )).thenReturn(List.of(leave));
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                EmployeeWorkStatus.ON_LEAVE,
                response.getWorkStatus().getStatus()
        );
    }
    // ==========================================
    // 7. SERVICE STATISTICS
    // 4 TESTS
    // ==========================================
    @ParameterizedTest
    @CsvSource({
            "7, 5, 2",
            "5, 5, 0",
            "5, 0, 5",
            "0, 0, 0"
    })
    void shouldReturnServiceStatistics(
            long total,
            long active,
            long inactive) {
        prepareDashboard();
        when(assignmentRepository
                .countByEmployeeId(EMPLOYEE_ID))
                .thenReturn(total);
        when(assignmentRepository
                .countByEmployeeIdAndServiceActiveTrue(
                        EMPLOYEE_ID
                ))
                .thenReturn(active);
        when(assignmentRepository
                .countByEmployeeIdAndServiceActiveFalse(
                        EMPLOYEE_ID
                ))
                .thenReturn(inactive);
        EmployeeServiceStatisticsResponse response =
                dashboardService.getDashboard(principal)
                        .getServiceStatistics();
        assertEquals(
                total,
                response.getTotalServices()
        );
        assertEquals(
                active,
                response.getActiveServices()
        );
        assertEquals(
                inactive,
                response.getInactiveServices()
        );
    }
    // ==========================================
    // 8. UPCOMING APPOINTMENTS
    // 3 TESTS
    // ==========================================
    @Test
    void shouldReturnEmptyUpcomingAppointments() {
        prepareDashboard();
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertTrue(
                response.getUpcomingAppointments()
                        .isEmpty()
        );
    }
    @Test
    void shouldRequestOnlyFiveUpcomingAppointments() {
        prepareDashboard();
        dashboardService.getDashboard(principal);
        verify(appointmentRepository)
                .findUpcomingEmployeeAppointments(
                        EMPLOYEE_ID,
                        DEFAULT_NOW,
                        List.of(
                                AppointmentStatus.PENDING,
                                AppointmentStatus.CONFIRMED
                        ),
                        PageRequest.of(0, 5)
                );
    }
    @Test
    void shouldMapUpcomingAppointmentToResponse() {
        prepareDashboard();
        Appointment appointment =
                mock(Appointment.class);
        User customer = mock(User.class);
        BarberService barberService =
                mock(BarberService.class);
        when(appointment.getId()).thenReturn(100L);
        when(appointment.getCustomer())
                .thenReturn(customer);
        when(appointment.getEmployee())
                .thenReturn(employee);
        when(appointment.getBarberShop())
                .thenReturn(shop);
        when(appointment.getService())
                .thenReturn(barberService);
        when(appointment.getStatus())
                .thenReturn(AppointmentStatus.CONFIRMED);
        when(appointment.getStartDateTime())
                .thenReturn(DEFAULT_NOW.plusHours(1));
        when(appointment.getServiceName())
                .thenReturn("Sac Kesimi");
        when(appointment.getTotalPrice())
                .thenReturn(new BigDecimal("350.00"));
        when(appointmentRepository
                .findUpcomingEmployeeAppointments(
                        eq(EMPLOYEE_ID),
                        eq(DEFAULT_NOW),
                        anyList(),
                        eq(PageRequest.of(0, 5))
                ))
                .thenReturn(List.of(appointment));
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                1,
                response.getUpcomingAppointments().size()
        );
        EmployeeAppointmentResponse result =
                response.getUpcomingAppointments().get(0);
        assertEquals(100L, result.getId());
        assertEquals(
                AppointmentStatus.CONFIRMED,
                result.getStatus()
        );
        assertEquals(
                "Sac Kesimi",
                result.getServiceName()
        );
        assertEquals(
                new BigDecimal("350.00"),
                result.getTotalPrice()
        );
    }
    // ==========================================
    // 9. LEAVE STATISTICS
    // 4 TESTS
    // ==========================================
    @Test
    void shouldReturnEmptyCurrentLeaves() {
        prepareDashboard();
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertTrue(
                response.getCurrentLeaves().isEmpty()
        );
    }
    @Test
    void shouldReturnNullWhenNextLeaveDoesNotExist() {
        prepareDashboard();
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertNull(response.getNextLeave());
    }
    @Test
    void shouldReturnCurrentLeave() {
        prepareDashboard();
        EmployeeLeave leave = createLeave(
                DEFAULT_NOW.minusHours(1),
                DEFAULT_NOW.plusHours(2)
        );
        when(leaveRepository.findCurrentLeaves(
                EMPLOYEE_ID,
                DEFAULT_NOW
        )).thenReturn(List.of(leave));
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                1,
                response.getCurrentLeaves().size()
        );
        assertEquals(
                "CURRENT",
                response.getCurrentLeaves()
                        .get(0)
                        .getStatus()
        );
    }
    @Test
    void shouldReturnNextUpcomingLeave() {
        prepareDashboard();
        EmployeeLeave leave = createLeave(
                DEFAULT_NOW.plusDays(1),
                DEFAULT_NOW.plusDays(2)
        );
        when(leaveRepository
                .findFirstByEmployeeIdAndStartDateTimeAfterOrderByStartDateTimeAscIdAsc(
                        EMPLOYEE_ID,
                        DEFAULT_NOW
                ))
                .thenReturn(Optional.of(leave));
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertNotNull(response.getNextLeave());
        assertEquals(
                "UPCOMING",
                response.getNextLeave().getStatus()
        );
        assertEquals(
                DEFAULT_NOW.plusDays(1),
                response.getNextLeave().getStartDateTime()
        );
    }
    // ==========================================
    // 10. NOTIFICATIONS
    // 2 TESTS
    // ==========================================
    @ParameterizedTest
    @ValueSource(longs = {0L, 15L})
    void shouldReturnUnreadNotificationCount(long count) {
        prepareDashboard();
        NotificationUnreadCountResponse notificationResponse =
                mock(NotificationUnreadCountResponse.class);
        when(notificationResponse.getUnreadCount())
                .thenReturn(count);
        when(notificationService.getUnreadCount(EMAIL))
                .thenReturn(notificationResponse);
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                count,
                response.getUnreadNotificationCount()
        );
        verify(notificationService).getUnreadCount(EMAIL);
    }
    // ==========================================
    // 11. MAIN DASHBOARD
    // 3 TESTS
    // ==========================================
    @Test
    void shouldReturnCorrectEmployeeProfile() {
        prepareDashboard();
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        EmployeeDashboardProfileResponse profile =
                response.getProfile();
        assertEquals(
                EMPLOYEE_ID,
                profile.getEmployeeId()
        );
        assertEquals(
                "Mehmet Yilmaz",
                profile.getEmployeeName()
        );
        assertEquals(
                "Sac Kesimi",
                profile.getSpecialization()
        );
        assertEquals(
                SHOP_ID,
                profile.getShopId()
        );
        assertEquals(
                "Elite Premium Barber",
                profile.getShopName()
        );
    }
    @Test
    void shouldReturnCorrectGeneratedAt() {
        prepareDashboard();
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertEquals(
                DEFAULT_NOW,
                response.getGeneratedAt()
        );
    }
    @Test
    void shouldReturnCompleteDashboardStructure() {
        prepareDashboard();
        EmployeeDashboardResponse response =
                dashboardService.getDashboard(principal);
        assertNotNull(response.getProfile());
        assertNotNull(response.getDailyStatistics());
        assertNotNull(response.getWeeklyPerformance());
        assertNotNull(response.getMonthlyPerformance());
        assertNotNull(response.getWorkStatus());
        assertNotNull(response.getServiceStatistics());
        assertNotNull(response.getUpcomingAppointments());
        assertNotNull(response.getCurrentLeaves());
        assertNotNull(response.getLeaveRequestStatistics());
        assertEquals(
                7,
                response.getWeeklyPerformance()
                        .getDailyPerformance()
                        .size()
        );
        assertEquals(
                30,
                response.getMonthlyPerformance()
                        .getDailyPerformance()
                        .size()
        );
    }

    // ==========================================
    // 12. LEAVE REQUEST STATISTICS - 6 TESTS
    // ==========================================

    @Test
    void shouldReturnAllLeaveRequestStatusCounts() {
        prepareDashboard();
        when(leaveRequestRepository.countRequestsByEmployeeGroupedByStatus(EMPLOYEE_ID))
                .thenReturn(List.of(
                        new Object[]{LeaveRequestStatus.PENDING, 3L},
                        new Object[]{LeaveRequestStatus.APPROVED, 5L},
                        new Object[]{LeaveRequestStatus.REJECTED, 2L},
                        new Object[]{LeaveRequestStatus.CANCELLED, 1L}));
        LeaveRequestStatisticsResponse result = dashboardService.getDashboard(principal)
                .getLeaveRequestStatistics();
        assertEquals(3L, result.getPendingRequests());
        assertEquals(5L, result.getApprovedRequests());
        assertEquals(2L, result.getRejectedRequests());
        assertEquals(1L, result.getCancelledRequests());
        assertEquals(11L, result.getTotalRequests());
    }

    @Test
    void shouldReturnZeroLeaveRequestCountsWhenEmpty() {
        prepareDashboard();
        when(leaveRequestRepository.countRequestsByEmployeeGroupedByStatus(EMPLOYEE_ID))
                .thenReturn(List.of());
        LeaveRequestStatisticsResponse result = dashboardService.getDashboard(principal)
                .getLeaveRequestStatistics();
        assertEquals(0L, result.getTotalRequests());
        assertEquals(0L, result.getPendingRequests());
        assertEquals(0L, result.getApprovedRequests());
        assertEquals(0L, result.getRejectedRequests());
        assertEquals(0L, result.getCancelledRequests());
    }

    @Test
    void shouldFillMissingLeaveRequestStatusesWithZero() {
        prepareDashboard();
        when(leaveRequestRepository.countRequestsByEmployeeGroupedByStatus(EMPLOYEE_ID))
                .thenReturn(List.<Object[]>of(new Object[]{LeaveRequestStatus.APPROVED, 4L}));
        LeaveRequestStatisticsResponse result = dashboardService.getDashboard(principal)
                .getLeaveRequestStatistics();
        assertEquals(4L, result.getTotalRequests());
        assertEquals(4L, result.getApprovedRequests());
        assertEquals(0L, result.getPendingRequests());
        assertEquals(0L, result.getRejectedRequests());
        assertEquals(0L, result.getCancelledRequests());
    }

    @Test
    void shouldCalculateTotalLeaveRequestsFromAllStatuses() {
        prepareDashboard();
        when(leaveRequestRepository.countRequestsByEmployeeGroupedByStatus(EMPLOYEE_ID))
                .thenReturn(List.of(
                        new Object[]{LeaveRequestStatus.CANCELLED, 7L},
                        new Object[]{LeaveRequestStatus.PENDING, 12L},
                        new Object[]{LeaveRequestStatus.REJECTED, 4L},
                        new Object[]{LeaveRequestStatus.APPROVED, 20L}));
        assertEquals(43L, dashboardService.getDashboard(principal)
                .getLeaveRequestStatistics().getTotalRequests());
    }

    @Test
    void shouldOnlyQueryCurrentEmployeeLeaveRequestStatistics() {
        prepareDashboard();
        dashboardService.getDashboard(principal);
        verify(leaveRequestRepository).countRequestsByEmployeeGroupedByStatus(EMPLOYEE_ID);
        verifyNoMoreInteractions(leaveRequestRepository);
    }

    @Test
    void shouldNotQueryLeaveRequestStatisticsForInactiveEmployee() {
        prepareValidEmployee();
        when(employee.isActive()).thenReturn(false);
        ForbiddenException exception = assertThrows(ForbiddenException.class,
                () -> dashboardService.getDashboard(principal));
        assertEquals("EMPLOYEE_INACTIVE", exception.getCode());
        verifyNoInteractions(leaveRequestRepository);
    }
}
