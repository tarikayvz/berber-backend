package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "BarberShopUpdateRequest",
    description = """
        Request payload for updating an existing
        barber shop. Contains the business name,
        location, contact information and an
        optional description.
        """
)
public class BarberShopUpdateRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Updated name of the barber shop.
            Must not be blank.
            Maximum length is 255 characters.
            """,
        example = "Modern Barber Shop",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 255)
    private String name;

    @Schema(
        description = """
            City where the barber shop is located.
            Must not be blank.
            Maximum length is 255 characters.
            """,
        example = "Gumushane",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 255)
    private String city;

    @Schema(
        description = """
            District where the barber shop is located.
            Must not be blank.
            Maximum length is 255 characters.
            """,
        example = "Kelkit",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 255)
    private String district;

    @Schema(
        description = """
            Updated full address of the barber shop.
            Must not be blank.
            Maximum length is 255 characters.
            """,
        example = "Ornek Mahallesi, Ornek Caddesi No: 15",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 255)
    private String address;

    @Schema(
        description = """
            Updated contact phone number of the barber shop.
            Must not be blank.
            Maximum length is 30 characters.
            """,
        example = "+90 5XX XXX XX XX",
        minLength = 1,
        maxLength = 30,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank
    @Size(max = 30)
    private String phone;

    @Schema(
        description = """
            Optional updated description of the barber shop.
            Maximum length is 1000 characters.
            """,
        example = "Modern sac ve sakal kesim hizmetleri.",
        maxLength = 1000,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 1000)
    private String description;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}