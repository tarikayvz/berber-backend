package com.berberapp.dto;

import com.berberapp.entity.Employee;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeDashboardProfileResponse",
    description = """
        Response payload containing basic employee
        profile information for the employee dashboard.

        Includes employee identification, name,
        specialization and associated barber shop
        information.
        """
)
public class EmployeeDashboardProfileResponse {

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
            Professional specialization of the employee.
            May be null if no specialization
            has been specified.
            """,
        example = "Sac ve sakal kesimi",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String specialization;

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
    // CONSTRUCTOR
    // ==========================================

    public EmployeeDashboardProfileResponse(
            Employee employee) {

        this.employeeId = employee.getId();

        this.employeeName = employee.getName();

        this.specialization =
                employee.getSpecialization();

        this.shopId =
                employee.getBarberShop().getId();

        this.shopName =
                employee.getBarberShop().getName();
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

    public String getSpecialization() {
        return specialization;
    }

    public Long getShopId() {
        return shopId;
    }

    public String getShopName() {
        return shopName;
    }
}