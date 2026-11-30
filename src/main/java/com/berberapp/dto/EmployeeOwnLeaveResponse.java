package com.berberapp.dto;

import java.time.LocalDateTime;

import com.berberapp.entity.EmployeeLeave;
import com.berberapp.enums.LeaveType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeOwnLeaveResponse",
    description = """
        Response payload containing the authenticated
        employee's own leave record information.

        Includes leave identification, leave type,
        start and end timestamps, optional reason,
        creation timestamp and dynamically calculated
        temporal leave status.

        The leave status is calculated using the
        reference date and time supplied when
        constructing the response.
        """
)
public class EmployeeOwnLeaveResponse {

    // ==========================================
    // LEAVE IDENTIFICATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee leave record.
            """,
        example = "25",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long id;

    @Schema(
        description = """
            Unique identifier of the employee
            associated with the leave record.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long employeeId;

    // ==========================================
    // LEAVE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Type of employee leave represented
            by the LeaveType enumeration.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LeaveType leaveType;

    @Schema(
        description = """
            Start date and time of the employee leave.

            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-05T09:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime startDateTime;

    @Schema(
        description = """
            End date and time of the employee leave.

            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-05T18:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime endDateTime;

    @Schema(
        description = """
            Optional reason recorded for the employee leave.

            May be null if no reason was provided.
            """,
        example = "Kisisel nedenlerden dolayi izin.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String reason;

    // ==========================================
    // AUDIT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the employee leave
            record was created.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-28T14:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime createdAt;

    // ==========================================
    // CALCULATED LEAVE STATUS
    // ==========================================

    @Schema(
        description = """
            Dynamically calculated temporal status
            of the employee leave.

            PAST: The leave end date and time is
            equal to or before the reference time.

            UPCOMING: The leave has not ended and
            its start date and time is after
            the reference time.

            CURRENT: The reference time is equal
            to or after the leave start time and
            strictly before the leave end time.

            This status represents the temporal
            state of a leave record, not the
            approval status of a leave request.
            """,
        allowableValues = {
            "PAST",
            "UPCOMING",
            "CURRENT"
        },
        example = "UPCOMING",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String status;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeOwnLeaveResponse(
            EmployeeLeave leave,
            LocalDateTime now) {

        this.id = leave.getId();

        this.employeeId =
                leave.getEmployee().getId();

        this.leaveType =
                leave.getLeaveType();

        this.startDateTime =
                leave.getStartDateTime();

        this.endDateTime =
                leave.getEndDateTime();

        this.reason =
                leave.getReason();

        this.createdAt =
                leave.getCreatedAt();

        this.status = calculateStatus(now);
    }

    // ==========================================
    // STATUS CALCULATION
    // ==========================================

    private String calculateStatus(LocalDateTime now) {

        if (!endDateTime.isAfter(now)) {
            return "PAST";
        }

        if (startDateTime.isAfter(now)) {
            return "UPCOMING";
        }

        return "CURRENT";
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

    public LeaveType getLeaveType() {
        return leaveType;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public String getReason() {
        return reason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getStatus() {
        return status;
    }
}