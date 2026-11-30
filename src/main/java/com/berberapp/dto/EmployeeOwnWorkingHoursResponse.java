package com.berberapp.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

import com.berberapp.entity.EmployeeWorkingHours;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeOwnWorkingHoursResponse",
    description = """
        Response payload containing the authenticated
        employee's own working hours information.

        Includes working hours identification,
        employee identification, day of the week,
        working start and end times and working
        day status.
        """
)
public class EmployeeOwnWorkingHoursResponse {

    // ==========================================
    // WORKING HOURS IDENTIFICATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            working hours record.
            """,
        example = "12",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long id;

    @Schema(
        description = """
            Unique identifier of the employee
            associated with the working hours record.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long employeeId;

    // ==========================================
    // WORKING DAY INFORMATION
    // ==========================================

    @Schema(
        description = """
            Day of the week associated with
            the employee working hours record.

            Represented by the Java DayOfWeek
            enumeration.
            """,
        example = "MONDAY",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final DayOfWeek dayOfWeek;

    // ==========================================
    // WORKING HOURS
    // ==========================================

    @Schema(
        description = """
            Scheduled start time of the employee's
            working day.

            Uses ISO-8601 local time format
            without a timezone offset.

            May be null when no working start
            time is configured.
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
            time is configured.
            """,
        type = "string",
        format = "local-time",
        example = "18:00:00",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalTime endTime;

    // ==========================================
    // WORKING DAY STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the specified day
            is configured as a working day
            for the employee.

            True indicates a scheduled working day.
            False indicates a non-working day.

            This value represents the configured
            weekly schedule, not the employee's
            real-time availability or leave status.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean workingDay;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeOwnWorkingHoursResponse(
            EmployeeWorkingHours workingHours) {

        this.id = workingHours.getId();

        this.employeeId =
                workingHours.getEmployee().getId();

        this.dayOfWeek =
                workingHours.getDayOfWeek();

        this.startTime =
                workingHours.getStartTime();

        this.endTime =
                workingHours.getEndTime();

        this.workingDay =
                workingHours.isWorkingDay();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public boolean isWorkingDay() {
        return workingDay;
    }
}