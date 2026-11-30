package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "RejectApplicationRequest",
    description = """
        Request payload for rejecting a barber shop
        application by a system administrator.
        Contains the reason for rejecting the application.
        """
)
public class RejectApplicationRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Reason for rejecting the barber shop application.
            Must not be null, empty or contain only whitespace.
            Maximum length is 255 characters.
            """,
        example = "Basvuru bilgileri eksik veya gecersiz.",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Ret sebebi bos olamaz")
    @Size(max = 255)
    private String reason;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}