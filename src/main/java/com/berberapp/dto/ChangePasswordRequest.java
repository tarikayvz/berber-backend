
package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChangePasswordRequest {

    @NotBlank(message = "Mevcut sifre bos olamaz")
    @Size(
        max = 72,
        message = "Mevcut sifre cok uzun"
    )
    private String currentPassword;

    @NotBlank(message = "Yeni sifre bos olamaz")
    @Size(
        min = 8,
        max = 72,
        message = "Yeni sifre 8 ile 72 karakter arasinda olmalidir"
    )
    private String newPassword;

    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    public ChangePasswordRequest() {
    }

    public ChangePasswordRequest(
            String currentPassword,
            String newPassword) {

        this.currentPassword = currentPassword;
        this.newPassword = newPassword;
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

    public void setNewPassword(
            String newPassword) {

        this.newPassword = newPassword;
    }
}
