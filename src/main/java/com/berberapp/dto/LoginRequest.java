package com.berberapp.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "LoginRequest",
    description = """
        Request payload for authenticating a user
        with an email address and password.
        Contains the credentials used during
        the login operation.
        """
)
public class LoginRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Registered email address of the user
            used for authentication.
            """,
        example = "user@example.com",
        type = "string",
        format = "email",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String email;

    @Schema(
        description = """
            Current password of the user
            used for authentication.
            This field is intended for request
            payloads only.
            """,
        example = "ExamplePass123!",
        type = "string",
        format = "password",
        accessMode = Schema.AccessMode.WRITE_ONLY,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String password;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}