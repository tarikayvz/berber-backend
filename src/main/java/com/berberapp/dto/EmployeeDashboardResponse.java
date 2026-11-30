package com.berberapp.dto;

import java.time.LocalDateTime;
import java.util.List;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeDashboardResponse",
    description = """
        Comprehensive response payload for the employee
        dashboard.

        Includes employee profile information, daily
        appointment statistics, weekly and monthly
        performance, current work status, service
        statistics, upcoming appointments, leave
        information, unread notification count and
        leave request statistics.
        """
)
public class EmployeeDashboardResponse {

    // ==========================================
    // DASHBOARD GENERATION INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the dashboard
            response was generated.

            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T12:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime generatedAt;

    // ==========================================
    // EMPLOYEE PROFILE
    // ==========================================

    @Schema(
        description = """
            Basic profile information of the employee,
            including specialization and associated
            barber shop details.
            """,
        implementation = EmployeeDashboardProfileResponse.class,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeeDashboardProfileResponse profile;

    // ==========================================
    // APPOINTMENT STATISTICS AND PERFORMANCE
    // ==========================================

    @Schema(
        description = """
            Appointment counts and revenue statistics
            for the current reporting day.
            """,
        implementation =
            EmployeeAppointmentStatisticsResponse.class,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeeAppointmentStatisticsResponse
            dailyStatistics;

    @Schema(
        description = """
            Employee appointment and revenue performance
            information for the weekly reporting period.
            """,
        implementation =
            EmployeePeriodPerformanceResponse.class,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeePeriodPerformanceResponse
            weeklyPerformance;

    @Schema(
        description = """
            Employee appointment and revenue performance
            information for the monthly reporting period.
            """,
        implementation =
            EmployeePeriodPerformanceResponse.class,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeePeriodPerformanceResponse
            monthlyPerformance;

    // ==========================================
    // WORK STATUS AND SERVICE STATISTICS
    // ==========================================

    @Schema(
        description = """
            Current work status information
            of the employee.
            """,
        implementation = EmployeeWorkStatusResponse.class,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeeWorkStatusResponse workStatus;

    @Schema(
        description = """
            Service-related statistics
            associated with the employee.
            """,
        implementation =
            EmployeeServiceStatisticsResponse.class,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeeServiceStatisticsResponse
            serviceStatistics;

    // ==========================================
    // UPCOMING APPOINTMENTS
    // ==========================================

    @ArraySchema(
        arraySchema = @Schema(
            description = """
                List of upcoming appointments
                associated with the employee.

                May be empty when no upcoming
                appointments are available.
                """,
            accessMode = Schema.AccessMode.READ_ONLY
        ),
        schema = @Schema(
            implementation = EmployeeAppointmentResponse.class
        )
    )
    private final List<EmployeeAppointmentResponse>
            upcomingAppointments;

    // ==========================================
    // EMPLOYEE LEAVE INFORMATION
    // ==========================================

    @ArraySchema(
        arraySchema = @Schema(
            description = """
                List of current leave records
                associated with the employee.

                May be empty when the employee
                has no current leave records.
                """,
            accessMode = Schema.AccessMode.READ_ONLY
        ),
        schema = @Schema(
            implementation = EmployeeOwnLeaveResponse.class
        )
    )
    private final List<EmployeeOwnLeaveResponse>
            currentLeaves;

    @Schema(
        description = """
            Next upcoming leave record of the employee.

            May be null when no upcoming leave
            record is available.
            """,
        implementation = EmployeeOwnLeaveResponse.class,
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeeOwnLeaveResponse nextLeave;

    // ==========================================
    // NOTIFICATION INFORMATION
    // ==========================================

    @Schema(
        description = """
            Total number of unread notifications
            associated with the employee.
            """,
        example = "3",
        minimum = "0",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final long unreadNotificationCount;

    // ==========================================
    // LEAVE REQUEST STATISTICS
    // ==========================================

    @Schema(
        description = """
            Statistical information about the
            employee's leave requests.
            """,
        implementation =
            LeaveRequestStatisticsResponse.class,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LeaveRequestStatisticsResponse
            leaveRequestStatistics;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeDashboardResponse(

            LocalDateTime generatedAt,

            EmployeeDashboardProfileResponse profile,

            EmployeeAppointmentStatisticsResponse
                    dailyStatistics,

            EmployeePeriodPerformanceResponse
                    weeklyPerformance,

            EmployeePeriodPerformanceResponse
                    monthlyPerformance,

            EmployeeWorkStatusResponse workStatus,

            EmployeeServiceStatisticsResponse
                    serviceStatistics,

            List<EmployeeAppointmentResponse>
                    upcomingAppointments,

            List<EmployeeOwnLeaveResponse>
                    currentLeaves,

            EmployeeOwnLeaveResponse nextLeave,

            long unreadNotificationCount,

            LeaveRequestStatisticsResponse
                    leaveRequestStatistics) {

        this.generatedAt = generatedAt;

        this.profile = profile;

        this.dailyStatistics = dailyStatistics;

        this.weeklyPerformance = weeklyPerformance;

        this.monthlyPerformance = monthlyPerformance;

        this.workStatus = workStatus;

        this.serviceStatistics = serviceStatistics;

        this.upcomingAppointments =
                List.copyOf(upcomingAppointments);

        this.currentLeaves =
                List.copyOf(currentLeaves);

        this.nextLeave = nextLeave;

        this.unreadNotificationCount =
                unreadNotificationCount;

        this.leaveRequestStatistics =
                leaveRequestStatistics;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public LocalDateTime getGeneratedAt() {
        return generatedAt;
    }

    public EmployeeDashboardProfileResponse getProfile() {
        return profile;
    }

    public EmployeeAppointmentStatisticsResponse
            getDailyStatistics() {

        return dailyStatistics;
    }

    public EmployeePeriodPerformanceResponse
            getWeeklyPerformance() {

        return weeklyPerformance;
    }

    public EmployeePeriodPerformanceResponse
            getMonthlyPerformance() {

        return monthlyPerformance;
    }

    public EmployeeWorkStatusResponse getWorkStatus() {
        return workStatus;
    }

    public EmployeeServiceStatisticsResponse
            getServiceStatistics() {

        return serviceStatistics;
    }

    public List<EmployeeAppointmentResponse>
            getUpcomingAppointments() {

        return upcomingAppointments;
    }

    public List<EmployeeOwnLeaveResponse>
            getCurrentLeaves() {

        return currentLeaves;
    }

    public EmployeeOwnLeaveResponse getNextLeave() {
        return nextLeave;
    }

    public long getUnreadNotificationCount() {
        return unreadNotificationCount;
    }

    public LeaveRequestStatisticsResponse
            getLeaveRequestStatistics() {

        return leaveRequestStatistics;
    }
}