package com.berberapp.entity;

import java.time.LocalDateTime;
import java.time.ZoneId;

import com.berberapp.enums.LeaveType;
import com.berberapp.enums.LeaveRequestStatus;

import jakarta.persistence.*;

@Entity
@Table(
    name = "employee_leave_requests",
    indexes = {
        @Index(
            name = "idx_leave_request_employee_status",
            columnList = "employee_id, status"
        ),
        @Index(
            name = "idx_leave_request_employee_dates",
            columnList =
                "employee_id, start_date_time, end_date_time"
        ),
        @Index(
            name = "idx_leave_request_status_created",
            columnList = "status, created_at"
        )
    }
)
public class EmployeeLeaveRequest {

    // ==========================================
    // CONSTANTS
    // ==========================================

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    // ==========================================
    // PRIMARY KEY
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // EMPLOYEE RELATION
    // ==========================================

    @ManyToOne(
            fetch = FetchType.LAZY,
            optional = false)
    @JoinColumn(
            name = "employee_id",
            nullable = false)
    private Employee employee;

    // ==========================================
    // LEAVE INFORMATION
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "leave_type",
            nullable = false,
            length = 30)
    private LeaveType leaveType;

    @Column(
            name = "start_date_time",
            nullable = false)
    private LocalDateTime startDateTime;

    @Column(
            name = "end_date_time",
            nullable = false)
    private LocalDateTime endDateTime;

    @Column(length = 1000)
    private String reason;

    // ==========================================
    // REQUEST STATUS
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
            name = "status",
            nullable = false,
            length = 20)
    private LeaveRequestStatus status =
            LeaveRequestStatus.PENDING;

    // ==========================================
    // REVIEW INFORMATION
    // ==========================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reviewed_by_id")
    private User reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;

    @Column(
            name = "rejection_reason",
            length = 1000)
    private String rejectionReason;

    // ==========================================
    // APPROVED LEAVE RELATION
    // ==========================================

    @OneToOne(
            fetch = FetchType.LAZY,
            optional = true)
    @JoinColumn(
            name = "approved_leave_id",
            unique = true,
            nullable = true)
    private EmployeeLeave approvedLeave;

    // ==========================================
    // CANCELLATION INFORMATION
    // ==========================================

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    // ==========================================
    // TIMESTAMPS
    // ==========================================

    @Column(
            name = "created_at",
            nullable = false,
            updatable = false)
    private LocalDateTime createdAt;

    @Column(
            name = "updated_at",
            nullable = false)
    private LocalDateTime updatedAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeLeaveRequest() {
    }

    // ==========================================
    // JPA LIFECYCLE CALLBACKS
    // ==========================================

    @PrePersist
    protected void onCreate() {

        LocalDateTime now =
                LocalDateTime.now(ZONE_ID);

        this.createdAt = now;

        this.updatedAt = now;

        if (this.status == null) {

            this.status =
                    LeaveRequestStatus.PENDING;
        }
    }

    @PreUpdate
    protected void onUpdate() {

        this.updatedAt =
                LocalDateTime.now(ZONE_ID);
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getId() {

        return id;
    }

    public Employee getEmployee() {

        return employee;
    }

    public void setEmployee(Employee employee) {

        this.employee = employee;
    }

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

    public LeaveRequestStatus getStatus() {

        return status;
    }

    public void setStatus(
            LeaveRequestStatus status) {

        this.status = status;
    }

    public User getReviewedBy() {

        return reviewedBy;
    }

    public void setReviewedBy(User reviewedBy) {

        this.reviewedBy = reviewedBy;
    }

    public LocalDateTime getReviewedAt() {

        return reviewedAt;
    }

    public void setReviewedAt(
            LocalDateTime reviewedAt) {

        this.reviewedAt = reviewedAt;
    }

    public String getRejectionReason() {

        return rejectionReason;
    }

    public void setRejectionReason(
            String rejectionReason) {

        this.rejectionReason = rejectionReason;
    }

    public EmployeeLeave getApprovedLeave() {

        return approvedLeave;
    }

    public void setApprovedLeave(
            EmployeeLeave approvedLeave) {

        this.approvedLeave = approvedLeave;
    }

    public LocalDateTime getCancelledAt() {

        return cancelledAt;
    }

    public void setCancelledAt(
            LocalDateTime cancelledAt) {

        this.cancelledAt = cancelledAt;
    }

    public LocalDateTime getCreatedAt() {

        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {

        return updatedAt;
    }
}