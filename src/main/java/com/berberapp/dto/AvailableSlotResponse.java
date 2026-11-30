package com.berberapp.dto;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "AvailableSlotResponse",
    description = """
        Response payload representing an available
        appointment time slot for a selected employee
        and service. Contains the start and end
        date-time of the available slot.
        """
)
public class AvailableSlotResponse {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Start date and time of the available
            appointment slot.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-01T14:30:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDateTime startDateTime;

    @Schema(
        description = """
            End date and time of the available
            appointment slot.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-01T15:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDateTime endDateTime;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AvailableSlotResponse(
            LocalDateTime startDateTime,
            LocalDateTime endDateTime) {

        this.startDateTime = startDateTime;
        this.endDateTime = endDateTime;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }
}