package com.berberapp.dto;

public class LoginResponse {

    // ==========================================
    // FIELDS
    // ==========================================

    private final String message;

    private final String token;

    private final String refreshToken;

    private final String tokenType;

    private final long expiresIn;

    private final long refreshExpiresIn;

    private final Long id;

    private final String name;

    private final String email;

    private final String role;

    private final boolean passwordChangeRequired;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public LoginResponse(
            String message,
            String token,
            String refreshToken,
            long expiresIn,
            long refreshExpiresIn,
            Long id,
            String name,
            String email,
            String role,
            boolean passwordChangeRequired) {

        this.message = message;
        this.token = token;
        this.refreshToken = refreshToken;
        this.tokenType = "Bearer";
        this.expiresIn = expiresIn;
        this.refreshExpiresIn = refreshExpiresIn;
        this.id = id;
        this.name = name;
        this.email = email;
        this.role = role;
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

    public Long getId() {

        return id;
    }

    public String getName() {

        return name;
    }

    public String getEmail() {

        return email;
    }

    public String getRole() {

        return role;
    }

    public boolean isPasswordChangeRequired() {

        return passwordChangeRequired;
    }
}