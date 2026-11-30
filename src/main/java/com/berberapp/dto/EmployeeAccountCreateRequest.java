package com.berberapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeAccountCreateRequest",
    description = """
        Request payload for creating a login account
        for an employee. Contains the employee email
        address and a temporary password.
        """
)
public class EmployeeAccountCreateRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Email address used by the employee
            to authenticate in the system.
            Must be a valid email address.
            Maximum length is 255 characters.
            """,
        example = "employee@example.com",
        type = "string",
        format = "email",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "E-posta adresi zorunludur.")
    @Email(message = "Gecerli bir e-posta adresi giriniz.")
    @Size(max = 255)
    private String email;

    @Schema(
        description = """
            Temporary password assigned to the employee
            when creating the login account.
            Must contain between 8 and 72 characters.
            This field is intended for request payloads only.
            """,
        example = "TempPass123!",
        type = "string",
        format = "password",
        minLength = 8,
        maxLength = 72,
        accessMode = Schema.AccessMode.WRITE_ONLY,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Gecici sifre zorunludur.")
    @Size(
        min = 8,
        max = 72,
        message = "Sifre 8 ile 72 karakter arasinda olmalidir.")
    private String temporaryPassword;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeAccountCreateRequest() {
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getTemporaryPassword() {
        return temporaryPassword;
    }

    public void setTemporaryPassword(
            String temporaryPassword) {

        this.temporaryPassword = temporaryPassword;
    }
}