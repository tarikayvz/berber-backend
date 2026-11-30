package com.berberapp.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.berberapp.entity.BarberService;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "BarberServiceResponse",
    description = """
        Response payload containing detailed information
        about a barber shop service, including its name,
        description, price, duration, activation status,
        associated barber shop and creation timestamp.
        """
)
public class BarberServiceResponse {

    // ==========================================
    // SERVICE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber service.
            """,
        example = "2",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long id;

    @Schema(
        description = "Name of the barber service.",
        example = "Sac ve sakal kesimi",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String name;

    @Schema(
        description = """
            Optional description of the barber service.
            May be null if no description was provided.
            """,
        example = "Profesyonel sac ve sakal kesim hizmeti.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String description;

    // ==========================================
    // PRICING AND DURATION
    // ==========================================

    @Schema(
        description = """
            Current price of the barber service.
            """,
        example = "350.00",
        type = "number",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private BigDecimal price;

    @Schema(
        description = """
            Duration of the barber service,
            expressed in minutes.
            """,
        example = "30",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Integer durationMinutes;

    // ==========================================
    // SERVICE STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the barber service
            is currently active.
            True means active and false means inactive.
            """,
        example = "true",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private boolean active;

    // ==========================================
    // BARBER SHOP INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop
            to which the service belongs.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long shopId;

    // ==========================================
    // AUDIT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the barber service
            record was created.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDateTime createdAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberServiceResponse(BarberService service) {

        this.id = service.getId();
        this.name = service.getName();
        this.description = service.getDescription();
        this.price = service.getPrice();
        this.durationMinutes = service.getDurationMinutes();
        this.active = service.isActive();
        this.shopId = service.getBarberShop().getId();
        this.createdAt = service.getCreatedAt();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public boolean isActive() {
        return active;
    }

    public Long getShopId() {
        return shopId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}