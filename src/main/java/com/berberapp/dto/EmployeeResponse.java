package com.berberapp.dto;

import java.time.LocalDateTime;

import com.berberapp.entity.Employee;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeResponse",
    description = """
        Response payload containing employee information
        for barber shop employee management operations.

        Includes employee identification, contact details,
        professional information, activation status,
        associated barber shop identification and
        employee record creation timestamp.
        """
)
public class EmployeeResponse {

    // ==========================================
    // EMPLOYEE IDENTIFICATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee record.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long id;

    @Schema(
        description = """
            Full name of the employee.
            """,
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String name;

    // ==========================================
    // CONTACT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Optional contact phone number
            of the employee.

            May be null if no phone number
            has been specified.
            """,
        example = "+90 5XX XXX XX XX",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String phone;

    // ==========================================
    // PROFESSIONAL INFORMATION
    // ==========================================

    @Schema(
        description = """
            Optional professional specialization
            of the employee.

            May be null if no specialization
            has been specified.
            """,
        example = "Sac ve sakal kesimi",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String specialization;

    @Schema(
        description = """
            Optional professional description
            of the employee.

            May be null if no description
            has been specified.
            """,
        example = "Profesyonel sac ve sakal tasarimi.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String description;

    // ==========================================
    // EMPLOYEE ACTIVATION STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the employee record
            is currently active.

            True indicates an active employee.
            False indicates an inactive employee.

            Represents the activation status of
            the employee entity, not the associated
            user account or real-time availability.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private boolean active;

    // ==========================================
    // BARBER SHOP INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop
            to which the employee belongs.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long shopId;

    // ==========================================
    // AUDIT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the employee
            record was created.

            Uses ISO-8601 local date-time format
            without a timezone offset.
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

    public EmployeeResponse(Employee employee) {

        this.id = employee.getId();

        this.name = employee.getName();

        this.phone = employee.getPhone();

        this.specialization =
                employee.getSpecialization();

        this.description =
                employee.getDescription();

        this.active = employee.isActive();

        this.shopId =
                employee.getBarberShop().getId();

        this.createdAt = employee.getCreatedAt();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getSpecialization() {
        return specialization;
    }

    public String getDescription() {
        return description;
    }

    public boolean isActive() {
        return active;
    }

    public Long getShopId() {
        return shopId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}