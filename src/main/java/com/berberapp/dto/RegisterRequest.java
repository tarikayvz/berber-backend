package com.berberapp.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "RegisterRequest",
    description = """
        Request payload for registering a new user
        in the system. Contains the user's name,
        email address, password and phone number.
        """
)
public class RegisterRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Full name of the user registering
            in the system.
            """,
        example = "Ahmet Yilmaz",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String name;

    @Schema(
        description = """
            Email address of the user.
            Used for account identification
            and authentication.
            """,
        example = "user@example.com",
        type = "string",
        format = "email",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    private String email;

    @Schema(
        description = """
            Password selected by the user
            during account registration.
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

    @Schema(
        description = """
            Contact phone number of the user
            registering in the system.
            """,
        example = "+90 5XX XXX XX XX",
        requiredMode = Schema.RequiredMode.AUTO
    )
    private String phone;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}