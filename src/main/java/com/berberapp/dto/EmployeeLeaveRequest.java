package com.berberapp.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import com.berberapp.enums.LeaveType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeLeaveRequest",
    description = """
        Request payload for creating or updating
        an employee leave record. Contains the leave
        type, start date and time, end date and time,
        and an optional reason.
        """
)
public class EmployeeLeaveRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Type of employee leave.
            Must be one of the supported LeaveType
            enumeration values.
            """,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Izin turu zorunludur")
    private LeaveType leaveType;

    @Schema(
        description = """
            Start date and time of the employee leave.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-01T09:00:00",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Baslangic tarihi zorunludur")
    private LocalDateTime startDateTime;

    @Schema(
        description = """
            End date and time of the employee leave.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-01T18:00:00",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Bitis tarihi zorunludur")
    private LocalDateTime endDateTime;

    @Schema(
        description = """
            Optional reason or additional information
            regarding the employee leave.
            Maximum length is 1000 characters.
            """,
        example = "Kisisel nedenlerden dolayi izinli.",
        maxLength = 1000,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(
        max = 1000,
        message = "Aciklama en fazla 1000 karakter olabilir")
    private String reason;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public void setLeaveType(LeaveType leaveType) {
        this.leaveType = leaveType;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public void setStartDateTime(
            LocalDateTime startDateTime) {

        this.startDateTime = startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public void setEndDateTime(
            LocalDateTime endDateTime) {

        this.endDateTime = endDateTime;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}