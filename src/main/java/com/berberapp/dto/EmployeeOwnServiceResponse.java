package com.berberapp.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.berberapp.entity.BarberService;
import com.berberapp.entity.EmployeeServiceAssignment;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeOwnServiceResponse",
    description = """
        Response payload containing service assignment
        information for the authenticated employee.

        Includes assignment identification, employee
        identification, service details, price, duration,
        service activation status and assignment timestamp.
        """
)
public class EmployeeOwnServiceResponse {

    // ==========================================
    // ASSIGNMENT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            service assignment record.
            """,
        example = "15",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long assignmentId;

    @Schema(
        description = """
            Unique identifier of the employee
            associated with the service assignment.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long employeeId;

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
    private final Long serviceId;

    @Schema(
        description = """
            Name of the service assigned
            to the employee.
            """,
        example = "Sac ve sakal kesimi",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String serviceName;

    @Schema(
        description = """
            Optional description of the assigned service.

            May be null if no service description
            has been specified.
            """,
        example = "Profesyonel sac ve sakal kesim hizmeti.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String description;

    @Schema(
        description = """
            Current price of the assigned service.
            """,
        type = "number",
        example = "350.00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final BigDecimal price;

    @Schema(
        description = """
            Duration of the assigned service
            expressed in minutes.
            """,
        example = "30",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Integer durationMinutes;

    // ==========================================
    // SERVICE ACTIVATION STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the assigned service
            is currently active.

            This value represents the activation
            status of the service itself, not the
            activation status of the employee.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean active;

    // ==========================================
    // ASSIGNMENT TIMESTAMP
    // ==========================================

    @Schema(
        description = """
            Date and time when the employee
            service assignment was created.

            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime assignedAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeOwnServiceResponse(
            EmployeeServiceAssignment assignment) {

        BarberService service = assignment.getService();

        this.assignmentId = assignment.getId();

        this.employeeId =
                assignment.getEmployee().getId();

        this.serviceId = service.getId();

        this.serviceName = service.getName();

        this.description = service.getDescription();

        this.price = service.getPrice();

        this.durationMinutes =
                service.getDurationMinutes();

        this.active = service.isActive();

        this.assignedAt = assignment.getCreatedAt();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getAssignmentId() {
        return assignmentId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }
}