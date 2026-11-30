package com.berberapp.service;

import com.berberapp.dto.LeaveRequestStatisticsResponse;
import com.berberapp.repository.EmployeeLeaveRequestRepository;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

import java.time.Clock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;

import com.berberapp.dto.EmployeeDashboardResponse;
import com.berberapp.dto.EmployeeDashboardProfileResponse;
import com.berberapp.dto.EmployeeAppointmentStatisticsResponse;
import com.berberapp.dto.EmployeeDailyPerformanceResponse;
import com.berberapp.dto.EmployeePeriodPerformanceResponse;
import com.berberapp.dto.EmployeeWorkStatusResponse;
import com.berberapp.dto.EmployeeServiceStatisticsResponse;
import com.berberapp.dto.EmployeeAppointmentResponse;
import com.berberapp.dto.EmployeeOwnLeaveResponse;

import com.berberapp.entity.User;
import com.berberapp.entity.Employee;
import com.berberapp.entity.EmployeeWorkingHours;
import com.berberapp.entity.EmployeeLeave;

import com.berberapp.enums.AppointmentStatus;
import com.berberapp.enums.EmployeeWorkStatus;

import com.berberapp.exception.UnauthorizedException;
import com.berberapp.exception.ForbiddenException;

import com.berberapp.projection.EmployeeAppointmentStatisticsProjection;
import com.berberapp.projection.EmployeeDailyStatisticsProjection;

import com.berberapp.repository.UserRepository;
import com.berberapp.repository.EmployeeRepository;
import com.berberapp.repository.AppointmentRepository;
import com.berberapp.repository.EmployeeWorkingHoursRepository;
import com.berberapp.repository.EmployeeServiceAssignmentRepository;
import com.berberapp.repository.EmployeeLeaveRepository;

import com.berberapp.security.AuthenticatedUserPrincipal;

@Service
@Transactional(
        readOnly = true,
        isolation = Isolation.REPEATABLE_READ
)
public class EmployeeDashboardService {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    private static final int UPCOMING_APPOINTMENT_LIMIT = 5;

    private static final List<AppointmentStatus>
            UPCOMING_STATUSES = List.of(
                    AppointmentStatus.PENDING,
                    AppointmentStatus.CONFIRMED
            );

    private final EmployeeLeaveRequestRepository
            leaveRequestRepository;

    private final UserRepository userRepository;

    private final Clock clock;

    private final EmployeeRepository employeeRepository;

    private final AppointmentRepository appointmentRepository;

    private final EmployeeWorkingHoursRepository
            workingHoursRepository;

    private final EmployeeServiceAssignmentRepository
            assignmentRepository;

    private final EmployeeLeaveRepository leaveRepository;

    private final NotificationService notificationService;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeDashboardService(

            UserRepository userRepository,

            EmployeeRepository employeeRepository,

            AppointmentRepository appointmentRepository,

            EmployeeWorkingHoursRepository
                    workingHoursRepository,

            EmployeeServiceAssignmentRepository
                    assignmentRepository,

            EmployeeLeaveRepository leaveRepository,

            NotificationService notificationService,

            Clock clock,

            EmployeeLeaveRequestRepository leaveRequestRepository) {

        this.userRepository = userRepository;

        this.employeeRepository = employeeRepository;

        this.appointmentRepository =
                appointmentRepository;

        this.workingHoursRepository =
                workingHoursRepository;

        this.assignmentRepository =
                assignmentRepository;

        this.leaveRepository = leaveRepository;

        this.notificationService = notificationService;

        this.clock = clock;

        this.leaveRequestRepository = leaveRequestRepository;
    }

    // ==========================================
    // PRINCIPAL VALIDATION
    // ==========================================

    private void validatePrincipal(
            AuthenticatedUserPrincipal principal) {

        if (principal == null

                || principal.getUserId() == null

                || principal.getUserId() <= 0

                || principal.getUsername() == null

                || principal.getUsername().isBlank()

                || principal.getTokenVersion() < 0) {

            throw new UnauthorizedException(
                    "INVALID_AUTHENTICATED_USER",
                    "Kullanici kimligi gecersiz"
            );
        }
    }

    // ==========================================
    // CURRENT EMPLOYEE VALIDATION
    // ==========================================

    private Employee getCurrentEmployee(
            AuthenticatedUserPrincipal principal) {

        validatePrincipal(principal);

        User user = userRepository
                .findById(principal.getUserId())

                .orElseThrow(() ->
                        new UnauthorizedException(
                                "USER_NOT_FOUND",
                                "Kullanici bulunamadi"
                        )
                );

        if (!principal.getUserId().equals(user.getId())

                || !principal.getUsername()
                        .equals(user.getEmail())) {

            throw new UnauthorizedException(
                    "INVALID_AUTHENTICATED_USER",
                    "Kullanici kimligi gecersiz"
            );
        }

        if (principal.getTokenVersion()
                != user.getTokenVersion()) {

            throw new UnauthorizedException(
                    "TOKEN_VERSION_MISMATCH",
                    "Oturum gecersiz. Tekrar giris yapiniz"
            );
        }

        if (!user.isActive()) {

            throw new ForbiddenException(
                    "ACCOUNT_INACTIVE",
                    "Kullanici hesabi aktif degil"
            );
        }

        if (!"EMPLOYEE".equals(user.getRole())) {

            throw new ForbiddenException(
                    "EMPLOYEE_ROLE_REQUIRED",
                    "Bu islem icin calisan yetkisi gerekli"
            );
        }

        if (user.isPasswordChangeRequired()) {

            throw new ForbiddenException(
                    "PASSWORD_CHANGE_REQUIRED",
                    "Devam etmeden once sifrenizi degistirmelisiniz"
            );
        }

        Employee employee = employeeRepository
                .findByUserId(user.getId())

                .orElseThrow(() ->
                        new ForbiddenException(
                                "EMPLOYEE_ACCOUNT_NOT_LINKED",
                                "Hesap bir calisana bagli degil"
                        )
                );

        if (!employee.isActive()) {

            throw new ForbiddenException(
                    "EMPLOYEE_INACTIVE",
                    "Calisan aktif degil"
            );
        }

        if (employee.getUser() == null

                || !user.getId().equals(
                        employee.getUser().getId())) {

            throw new ForbiddenException(
                    "EMPLOYEE_ACCOUNT_MISMATCH",
                    "Calisan hesap bilgileri eslesmiyor"
            );
        }

        return employee;
    }

    // ==========================================
    // DATE AND TIME HELPERS
    // ==========================================

    private LocalDateTime getCurrentDateTime() {

        return LocalDateTime.now(
                clock.withZone(ZONE_ID)
        );
    }

    private LocalDate getWeekStart(LocalDate date) {

        return date.with(
                TemporalAdjusters.previousOrSame(
                        DayOfWeek.MONDAY
                )
        );
    }

    private LocalDate getWeekEnd(LocalDate date) {

        return getWeekStart(date).plusDays(6);
    }

    private LocalDate getMonthStart(LocalDate date) {

        return date.withDayOfMonth(1);
    }

    private LocalDate getMonthEnd(LocalDate date) {

        return date.with(
                TemporalAdjusters.lastDayOfMonth()
        );
    }

    // ==========================================
    // APPOINTMENT STATISTICS
    // ==========================================

    private EmployeeAppointmentStatisticsResponse
            buildAppointmentStatistics(

                    Long employeeId,

                    LocalDate startDate,

                    LocalDate endDate) {

        LocalDateTime startDateTime =
                startDate.atStartOfDay();

        LocalDateTime endDateTime =
                endDate.plusDays(1).atStartOfDay();

        EmployeeAppointmentStatisticsProjection
                projection = appointmentRepository
                        .findEmployeeAppointmentStatistics(
                                employeeId,
                                startDateTime,
                                endDateTime
                        );

        if (projection == null) {

            return new EmployeeAppointmentStatisticsResponse();
        }

        return new EmployeeAppointmentStatisticsResponse(
                projection
        );
    }

    // ==========================================
    // DAILY PERFORMANCE GRAPH
    // ==========================================

    private List<EmployeeDailyPerformanceResponse>
            buildDailyPerformance(

                    Long employeeId,

                    LocalDate startDate,

                    LocalDate endDate) {

        List<EmployeeDailyStatisticsProjection>
                projections = appointmentRepository
                        .findEmployeeDailyStatistics(
                                employeeId,
                                startDate.atStartOfDay(),
                                endDate.plusDays(1)
                                        .atStartOfDay()
                        );

        Map<LocalDate, EmployeeDailyPerformanceResponse>
                performanceMap = new HashMap<>();

        for (EmployeeDailyStatisticsProjection projection
                : projections) {

            EmployeeDailyPerformanceResponse response =
                    new EmployeeDailyPerformanceResponse(
                            projection
                    );

            performanceMap.put(
                    response.getDate(),
                    response
            );
        }

        List<EmployeeDailyPerformanceResponse>
                dailyPerformance = new ArrayList<>();

        LocalDate currentDate = startDate;

        while (!currentDate.isAfter(endDate)) {

            EmployeeDailyPerformanceResponse response =
                    performanceMap.get(currentDate);

            if (response == null) {

                response =
                        new EmployeeDailyPerformanceResponse(
                                currentDate
                        );
            }

            dailyPerformance.add(response);

            currentDate = currentDate.plusDays(1);
        }

        return dailyPerformance;
    }

    // ==========================================
    // PERIOD PERFORMANCE
    // ==========================================

    private EmployeePeriodPerformanceResponse
            buildPeriodPerformance(

                    Long employeeId,

                    LocalDate startDate,

                    LocalDate endDate) {

        EmployeeAppointmentStatisticsResponse statistics =
                buildAppointmentStatistics(
                        employeeId,
                        startDate,
                        endDate
                );

        List<EmployeeDailyPerformanceResponse>
                dailyPerformance = buildDailyPerformance(
                        employeeId,
                        startDate,
                        endDate
                );

        return new EmployeePeriodPerformanceResponse(
                startDate,
                endDate,
                statistics,
                dailyPerformance
        );
    }

    // ==========================================
    // EMPLOYEE WORK STATUS
    // ==========================================

    private EmployeeWorkStatusResponse buildWorkStatus(

            Long employeeId,

            LocalDateTime now,

            List<EmployeeLeave> currentLeaves) {

        LocalDate today = now.toLocalDate();

        LocalTime currentTime = now.toLocalTime();

        Optional<EmployeeWorkingHours> optionalHours =
                workingHoursRepository
                        .findByEmployeeIdAndDayOfWeek(
                                employeeId,
                                today.getDayOfWeek()
                        );

        boolean scheduleConfigured =
                optionalHours.isPresent();

        boolean workingDay = optionalHours
                .map(EmployeeWorkingHours::isWorkingDay)
                .orElse(false);

        LocalTime startTime = optionalHours
                .map(EmployeeWorkingHours::getStartTime)
                .orElse(null);

        LocalTime endTime = optionalHours
                .map(EmployeeWorkingHours::getEndTime)
                .orElse(null);

        EmployeeWorkStatus status;

        // Izin durumu her zaman onceliklidir.

        if (!currentLeaves.isEmpty()) {

            status = EmployeeWorkStatus.ON_LEAVE;

        } else if (!scheduleConfigured) {

            status = EmployeeWorkStatus.NOT_CONFIGURED;

        } else if (!workingDay) {

            status = EmployeeWorkStatus.DAY_OFF;

        } else if (startTime == null

                || endTime == null

                || !startTime.isBefore(endTime)) {

            status = EmployeeWorkStatus.NOT_CONFIGURED;

            scheduleConfigured = false;

        } else if (currentTime.isBefore(startTime)) {

            status = EmployeeWorkStatus.BEFORE_SHIFT;

        } else if (!currentTime.isBefore(endTime)) {

            status = EmployeeWorkStatus.AFTER_SHIFT;

        } else {

            status = EmployeeWorkStatus.WORKING;
        }

        return new EmployeeWorkStatusResponse(

                today,

                status,

                scheduleConfigured,

                workingDay,

                startTime,

                endTime
        );
    }

    // ==========================================
    // SERVICE STATISTICS
    // ==========================================

    private EmployeeServiceStatisticsResponse
            buildServiceStatistics(Long employeeId) {

        long totalServices = assignmentRepository
                .countByEmployeeId(employeeId);

        long activeServices = assignmentRepository
                .countByEmployeeIdAndServiceActiveTrue(
                        employeeId
                );

        long inactiveServices = assignmentRepository
                .countByEmployeeIdAndServiceActiveFalse(
                        employeeId
                );

        return new EmployeeServiceStatisticsResponse(

                totalServices,

                activeServices,

                inactiveServices
        );
    }

    // ==========================================
    // UPCOMING APPOINTMENTS
    // ==========================================

    private List<EmployeeAppointmentResponse>
            buildUpcomingAppointments(

                    Long employeeId,

                    LocalDateTime now) {

        return appointmentRepository
                .findUpcomingEmployeeAppointments(

                        employeeId,

                        now,

                        UPCOMING_STATUSES,

                        PageRequest.of(
                                0,
                                UPCOMING_APPOINTMENT_LIMIT
                        )
                )

                .stream()

                .map(EmployeeAppointmentResponse::new)

                .toList();
    }

    // ==========================================
    // NEXT LEAVE
    // ==========================================

    private EmployeeOwnLeaveResponse buildNextLeave(

            Long employeeId,

            LocalDateTime now) {

        return leaveRepository

                .findFirstByEmployeeIdAndStartDateTimeAfterOrderByStartDateTimeAscIdAsc(
                        employeeId,
                        now
                )

                .map(leave ->
                        new EmployeeOwnLeaveResponse(
                                leave,
                                now
                        )
                )

                .orElse(null);
    }

    // ==========================================
    // LEAVE REQUEST STATISTICS
    // ==========================================

    private LeaveRequestStatisticsResponse
            buildLeaveRequestStatistics(Long employeeId) {

        return LeaveRequestStatisticsResponse.fromGroupedResults(
                leaveRequestRepository
                        .countRequestsByEmployeeGroupedByStatus(employeeId)
        );
    }

    // ==========================================
    // MAIN DASHBOARD
    // ==========================================

    public EmployeeDashboardResponse getDashboard(
            AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        Long employeeId = employee.getId();

        LocalDateTime now = getCurrentDateTime();

        LocalDate today = now.toLocalDate();

        // Employee profile

        EmployeeDashboardProfileResponse profile =
                new EmployeeDashboardProfileResponse(
                        employee
                );

        // Daily statistics

        EmployeeAppointmentStatisticsResponse
                dailyStatistics =
                        buildAppointmentStatistics(
                                employeeId,
                                today,
                                today
                        );

        // Weekly performance

        EmployeePeriodPerformanceResponse
                weeklyPerformance =
                        buildPeriodPerformance(
                                employeeId,
                                getWeekStart(today),
                                getWeekEnd(today)
                        );

        // Monthly performance

        EmployeePeriodPerformanceResponse
                monthlyPerformance =
                        buildPeriodPerformance(
                                employeeId,
                                getMonthStart(today),
                                getMonthEnd(today)
                        );

        // Current leaves

        List<EmployeeLeave> currentLeaves =
                leaveRepository.findCurrentLeaves(
                        employeeId,
                        now
                );

        // Work status

        EmployeeWorkStatusResponse workStatus =
                buildWorkStatus(
                        employeeId,
                        now,
                        currentLeaves
                );

        // Current leave responses

        List<EmployeeOwnLeaveResponse>
                currentLeaveResponses = currentLeaves

                        .stream()

                        .map(leave ->
                                new EmployeeOwnLeaveResponse(
                                        leave,
                                        now
                                )
                        )

                        .toList();

        // Service statistics

        EmployeeServiceStatisticsResponse
                serviceStatistics =
                        buildServiceStatistics(
                                employeeId
                        );

        // Upcoming appointments

        List<EmployeeAppointmentResponse>
                upcomingAppointments =
                        buildUpcomingAppointments(
                                employeeId,
                                now
                        );

        // Next leave

        EmployeeOwnLeaveResponse nextLeave =
                buildNextLeave(
                        employeeId,
                        now
                );

        // Unread notification count

        long unreadNotificationCount =
                notificationService.getUnreadCount(
                        principal.getUsername()
                ).getUnreadCount();

        LeaveRequestStatisticsResponse leaveRequestStatistics =
                buildLeaveRequestStatistics(employeeId);

        // Final dashboard response

        return new EmployeeDashboardResponse(

                now,

                profile,

                dailyStatistics,

                weeklyPerformance,

                monthlyPerformance,

                workStatus,

                serviceStatistics,

                upcomingAppointments,

                currentLeaveResponses,

                nextLeave,

                unreadNotificationCount,

                leaveRequestStatistics
        );
    }

    // ==========================================
    // DAILY STATISTICS ENDPOINT
    // ==========================================

    public EmployeeAppointmentStatisticsResponse
            getDailyStatistics(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        LocalDate today =
                getCurrentDateTime().toLocalDate();

        return buildAppointmentStatistics(
                employee.getId(),
                today,
                today
        );
    }

    // ==========================================
    // WEEKLY PERFORMANCE ENDPOINT
    // ==========================================

    public EmployeePeriodPerformanceResponse
            getWeeklyPerformance(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        LocalDate today =
                getCurrentDateTime().toLocalDate();

        return buildPeriodPerformance(
                employee.getId(),
                getWeekStart(today),
                getWeekEnd(today)
        );
    }

    // ==========================================
    // MONTHLY PERFORMANCE ENDPOINT
    // ==========================================

    public EmployeePeriodPerformanceResponse
            getMonthlyPerformance(
                    AuthenticatedUserPrincipal principal) {

        Employee employee =
                getCurrentEmployee(principal);

        LocalDate today =
                getCurrentDateTime().toLocalDate();

        return buildPeriodPerformance(
                employee.getId(),
                getMonthStart(today),
                getMonthEnd(today)
        );
    }
}
