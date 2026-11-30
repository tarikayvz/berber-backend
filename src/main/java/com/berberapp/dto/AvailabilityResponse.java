package com.berberapp.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.ArraySchema;

@Schema(
    name = "AvailabilityResponse",
    description = """
        Response payload containing appointment availability
        for a specific employee, service and date.
        Includes barber shop information, employee details,
        service pricing, duration and available time slots.
        """
)
public class AvailabilityResponse {

    // ==========================================
    // BARBER SHOP INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop
            associated with the availability result.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long shopId;

    // ==========================================
    // EMPLOYEE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the employee
            whose availability is being returned.
            """,
        example = "5",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long employeeId;

    @Schema(
        description = "Full name of the selected employee.",
        example = "Ahmet Kaya",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String employeeName;

    // ==========================================
    // SERVICE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the selected
            barber service.
            """,
        example = "2",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long serviceId;

    @Schema(
        description = "Name of the selected barber service.",
        example = "Sac ve sakal kesimi",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String serviceName;

    @Schema(
        description = """
            Price of the selected barber service.
            """,
        example = "350.00",
        type = "number",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private BigDecimal price;

    @Schema(
        description = """
            Duration of the selected service,
            expressed in minutes.
            """,
        example = "30",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Integer durationMinutes;

    // ==========================================
    // AVAILABILITY INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date for which appointment availability
            is calculated.
            Uses ISO-8601 date format.
            """,
        type = "string",
        format = "date",
        example = "2026-12-01",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDate date;

    @ArraySchema(
        arraySchema = @Schema(
            description = """
                List of available appointment time slots
                for the selected employee, service and date.
                """,
            accessMode = Schema.AccessMode.READ_ONLY
        ),
        schema = @Schema(
            implementation = AvailableSlotResponse.class
        )
    )
    private List<AvailableSlotResponse> availableSlots;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public AvailabilityResponse(
            Long shopId,
            Long employeeId,
            String employeeName,
            Long serviceId,
            String serviceName,
            BigDecimal price,
            Integer durationMinutes,
            LocalDate date,
            List<AvailableSlotResponse> availableSlots) {

        this.shopId = shopId;
        this.employeeId = employeeId;
        this.employeeName = employeeName;
        this.serviceId = serviceId;
        this.serviceName = serviceName;
        this.price = price;
        this.durationMinutes = durationMinutes;
        this.date = date;
        this.availableSlots = availableSlots;
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getShopId() {
        return shopId;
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

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public LocalDate getDate() {
        return date;
    }

    public List<AvailableSlotResponse> getAvailableSlots() {
        return availableSlots;
    }
}