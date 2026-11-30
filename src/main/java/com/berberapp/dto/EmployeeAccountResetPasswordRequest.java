package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeAccountResetPasswordRequest",
    description = """
        Request payload for resetting an employee
        account password. Contains the new temporary
        password assigned by the business owner.
        """
)
public class EmployeeAccountResetPasswordRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            New temporary password assigned to the
            employee during the password reset operation.
            Must contain between 8 and 72 characters.
            This field is intended for request payloads only.
            """,
        example = "NewTempPass123!",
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

    public EmployeeAccountResetPasswordRequest() {
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getTemporaryPassword() {
        return temporaryPassword;
    }

    public void setTemporaryPassword(
            String temporaryPassword) {

        this.temporaryPassword = temporaryPassword;
    }
}