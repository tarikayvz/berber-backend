package com.berberapp.exception;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.Map;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "ApiErrorResponse",
    description = """
        Standard API error response.

        Provides consistent error information
        for business exceptions, validation errors,
        authentication failures, authorization failures
        and unexpected server errors.

        Validation errors are represented as
        field names mapped to error messages.
        """
)
public class ApiErrorResponse {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Date and time when the error response
            was generated.

            Uses the Europe/Istanbul time zone.
            """,
        type = "string",
        format = "date-time",
        example = "2026-11-26T20:30:00+03:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final OffsetDateTime timestamp;

    @Schema(
        description = "HTTP status code of the error response",
        example = "400",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final int status;

    @Schema(
        description = "Standard HTTP status reason phrase",
        example = "Bad Request",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String error;

    @Schema(
        description = """
            Machine-readable application error code.

            Can be used by client applications
            to identify and handle specific errors.
            """,
        example = "VALIDATION_ERROR",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String code;

    @Schema(
        description = """
            Human-readable error message
            describing the reason for the failure.
            """,
        example = "Gonderilen bilgiler gecersiz",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String message;

    @Schema(
        description = """
            Request URI associated with the error.

            Does not include query parameters.
            """,
        example = "/api/customer/appointments",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String path;

    @Schema(
        description = """
            Field-level validation error messages.

            Each key represents a field name
            or validation property path.

            Each value represents the corresponding
            validation error message.

            An empty object is returned when
            no field-level validation errors exist.
            """,
        example = """
            {
                "employeeId": "Calisan ID zorunludur"
            }
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Map<String, String> validationErrors;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public ApiErrorResponse(
            int status,
            String error,
            String code,
            String message,
            String path,
            Map<String, String> validationErrors) {

        this.timestamp = OffsetDateTime.now(
            ZoneId.of("Europe/Istanbul"));

        this.status = status;

        this.error = error;

        this.code = code;

        this.message = message;

        this.path = path;

        this.validationErrors =
            validationErrors == null
                ? Map.of()
                : Map.copyOf(validationErrors);
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public OffsetDateTime getTimestamp() {
        return timestamp;
    }

    public int getStatus() {
        return status;
    }

    public String getError() {
        return error;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }

    public String getPath() {
        return path;
    }

    public Map<String, String> getValidationErrors() {
        return validationErrors;
    }
}