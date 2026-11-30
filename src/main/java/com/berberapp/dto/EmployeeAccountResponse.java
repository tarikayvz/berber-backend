package com.berberapp.dto;

import com.berberapp.entity.Employee;
import com.berberapp.entity.User;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeAccountResponse",
    description = """
        Response payload containing employee account
        information, including employee details,
        account existence, authentication account status,
        assigned role, password change requirement
        and login eligibility.
        """
)
public class EmployeeAccountResponse {

    // ==========================================
    // EMPLOYEE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long employeeId;

    @Schema(
        description = "Full name of the employee.",
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String employeeName;

    @Schema(
        description = """
            Unique identifier of the barber shop
            to which the employee belongs.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long shopId;

    // ==========================================
    // EMPLOYEE AND ACCOUNT STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the employee record
            is currently active.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean employeeActive;

    @Schema(
        description = """
            Indicates whether the employee has
            an associated user account.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean accountExists;

    // ==========================================
    // USER ACCOUNT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the user account
            associated with the employee.
            Null when no user account exists.
            """,
        example = "15",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long userId;

    @Schema(
        description = """
            Email address of the employee's user account.
            Null when no user account exists.
            """,
        example = "employee@example.com",
        type = "string",
        format = "email",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String email;

    @Schema(
        description = """
            Role assigned to the associated user account.
            Null when no user account exists.
            """,
        example = "EMPLOYEE",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String role;

    // ==========================================
    // AUTHENTICATION STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the associated user account
            is active. Returns false when no user account
            exists.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean accountActive;

    @Schema(
        description = """
            Indicates whether the employee is required
            to change the account password.
            Returns false when no user account exists.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean passwordChangeRequired;

    @Schema(
        description = """
            Indicates login eligibility based on the
            employee and associated user account status.

            Returns true only when the employee is active,
            the associated user account exists and is active,
            and the assigned user role is EMPLOYEE.

            Does not guarantee successful authentication
            or unrestricted access to protected endpoints.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean loginAllowed;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeAccountResponse(Employee employee) {

        this.employeeId = employee.getId();
        this.employeeName = employee.getName();
        this.shopId = employee.getBarberShop().getId();

        this.employeeActive = employee.isActive();

        User user = employee.getUser();

        this.accountExists = user != null;

        if (user != null) {

            this.userId = user.getId();
            this.email = user.getEmail();
            this.role = user.getRole();

            this.accountActive = user.isActive();

            this.passwordChangeRequired =
                    user.isPasswordChangeRequired();

            this.loginAllowed =
                    employee.isActive()
                    && user.isActive()
                    && "EMPLOYEE".equals(user.getRole());

        } else {

            this.userId = null;
            this.email = null;
            this.role = null;

            this.accountActive = false;
            this.passwordChangeRequired = false;
            this.loginAllowed = false;
        }
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public Long getShopId() {
        return shopId;
    }

    public boolean isEmployeeActive() {
        return employeeActive;
    }

    public boolean isAccountExists() {
        return accountExists;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getRole() {
        return role;
    }

    public boolean isAccountActive() {
        return accountActive;
    }

    public boolean isPasswordChangeRequired() {
        return passwordChangeRequired;
    }

    public boolean isLoginAllowed() {
        return loginAllowed;
    }
}