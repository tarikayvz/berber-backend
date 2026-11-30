package com.berberapp.dto;

import java.time.LocalDateTime;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "AppointmentRequest",
    description = """
        Request payload for creating a new appointment.
        Contains the selected employee, service,
        appointment start date and time, and an optional
        customer note.
        """
)
public class AppointmentRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee selected
            for the appointment. Must be a positive number.
            """,
        example = "1",
        minimum = "1",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(
        message = "Calisan ID zorunludur"
    )
    @Positive(
        message = "Calisan ID pozitif olmalidir"
    )
    private Long employeeId;

    @Schema(
        description = """
            Unique identifier of the requested service.
            Must be a positive number.
            """,
        example = "2",
        minimum = "1",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(
        message = "Hizmet ID zorunludur"
    )
    @Positive(
        message = "Hizmet ID pozitif olmalidir"
    )
    private Long serviceId;

    @Schema(
        description = """
            Requested appointment start date and time.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-01T14:30:00",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(
        message = "Randevu tarihi zorunludur"
    )
    private LocalDateTime startDateTime;

    @Schema(
        description = """
            Optional note provided by the customer
            regarding the appointment.
            Maximum length is 1000 characters.
            """,
        example = "Sac ve sakal kesimi istiyorum.",
        maxLength = 1000,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(
        max = 1000,
        message = "Musteri notu en fazla 1000 karakter olabilir"
    )
    private String customerNote;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(Long employeeId) {
        this.employeeId = employeeId;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public void setServiceId(Long serviceId) {
        this.serviceId = serviceId;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public void setStartDateTime(
            LocalDateTime startDateTime) {

        this.startDateTime = startDateTime;
    }

    public String getCustomerNote() {
        return customerNote;
    }

    public void setCustomerNote(String customerNote) {
        this.customerNote = customerNote;
    }
}