package com.berberapp.security;

import java.io.Serial;
import java.util.List;

import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

public final class AuthenticatedUserPrincipal
        extends User {

    @Serial
    private static final long serialVersionUID = 1L;

    // ==========================================
    // FIELDS
    // ==========================================

    private final Long userId;

    private final long tokenVersion;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AuthenticatedUserPrincipal(
            Long userId,
            String email,
            String role,
            long tokenVersion) {

        super(
            email,
            "",
            true,
            true,
            true,
            true,
            List.of(
                new SimpleGrantedAuthority(
                    "ROLE_" + role))
        );

        if (tokenVersion < 0) {

            throw new IllegalArgumentException(
                "Gecersiz tokenVersion");
        }

        this.userId = userId;

        this.tokenVersion = tokenVersion;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getUserId() {

        return userId;
    }

    public long getTokenVersion() {

        return tokenVersion;
    }
}