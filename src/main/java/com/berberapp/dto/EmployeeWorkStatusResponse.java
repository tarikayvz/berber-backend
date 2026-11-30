package com.berberapp.dto;

import java.time.LocalDate;
import java.time.LocalTime;

import com.berberapp.enums.EmployeeWorkStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeWorkStatusResponse",
    description = """
        Response payload containing work status
        information for the authenticated employee
        on a specified date.

        Includes the evaluated work status,
        schedule configuration status, working
        day information and scheduled working hours.

        Used within the employee dashboard response.
        """
)
public class EmployeeWorkStatusResponse {

    // ==========================================
    // DATE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date for which the employee work
            status is evaluated.

            Uses ISO-8601 date format.
            """,
        type = "string",
        format = "date",
        example = "2026-11-27",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDate date;

    // ==========================================
    // EMPLOYEE WORK STATUS
    // ==========================================

    @Schema(
        description = """
            Evaluated work status of the employee
            for the specified date.

            Represented by the EmployeeWorkStatus
            enumeration.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final EmployeeWorkStatus status;

    // ==========================================
    // SCHEDULE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Indicates whether a working hours
            schedule is configured for the
            employee on the specified day.

            True indicates that a schedule
            configuration exists.

            False indicates that no schedule
            configuration exists.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean scheduleConfigured;

    @Schema(
        description = """
            Indicates whether the specified day
            is configured as a working day
            for the employee.

            This value represents the configured
            schedule and should be interpreted
            together with the evaluated work status.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean workingDay;

    // ==========================================
    // SCHEDULED WORKING HOURS
    // ==========================================

    @Schema(
        description = """
            Scheduled start time of the employee's
            working day.

            Uses ISO-8601 local time format
            without a timezone offset.

            May be null when no working start
            time is available.
            """,
        type = "string",
        format = "local-time",
        example = "09:00:00",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalTime startTime;

    @Schema(
        description = """
            Scheduled end time of the employee's
            working day.

            Uses ISO-8601 local time format
            without a timezone offset.

            May be null when no working end
            time is available.
            """,
        type = "string",
        format = "local-time",
        example = "18:00:00",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalTime endTime;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeWorkStatusResponse(

            LocalDate date,

            EmployeeWorkStatus status,

            boolean scheduleConfigured,

            boolean workingDay,

            LocalTime startTime,

            LocalTime endTime) {

        this.date = date;

        this.status = status;

        this.scheduleConfigured = scheduleConfigured;

        this.workingDay = workingDay;

        this.startTime = startTime;

        this.endTime = endTime;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public LocalDate getDate() {
        return date;
    }

    public EmployeeWorkStatus getStatus() {
        return status;
    }

    public boolean isScheduleConfigured() {
        return scheduleConfigured;
    }

    public boolean isWorkingDay() {
        return workingDay;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }
}