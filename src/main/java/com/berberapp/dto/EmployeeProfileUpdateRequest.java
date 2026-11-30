package com.berberapp.dto;

import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Pattern;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeProfileUpdateRequest",
    description = """
        Request payload for partially updating
        an employee's own profile information.
        Contains optional name and phone fields.
        Provided non-null values must not be blank.
        """
)
public class EmployeeProfileUpdateRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Updated full name of the employee.
            Optional field.
            If a non-null value is provided, it must
            contain at least one non-whitespace character.
            Maximum length is 255 characters.
            """,
        example = "Ahmet Yilmaz",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(
        max = 255,
        message = "Ad soyad en fazla 255 karakter olabilir"
    )
    @Pattern(
        regexp = "(?s).*\\S.*",
        message = "Ad soyad bos olamaz"
    )
    private String name;

    @Schema(
        description = """
            Updated phone number of the employee.
            Optional field.
            If a non-null value is provided, it must
            contain at least one non-whitespace character.
            Maximum length is 30 characters.
            """,
        example = "+90 5XX XXX XX XX",
        minLength = 1,
        maxLength = 30,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(
        max = 30,
        message = "Telefon en fazla 30 karakter olabilir"
    )
    @Pattern(
        regexp = "(?s).*\\S.*",
        message = "Telefon bos olamaz"
    )
    private String phone;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeProfileUpdateRequest() {
    }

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
}