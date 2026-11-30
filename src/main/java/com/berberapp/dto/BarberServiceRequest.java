package com.berberapp.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "BarberServiceRequest",
    description = """
        Request payload for creating or updating
        a barber shop service. Contains the service
        name, optional description, price and duration.
        """
)
public class BarberServiceRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Name of the barber shop service.
            Must not be blank.
            Maximum length is 255 characters.
            """,
        example = "Sac Kesimi",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Hizmet adi zorunludur")
    @Size(max = 255)
    private String name;

    @Schema(
        description = """
            Optional description of the service.
            Maximum length is 1000 characters.
            """,
        example = "Profesyonel sac kesimi ve sekillendirme.",
        maxLength = 1000,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 1000)
    private String description;

    @Schema(
        description = """
            Price of the service.
            Must be greater than or equal to zero.
            Supports up to 8 integer digits
            and 2 fractional digits.
            """,
        example = "350.00",
        minimum = "0.00",
        maximum = "99999999.99",
        multipleOf = 0.01,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Hizmet fiyati zorunludur")
    @DecimalMin(
        value = "0.00",
        message = "Hizmet fiyati negatif olamaz")
    @Digits(
        integer = 8,
        fraction = 2,
        message = "Gecersiz fiyat formati")
    private BigDecimal price;

    @Schema(
        description = """
            Duration of the service in minutes.
            Must be between 5 and 480 minutes inclusive.
            """,
        example = "30",
        minimum = "5",
        maximum = "480",
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotNull(message = "Hizmet suresi zorunludur")
    @Min(
        value = 5,
        message = "Hizmet suresi en az 5 dakika olmalidir")
    @Max(
        value = 480,
        message = "Hizmet suresi en fazla 480 dakika olabilir")
    private Integer durationMinutes;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public Integer getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(Integer durationMinutes) {
        this.durationMinutes = durationMinutes;
    }
}