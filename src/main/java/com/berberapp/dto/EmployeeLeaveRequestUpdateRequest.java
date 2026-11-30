package com.berberapp.dto;

import java.time.LocalDateTime;

import com.berberapp.enums.LeaveType;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeLeaveRequestUpdateRequest",
    description = """
        Request payload for updating an existing
        employee leave request. Contains the updated
        leave type, start date and time, end date
        and time, and an optional reason.
        """
)
public class EmployeeLeaveRequestUpdateRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Updated type of leave requested by the employee.
            Must be one of the supported LeaveType
            enumeration values.
            """,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Izin turu zorunludur")
    private LeaveType leaveType;

    @Schema(
        description = """
            Updated start date and time of the leave request.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-07T09:00:00",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Baslangic tarihi zorunludur")
    private LocalDateTime startDateTime;

    @Schema(
        description = """
            Updated end date and time of the leave request.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-07T18:00:00",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Bitis tarihi zorunludur")
    private LocalDateTime endDateTime;

    @Schema(
        description = """
            Optional updated reason provided by the employee
            for the leave request.
            Maximum length is 1000 characters.
            """,
        example = "Kisisel nedenlerden dolayi izin tarihimi guncelliyorum.",
        maxLength = 1000,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(
        max = 1000,
        message = "Izin nedeni en fazla 1000 karakter olabilir"
    )
    private String reason;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveRequestUpdateRequest() {

    }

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