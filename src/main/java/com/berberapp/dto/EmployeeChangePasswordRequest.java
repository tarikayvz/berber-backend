package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeChangePasswordRequest",
    description = """
        Request payload for changing an employee's
        existing password. Contains the current password,
        new password and new password confirmation.
        """
)
public class EmployeeChangePasswordRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Current password of the employee.
            Must not be blank.
            Maximum length is 72 characters.
            """,
        example = "CurrentPass123!",
        type = "string",
        format = "password",
        minLength = 1,
        maxLength = 72,
        accessMode = Schema.AccessMode.WRITE_ONLY,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Mevcut sifre zorunludur.")
    @Size(max = 72)
    private String currentPassword;

    @Schema(
        description = """
            New password selected by the employee.
            Must contain between 8 and 72 characters.
            """,
        example = "NewPass456!",
        type = "string",
        format = "password",
        minLength = 8,
        maxLength = 72,
        accessMode = Schema.AccessMode.WRITE_ONLY,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Yeni sifre zorunludur.")
    @Size(
        min = 8,
        max = 72,
        message = "Yeni sifre 8 ile 72 karakter arasinda olmalidir.")
    private String newPassword;

    @Schema(
        description = """
            Confirmation of the new password.
            Intended to match the newPassword field.
            Must contain between 8 and 72 characters.
            """,
        example = "NewPass456!",
        type = "string",
        format = "password",
        minLength = 8,
        maxLength = 72,
        accessMode = Schema.AccessMode.WRITE_ONLY,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Yeni sifre tekrari zorunludur.")
    @Size(
        min = 8,
        max = 72)
    private String confirmPassword;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeChangePasswordRequest() {
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getCurrentPassword() {
        return currentPassword;
    }

    public void setCurrentPassword(
            String currentPassword) {

        this.currentPassword = currentPassword;
    }

    public String getNewPassword() {
        return newPassword;
    }

    public void setNewPassword(String newPassword) {
        this.newPassword = newPassword;
    }

    public String getConfirmPassword() {
        return confirmPassword;
    }

    public void setConfirmPassword(
            String confirmPassword) {

        this.confirmPassword = confirmPassword;
    }
}