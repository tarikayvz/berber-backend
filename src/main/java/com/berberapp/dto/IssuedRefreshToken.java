package com.berberapp.dto;

import java.time.Instant;
import java.util.Objects;

public final class IssuedRefreshToken {

    // ==========================================
    // FIELDS
    // ==========================================

    private final String rawToken;

    private final Instant expiresAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public IssuedRefreshToken(
            String rawToken,
            Instant expiresAt) {

        this.rawToken = Objects.requireNonNull(
            rawToken,
            "Refresh token cannot be null"
        );

        this.expiresAt = Objects.requireNonNull(
            expiresAt,
            "Expiration cannot be null"
        );
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public String getRawToken() {

        return rawToken;
    }

    public Instant getExpiresAt() {

        return expiresAt;
    }
}