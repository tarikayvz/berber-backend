package com.berberapp.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.berberapp.entity.Appointment;
import com.berberapp.enums.AppointmentStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeAppointmentResponse",
    description = """
        Response payload containing detailed appointment
        information for the employee panel.
        Includes customer, barber shop, employee, service,
        pricing, scheduling, appointment status,
        notes and audit timestamps.
        """
)
public class EmployeeAppointmentResponse {

    // ==========================================
    // APPOINTMENT INFORMATION
    // ==========================================

    @Schema(
        description = "Unique identifier of the appointment.",
        example = "1",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long id;

    // ==========================================
    // CUSTOMER INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the customer
            associated with the appointment.
            """,
        example = "10",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long customerId;

    @Schema(
        description = "Full name of the customer.",
        example = "Mehmet Yilmaz",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String customerName;

    // ==========================================
    // BARBER SHOP INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop
            associated with the appointment.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long shopId;

    @Schema(
        description = "Name of the barber shop.",
        example = "Modern Barber Shop",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String shopName;

    // ==========================================
    // EMPLOYEE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            assigned to the appointment.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long employeeId;

    @Schema(
        description = """
            Full name of the employee assigned
            to the appointment.
            """,
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String employeeName;

    // ==========================================
    // SERVICE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the service
            associated with the appointment.
            """,
        example = "2",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long serviceId;

    @Schema(
        description = """
            Service name stored in the appointment record.
            """,
        example = "Sac ve sakal kesimi",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String serviceName;

    @Schema(
        description = """
            Total service price recorded
            for the appointment.
            """,
        example = "350.00",
        type = "number",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final BigDecimal totalPrice;

    @Schema(
        description = """
            Service duration recorded for the appointment,
            expressed in minutes.
            """,
        example = "30",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Integer durationMinutes;

    // ==========================================
    // APPOINTMENT DATE AND STATUS
    // ==========================================

    @Schema(
        description = """
            Scheduled start date and time of the appointment.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-01T14:30:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime startDateTime;

    @Schema(
        description = """
            Scheduled end date and time of the appointment.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-12-01T15:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime endDateTime;

    @Schema(
        description = """
            Current lifecycle status of the appointment,
            represented by the AppointmentStatus enumeration.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final AppointmentStatus status;

    // ==========================================
    // APPOINTMENT NOTES
    // ==========================================

    @Schema(
        description = """
            Optional note provided by the customer
            for the appointment.
            May be null if no note was provided.
            """,
        example = "Sac kesimi kisa olsun.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String customerNote;

    @Schema(
        description = """
            Cancellation reason recorded for the appointment.
            May be null if no cancellation reason
            has been recorded.
            """,
        example = "Musteri randevuya katilamayacak.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String cancellationReason;

    // ==========================================
    // AUDIT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the appointment
            record was created.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime createdAt;

    @Schema(
        description = """
            Date and time of the most recent update
            to the appointment record.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:15:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime updatedAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeAppointmentResponse(
            Appointment appointment) {

        this.id = appointment.getId();

        // Customer

        this.customerId =
            appointment.getCustomer().getId();

        this.customerName =
            appointment.getCustomer().getName();

        // Barber Shop

        this.shopId =
            appointment.getBarberShop().getId();

        this.shopName =
            appointment.getBarberShop().getName();

        // Employee

        this.employeeId =
            appointment.getEmployee().getId();

        this.employeeName =
            appointment.getEmployee().getName();

        // Service

        this.serviceId =
            appointment.getService().getId();

        this.serviceName =
            appointment.getServiceName();

        this.totalPrice =
            appointment.getTotalPrice();

        this.durationMinutes =
            appointment.getDurationMinutes();

        // Appointment date and status

        this.startDateTime =
            appointment.getStartDateTime();

        this.endDateTime =
            appointment.getEndDateTime();

        this.status =
            appointment.getStatus();

        // Notes

        this.customerNote =
            appointment.getCustomerNote();

        this.cancellationReason =
            appointment.getCancellationReason();

        // Audit information

        this.createdAt =
            appointment.getCreatedAt();

        this.updatedAt =
            appointment.getUpdatedAt();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public Long getShopId() {
        return shopId;
    }

    public String getShopName() {
        return shopName;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeName() {
        return employeeName;
    }

    public Long getServiceId() {
        return serviceId;
    }

    public String getServiceName() {
        return serviceName;
    }

    public BigDecimal getTotalPrice() {
        return totalPrice;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public LocalDateTime getStartDateTime() {
        return startDateTime;
    }

    public LocalDateTime getEndDateTime() {
        return endDateTime;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public String getCustomerNote() {
        return customerNote;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}