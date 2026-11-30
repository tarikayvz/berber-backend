package com.berberapp.dto;

import java.time.LocalDateTime;

import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeProfileResponse",
    description = """
        Response payload containing detailed profile
        information for the authenticated employee.

        Includes employee identification, user account
        information, contact details, professional
        information, barber shop details, activation
        statuses, password change requirement and
        employee record creation timestamp.
        """
)
public class EmployeeProfileResponse {

    // ==========================================
    // IDENTIFICATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee record.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long employeeId;

    @Schema(
        description = """
            Unique identifier of the user account
            associated with the employee.
            """,
        example = "15",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long userId;

    // ==========================================
    // PERSONAL AND ACCOUNT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Full name of the employee.
            """,
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String name;

    @Schema(
        description = """
            Email address associated with
            the employee's user account.
            """,
        type = "string",
        format = "email",
        example = "employee@example.com",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String email;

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
    private final String phone;

    @Schema(
        description = """
            Authorization role associated with
            the employee's user account.
            """,
        example = "EMPLOYEE",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String role;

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
    private final String specialization;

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
    private final String description;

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
    // EMPLOYEE AND ACCOUNT STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the employee record
            is currently active.

            Represents the activation status of
            the employee entity independently
            of the associated user account.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean employeeActive;

    @Schema(
        description = """
            Indicates whether the associated
            user account is currently active.

            Represents the activation status
            of the user account independently
            of the employee record.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean accountActive;

    @Schema(
        description = """
            Indicates whether the employee is
            required to change the password
            associated with the user account.

            This field represents the password
            change requirement stored in the
            user account.
            """,
        example = "false",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean passwordChangeRequired;

    // ==========================================
    // AUDIT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the employee
            record was created.

            Uses ISO-8601 local date-time format
            without a timezone offset.

            Represents the creation timestamp
            of the employee record, not the
            associated user account.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime createdAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeProfileResponse(Employee employee) {

        User user = employee.getUser();

        this.employeeId = employee.getId();
        this.userId = user.getId();

        this.name = employee.getName();
        this.email = user.getEmail();
        this.phone = employee.getPhone();
        this.role = user.getRole();

        this.specialization =
                employee.getSpecialization();

        this.description =
                employee.getDescription();

        this.shopId =
                employee.getBarberShop().getId();

        this.shopName =
                employee.getBarberShop().getName();

        this.employeeActive = employee.isActive();

        this.accountActive = user.isActive();

        this.passwordChangeRequired =
                user.isPasswordChangeRequired();

        this.createdAt = employee.getCreatedAt();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getEmployeeId() {
        return employeeId;
    }

    public Long getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getRole() {
        return role;
    }

    public String getSpecialization() {
        return specialization;
    }

    public String getDescription() {
        return description;
    }

    public Long getShopId() {
        return shopId;
    }

    public String getShopName() {
        return shopName;
    }

    public boolean isEmployeeActive() {
        return employeeActive;
    }

    public boolean isAccountActive() {
        return accountActive;
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}