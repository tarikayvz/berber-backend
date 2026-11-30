package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeRequest",
    description = """
        Request payload for creating or updating
        an employee record within a barber shop.
        Contains the employee's name, phone number,
        specialization and optional description.
        """
)
public class EmployeeRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Full name of the employee.
            Must not be null, empty or contain
            only whitespace.
            Maximum length is 255 characters.
            """,
        example = "Ahmet Yilmaz",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Calisan adi zorunludur")
    @Size(max = 255)
    private String name;

    @Schema(
        description = """
            Optional phone number of the employee.
            Maximum length is 30 characters.
            """,
        example = "+90 5XX XXX XX XX",
        maxLength = 30,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 30)
    private String phone;

    @Schema(
        description = """
            Optional professional specialization
            of the employee.
            Maximum length is 255 characters.
            """,
        example = "Sac ve sakal kesimi",
        maxLength = 255,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 255)
    private String specialization;

    @Schema(
        description = """
            Optional description containing additional
            information about the employee.
            Maximum length is 1000 characters.
            """,
        example = "Bes yillik profesyonel berberlik deneyimi.",
        maxLength = 1000,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 1000)
    private String description;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getSpecialization() {
        return specialization;
    }

    public void setSpecialization(String specialization) {
        this.specialization = specialization;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}