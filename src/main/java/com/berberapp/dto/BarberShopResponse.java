package com.berberapp.dto;

import com.berberapp.entity.BarberShop;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "BarberShopResponse",
    description = """
        Response payload containing general information
        about a barber shop, including its name,
        location, contact information and description.
        """
)
public class BarberShopResponse {

    // ==========================================
    // BARBER SHOP INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long id;

    @Schema(
        description = "Name of the barber shop.",
        example = "Modern Barber Shop",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String name;

    // ==========================================
    // LOCATION INFORMATION
    // ==========================================

    @Schema(
        description = """
            City in which the barber shop is located.
            """,
        example = "Gumushane",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String city;

    @Schema(
        description = """
            District in which the barber shop is located.
            """,
        example = "Kelkit",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String district;

    @Schema(
        description = """
            Address of the barber shop.
            """,
        example = "Ornek Mahallesi, Ornek Caddesi No: 10",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String address;

    // ==========================================
    // CONTACT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Contact phone number of the barber shop.
            """,
        example = "+90 5XX XXX XX XX",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String phone;

    // ==========================================
    // ADDITIONAL INFORMATION
    // ==========================================

    @Schema(
        description = """
            Optional description of the barber shop.
            May be null if no description was provided.
            """,
        example = "Profesyonel sac ve sakal kesim hizmetleri.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String description;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberShopResponse(BarberShop shop) {

        this.id = shop.getId();
        this.name = shop.getName();
        this.city = shop.getCity();
        this.district = shop.getDistrict();
        this.address = shop.getAddress();
        this.phone = shop.getPhone();
        this.description = shop.getDescription();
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

    public String getCity() {
        return city;
    }

    public String getDistrict() {
        return district;
    }

    public String getAddress() {
        return address;
    }

    public String getPhone() {
        return phone;
    }

    public String getDescription() {
        return description;
    }
}