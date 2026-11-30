package com.berberapp.dto;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeWorkingHoursRequest",
    description = """
        Request payload for configuring an employee's
        daily or weekly working schedule.
        Contains the day of the week, working hours
        and working day status.
        """
)
public class EmployeeWorkingHoursRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Day of the week for which the employee's
            working schedule is configured.
            """,
        example = "MONDAY",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Haftanin gunu zorunludur")
    private DayOfWeek dayOfWeek;

    @Schema(
        description = """
            Start time of the employee's working day.
            Uses ISO-8601 local time format
            without a timezone offset.
            May be omitted for non-working days.
            """,
        type = "string",
        format = "local-time",
        example = "09:00:00",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private LocalTime startTime;

    @Schema(
        description = """
            End time of the employee's working day.
            Uses ISO-8601 local time format
            without a timezone offset.
            May be omitted for non-working days.
            """,
        type = "string",
        format = "local-time",
        example = "18:00:00",
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    private LocalTime endTime;

    @Schema(
        description = """
            Indicates whether the employee is scheduled
            to work on the specified day.
            True represents a working day.
            False represents a non-working day.
            """,
        example = "true",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Calisma durumu zorunludur")
    private Boolean workingDay;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(DayOfWeek dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public Boolean getWorkingDay() {
        return workingDay;
    }

    public void setWorkingDay(Boolean workingDay) {
        this.workingDay = workingDay;
    }
}