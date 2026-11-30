package com.berberapp.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.berberapp.entity.EmployeeServiceAssignment;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeServiceAssignmentResponse",
    description = """
        Response payload containing employee service
        assignment information for barber shop
        management operations.

        Includes assignment identification, employee
        details, service details, pricing, duration,
        independent activation statuses and assignment
        creation timestamp.
        """
)
public class EmployeeServiceAssignmentResponse {

    // ==========================================
    // ASSIGNMENT IDENTIFICATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            service assignment record.
            """,
        example = "15",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long id;

    // ==========================================
    // EMPLOYEE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            associated with the service assignment.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long employeeId;

    @Schema(
        description = """
            Full name of the employee
            associated with the service assignment.
            """,
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String employeeName;

    @Schema(
        description = """
            Indicates whether the employee record
            is currently active.

            Represents the activation status of
            the employee independently of the
            assigned service and user account.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private boolean employeeActive;

    // ==========================================
    // SERVICE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the service
            assigned to the employee.
            """,
        example = "2",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long serviceId;

    @Schema(
        description = """
            Name of the service assigned
            to the employee.
            """,
        example = "Sac ve sakal kesimi",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String serviceName;

    @Schema(
        description = """
            Current price of the assigned service.
            """,
        type = "number",
        example = "350.00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private BigDecimal price;

    @Schema(
        description = """
            Duration of the assigned service
            expressed in minutes.
            """,
        example = "30",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Integer durationMinutes;

    @Schema(
        description = """
            Indicates whether the assigned service
            is currently active.

            Represents the activation status of
            the service independently of the
            employee's activation status.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private boolean serviceActive;

    // ==========================================
    // AUDIT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the employee
            service assignment record was created.

            Uses ISO-8601 local date-time format
            without a timezone offset.

            Represents the creation timestamp of
            the assignment, not the employee
            or service record.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDateTime createdAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeServiceAssignmentResponse(
            EmployeeServiceAssignment assignment) {

        this.id = assignment.getId();

        this.employeeId =
                assignment.getEmployee().getId();

        this.employeeName =
                assignment.getEmployee().getName();

        this.employeeActive =
                assignment.getEmployee().isActive();

        this.serviceId =
                assignment.getService().getId();

        this.serviceName =
                assignment.getService().getName();

        this.price =
                assignment.getService().getPrice();

        this.durationMinutes =
                assignment.getService().getDurationMinutes();

        this.serviceActive =
                assignment.getService().isActive();

        this.createdAt = assignment.getCreatedAt();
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

    public boolean isEmployeeActive() {
        return employeeActive;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isServiceActive() {
        return serviceActive;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}