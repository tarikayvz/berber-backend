package com.berberapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "BarberApplicationRequest",
    description = """
        Request payload for submitting a barber shop
        application. Contains business name, location,
        contact information and an optional description.
        """
)
public class BarberApplicationRequest {

    // ==========================================
    // FIELDS
    // ==========================================

    @Schema(
        description = """
            Name of the barber shop.
            Must not be blank.
            Maximum length is 255 characters.
            """,
        example = "Modern Barber Shop",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Dukkan adi bos olamaz")
    @Size(max = 255)
    private String shopName;

    @Schema(
        description = """
            City where the barber shop is located.
            Must not be blank.
            """,
        example = "Gumushane",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Sehir bos olamaz")
    @Size(max = 255)
    private String city;

    @Schema(
        description = """
            District where the barber shop is located.
            Must not be blank.
            """,
        example = "Kelkit",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Ilce bos olamaz")
    @Size(max = 255)
    private String district;

    @Schema(
        description = """
            Full address of the barber shop.
            Must not be blank.
            Maximum length is 255 characters.
            """,
        example = "Ornek Mahallesi, Ornek Caddesi No: 10",
        minLength = 1,
        maxLength = 255,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Adres bos olamaz")
    @Size(max = 255)
    private String address;

    @Schema(
        description = """
            Contact phone number of the barber shop.
            Must not be blank.
            Maximum length is 30 characters.
            """,
        example = "+90 5XX XXX XX XX",
        minLength = 1,
        maxLength = 30,
        requiredMode = Schema.RequiredMode.REQUIRED
    )
    @NotBlank(message = "Telefon bos olamaz")
    @Size(max = 30)
    private String phone;

    @Schema(
        description = """
            Optional description of the barber shop
            and its services.
            Maximum length is 1000 characters.
            """,
        example = "Profesyonel sac ve sakal kesim hizmetleri.",
        maxLength = 1000,
        requiredMode = Schema.RequiredMode.NOT_REQUIRED
    )
    @Size(max = 1000)
    private String description;

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public String getShopName() {
        return shopName;
    }

    public void setShopName(String shopName) {
        this.shopName = shopName;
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