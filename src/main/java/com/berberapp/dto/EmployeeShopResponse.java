package com.berberapp.dto;

import com.berberapp.entity.BarberShop;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "EmployeeShopResponse",
    description = """
        Response payload containing information
        about the barber shop associated with
        the authenticated employee.

        Includes shop identification, name,
        location, contact information and
        optional business description.
        """
)
public class EmployeeShopResponse {

    // ==========================================
    // SHOP IDENTIFICATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop
            associated with the employee.
            """,
        example = "3",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long shopId;

    @Schema(
        description = """
            Name of the barber shop
            associated with the employee.
            """,
        example = "Modern Barber Shop",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String name;

    // ==========================================
    // LOCATION INFORMATION
    // ==========================================

    @Schema(
        description = """
            City in which the barber shop
            is located.
            """,
        example = "Gumushane",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String city;

    @Schema(
        description = """
            District in which the barber shop
            is located.
            """,
        example = "Kelkit",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String district;

    @Schema(
        description = """
            Physical address of the barber shop.
            """,
        example = "Ornek Mahallesi, Ornek Caddesi No: 10",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String address;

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
    private final String phone;

    // ==========================================
    // BUSINESS INFORMATION
    // ==========================================

    @Schema(
        description = """
            Optional description of the barber shop.

            May be null if no business description
            has been specified.
            """,
        example = "Profesyonel sac ve sakal kesim hizmetleri.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String description;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public EmployeeShopResponse(BarberShop shop) {

        this.shopId = shop.getId();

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

    public Long getShopId() {
        return shopId;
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