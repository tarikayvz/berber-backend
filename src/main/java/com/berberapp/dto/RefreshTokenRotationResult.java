package com.berberapp.dto;

import java.util.Objects;

public final class RefreshTokenRotationResult {

    // ==========================================
    // ROTATION STATUS
    // ==========================================

    public enum Status {

        SUCCESS,

        INVALID_TOKEN,

        EXPIRED_TOKEN,

        REVOKED_TOKEN,

        TOKEN_REUSE,

        ACCOUNT_DISABLED,

        TOKEN_VERSION_CHANGED
    }

    // ==========================================
    // FIELDS
    // ==========================================

    private final Status status;

    private final RefreshTokenResponse response;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    private RefreshTokenRotationResult(
            Status status,
            RefreshTokenResponse response) {

        this.status = Objects.requireNonNull(
            status,
            "Rotation status cannot be null"
        );

        this.response = response;
    }

    // ==========================================
    // FACTORY METHODS
    // ==========================================

    public static RefreshTokenRotationResult success(
            RefreshTokenResponse response) {

        Objects.requireNonNull(
            response,
            "Refresh response cannot be null"
        );

        return new RefreshTokenRotationResult(
            Status.SUCCESS,
            response
        );
    }

    public static RefreshTokenRotationResult failure(
            Status status) {

        Objects.requireNonNull(
            status,
            "Rotation status cannot be null"
        );

        if (status == Status.SUCCESS) {

            throw new IllegalArgumentException(
                "Success status requires a response"
            );
        }

        return new RefreshTokenRotationResult(
            status,
            null
        );
    }

    // ==========================================
    // STATUS METHODS
    // ==========================================

    public boolean isSuccess() {

        return status == Status.SUCCESS;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Status getStatus() {

        return status;
    }

    public RefreshTokenResponse getResponse() {

        return response;
    }
}