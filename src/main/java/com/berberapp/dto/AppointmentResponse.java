package com.berberapp.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.berberapp.entity.Appointment;
import com.berberapp.enums.AppointmentStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "AppointmentResponse",
    description = """
        Response payload containing detailed appointment
        information, including customer, barber shop,
        employee, service, pricing, scheduling,
        appointment status and audit timestamps.
        """
)
public class AppointmentResponse {

    // ==========================================
    // APPOINTMENT INFORMATION
    // ==========================================

    @Schema(
        description = "Unique identifier of the appointment.",
        example = "1",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long id;

    // ==========================================
    // CUSTOMER INFORMATION
    // ==========================================

    @Schema(
        description = "Unique identifier of the customer.",
        example = "10",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long customerId;

    @Schema(
        description = "Full name of the customer.",
        example = "Mehmet Yilmaz",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String customerName;

    // ==========================================
    // BARBER SHOP INFORMATION
    // ==========================================

    @Schema(
        description = "Unique identifier of the barber shop.",
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long shopId;

    @Schema(
        description = "Name of the barber shop.",
        example = "Modern Barber Shop",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String shopName;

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
    private Long employeeId;

    @Schema(
        description = """
            Full name of the employee assigned
            to the appointment.
            """,
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String employeeName;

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
    private Long serviceId;

    @Schema(
        description = """
            Service name stored in the appointment record.
            """,
        example = "Sac ve sakal kesimi",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String serviceName;

    // ==========================================
    // PRICING AND DURATION
    // ==========================================

    @Schema(
        description = """
            Total service price recorded
            for the appointment.
            """,
        example = "350.00",
        type = "number",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private BigDecimal totalPrice;

    @Schema(
        description = """
            Service duration recorded for the appointment,
            expressed in minutes.
            """,
        example = "30",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Integer durationMinutes;

    // ==========================================
    // APPOINTMENT SCHEDULE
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
    private LocalDateTime startDateTime;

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
    private LocalDateTime endDateTime;

    // ==========================================
    // APPOINTMENT STATUS
    // ==========================================

    @Schema(
        description = """
            Current lifecycle status of the appointment.
            Represented by the AppointmentStatus enumeration.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private AppointmentStatus status;

    // ==========================================
    // NOTES AND CANCELLATION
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
    private String customerNote;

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
    private String cancellationReason;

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
    private LocalDateTime createdAt;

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
    private LocalDateTime updatedAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AppointmentResponse(Appointment appointment) {

        this.id = appointment.getId();

        this.customerId =
            appointment.getCustomer().getId();

        this.customerName =
            appointment.getCustomer().getName();

        this.shopId =
            appointment.getBarberShop().getId();

        this.shopName =
            appointment.getBarberShop().getName();

        this.employeeId =
            appointment.getEmployee().getId();

        this.employeeName =
            appointment.getEmployee().getName();

        this.serviceId =
            appointment.getService().getId();

        this.serviceName =
            appointment.getServiceName();

        this.totalPrice =
            appointment.getTotalPrice();

        this.durationMinutes =
            appointment.getDurationMinutes();

        this.startDateTime =
            appointment.getStartDateTime();

        this.endDateTime =
            appointment.getEndDateTime();

        this.status = appointment.getStatus();

        this.customerNote =
            appointment.getCustomerNote();

        this.cancellationReason =
            appointment.getCancellationReason();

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