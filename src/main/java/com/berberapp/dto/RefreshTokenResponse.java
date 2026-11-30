package com.berberapp.dto;

public class RefreshTokenResponse {

    // ==========================================
    // FIELDS
    // ==========================================

    private final String message;

    private final String token;

    private final String refreshToken;

    private final String tokenType;

    private final long expiresIn;

    private final long refreshExpiresIn;

    private final boolean passwordChangeRequired;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public RefreshTokenResponse(
            String token,
            String refreshToken,
            long expiresIn,
            long refreshExpiresIn,
            boolean passwordChangeRequired) {

        this.message = "Token yenilendi";
        this.token = token;
        this.refreshToken = refreshToken;
        this.tokenType = "Bearer";
        this.expiresIn = expiresIn;
        this.refreshExpiresIn = refreshExpiresIn;
        this.passwordChangeRequired =
            passwordChangeRequired;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public String getMessage() {

        return message;
    }

    public String getToken() {

        return token;
    }

    public String getRefreshToken() {

        return refreshToken;
    }

    public String getTokenType() {

        return tokenType;
    }

    public long getExpiresIn() {

        return expiresIn;
    }

    public long getRefreshExpiresIn() {

        return refreshExpiresIn;
    }

    public boolean isPasswordChangeRequired() {

        return passwordChangeRequired;
    }
}