package com.berberapp.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

import com.berberapp.entity.EmployeeWorkingHours;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeWorkingHoursResponse",
    description = """
        Response payload containing employee working
        hours information for barber shop management
        operations.

        Includes working hours identification,
        employee details, day of the week, scheduled
        start and end times and working day status.
        """
)
public class EmployeeWorkingHoursResponse {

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
    private Long id;

    // ==========================================
    // EMPLOYEE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            associated with the working hours record.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long employeeId;

    @Schema(
        description = """
            Full name of the employee
            associated with the working hours record.
            """,
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String employeeName;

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
    private DayOfWeek dayOfWeek;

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
    private LocalTime startTime;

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
    private LocalTime endTime;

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
    private boolean workingDay;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeWorkingHoursResponse(
            EmployeeWorkingHours workingHours) {

        this.id = workingHours.getId();

        this.employeeId =
                workingHours.getEmployee().getId();

        this.employeeName =
                workingHours.getEmployee().getName();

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

    public String getEmployeeName() {
        return employeeName;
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