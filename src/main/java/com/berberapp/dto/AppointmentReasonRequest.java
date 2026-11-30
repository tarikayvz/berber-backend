package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "AppointmentReasonRequest",
    description = """
        Request payload containing the reason for
        rejecting or cancelling an appointment.
        """
)
public class AppointmentReasonRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Reason for rejecting or cancelling an appointment.
            Must not be null, empty or contain only whitespace.
            Maximum length is 1000 characters.
            """,
        example = "Calisan belirtilen tarihte musait degil.",
        requiredMode = Schema.RequiredMode.REQUIRED,
        minLength = 1,
        maxLength = 1000
    )
    @NotBlank(
        message = "Islem nedeni zorunludur"
    )
    @Size(
        max = 1000,
        message = "Islem nedeni en fazla 1000 karakter olabilir"
    )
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