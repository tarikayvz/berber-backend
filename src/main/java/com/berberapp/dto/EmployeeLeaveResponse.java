package com.berberapp.dto;

import java.time.LocalDateTime;

import com.berberapp.entity.EmployeeLeave;
import com.berberapp.enums.LeaveType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeLeaveResponse",
    description = """
        Response payload containing detailed employee
        leave record information.

        Includes employee identification, leave type,
        leave start and end timestamps, optional reason
        and record creation timestamp.

        Represents an employee leave record rather
        than a leave request awaiting review.
        """
)
public class EmployeeLeaveResponse {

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
    private Long id;

    // ==========================================
    // EMPLOYEE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            associated with the leave record.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long employeeId;

    @Schema(
        description = """
            Full name of the employee
            associated with the leave record.
            """,
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String employeeName;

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
    private LeaveType leaveType;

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
    private LocalDateTime startDateTime;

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
    private LocalDateTime endDateTime;

    @Schema(
        description = """
            Optional reason recorded for the employee leave.

            May be null if no reason was provided.
            """,
        example = "Kisisel nedenlerden dolayi izin.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String reason;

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
    private LocalDateTime createdAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveResponse(EmployeeLeave leave) {

        this.id = leave.getId();

        this.employeeId =
            leave.getEmployee().getId();

        this.employeeName =
            leave.getEmployee().getName();

        this.leaveType = leave.getLeaveType();

        this.startDateTime = leave.getStartDateTime();

        this.endDateTime = leave.getEndDateTime();

        this.reason = leave.getReason();

        this.createdAt = leave.getCreatedAt();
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
}