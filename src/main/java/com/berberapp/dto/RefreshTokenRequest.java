package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RefreshTokenRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @NotBlank(
        message = "Refresh token bos olamaz"
    )
    @Size(
        min = 43,
        max = 171,
        message = "Refresh token uzunlugu gecersiz"
    )
    @Pattern(
        regexp = "^[A-Za-z0-9_-]+$",
        message = "Refresh token formati gecersiz"
    )
    private String refreshToken;

    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    public RefreshTokenRequest() {
    }

    public RefreshTokenRequest(String refreshToken) {

        this.refreshToken = refreshToken;
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getRefreshToken() {

        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {

        this.refreshToken = refreshToken;
    }
}