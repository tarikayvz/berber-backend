package com.berberapp.dto;

import java.time.LocalDateTime;

import com.berberapp.entity.EmployeeLeaveRequest;
import com.berberapp.enums.LeaveRequestStatus;
import com.berberapp.enums.LeaveType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeLeaveRequestResponse",
    description = """
        Response payload containing detailed employee
        leave request information.

        Includes employee and barber shop details,
        requested leave type and period, request status,
        review information, rejection reason,
        approved leave reference, cancellation timestamp
        and audit timestamps.
        """
)
public class EmployeeLeaveRequestResponse {

    // ==========================================
    // REQUEST INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee leave request.
            """,
        example = "12",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long id;

    // ==========================================
    // EMPLOYEE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            associated with the leave request.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long employeeId;

    @Schema(
        description = """
            Full name of the employee
            associated with the leave request.
            """,
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String employeeName;

    // ==========================================
    // SHOP INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop
            to which the employee belongs.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long shopId;

    @Schema(
        description = """
            Name of the barber shop
            to which the employee belongs.
            """,
        example = "Modern Barber Shop",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String shopName;

    // ==========================================
    // LEAVE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Type of leave requested by the employee,
            represented by the LeaveType enumeration.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LeaveType leaveType;

    @Schema(
        description = """
            Requested start date and time of the leave.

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
            Requested end date and time of the leave.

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
            Optional reason provided by the employee
            when submitting the leave request.

            May be null if no reason was provided.
            """,
        example = "Kisisel nedenlerden dolayi izin talebi.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String reason;

    @Schema(
        description = """
            Current lifecycle status of the leave request,
            represented by the LeaveRequestStatus
            enumeration.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LeaveRequestStatus status;

    // ==========================================
    // REVIEW INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the user who reviewed
            the leave request.

            Null when no reviewer is associated
            with the request.
            """,
        example = "8",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long reviewedById;

    @Schema(
        description = """
            Full name of the user who reviewed
            the leave request.

            Null when no reviewer is associated
            with the request.
            """,
        example = "Mehmet Yilmaz",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String reviewedByName;

    @Schema(
        description = """
            Date and time when the leave request
            was reviewed.

            May be null if no review timestamp
            has been recorded.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-28T14:00:00",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime reviewedAt;

    @Schema(
        description = """
            Rejection reason recorded for the leave request.

            May be null if no rejection reason
            has been recorded.
            """,
        example = "Belirtilen tarihte personel ihtiyaci bulunuyor.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String rejectionReason;

    // ==========================================
    // APPROVED LEAVE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee leave record
            associated with the approved leave request.

            Null when no approved leave record
            is associated with the request.
            """,
        example = "25",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long approvedLeaveId;

    // ==========================================
    // CANCELLATION INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the leave request
            was cancelled.

            May be null if no cancellation timestamp
            has been recorded.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-28T16:00:00",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime cancelledAt;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

    @Schema(
        description = """
            Date and time when the leave request
            record was created.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime createdAt;

    @Schema(
        description = """
            Date and time of the most recent update
            to the leave request record.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-28T14:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime updatedAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveRequestResponse(
            EmployeeLeaveRequest request) {

        this.id = request.getId();

        this.employeeId =
                request.getEmployee().getId();

        this.employeeName =
                request.getEmployee().getName();

        this.shopId =
                request.getEmployee()
                       .getBarberShop()
                       .getId();

        this.shopName =
                request.getEmployee()
                       .getBarberShop()
                       .getName();

        this.leaveType =
                request.getLeaveType();

        this.startDateTime =
                request.getStartDateTime();

        this.endDateTime =
                request.getEndDateTime();

        this.reason =
                request.getReason();

        this.status =
                request.getStatus();

        this.reviewedById =
                request.getReviewedBy() == null
                    ? null
                    : request.getReviewedBy().getId();

        this.reviewedByName =
                request.getReviewedBy() == null
                    ? null
                    : request.getReviewedBy().getName();

        this.reviewedAt =
                request.getReviewedAt();

        this.rejectionReason =
                request.getRejectionReason();

        this.approvedLeaveId =
                request.getApprovedLeave() == null
                    ? null
                    : request.getApprovedLeave().getId();

        this.cancelledAt =
                request.getCancelledAt();

        this.createdAt =
                request.getCreatedAt();

        this.updatedAt =
                request.getUpdatedAt();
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

    public Long getShopId() {
        return shopId;
    }

    public String getShopName() {
        return shopName;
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

    public LeaveRequestStatus getStatus() {
        return status;
    }

    public Long getReviewedById() {
        return reviewedById;
    }

    public String getReviewedByName() {
        return reviewedByName;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public Long getApprovedLeaveId() {
        return approvedLeaveId;
    }

    public LocalDateTime getCancelledAt() {
        return cancelledAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}