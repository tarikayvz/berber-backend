package com.berberapp.dto;

import java.time.LocalDateTime;

import com.berberapp.entity.BarberApplication;
import com.berberapp.enums.ApplicationStatus;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "BarberApplicationResponse",
    description = """
        Response payload containing detailed information
        about a barber shop application.
        Includes proposed shop details, contact information,
        application status, creation date, review date
        and rejection reason when applicable.
        """
)
public class BarberApplicationResponse {

    // ==========================================
    // APPLICATION INFORMATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the barber shop application.
            """,
        example = "1",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private Long id;

    // ==========================================
    // BARBER SHOP INFORMATION
    // ==========================================

    @Schema(
        description = "Proposed name of the barber shop.",
        example = "Modern Barber Shop",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String shopName;

    @Schema(
        description = """
            City in which the proposed barber shop
            is located.
            """,
        example = "Gumushane",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String city;

    @Schema(
        description = """
            District in which the proposed barber shop
            is located.
            """,
        example = "Kelkit",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String district;

    @Schema(
        description = """
            Address of the proposed barber shop.
            """,
        example = "Ornek Mahallesi, Ornek Caddesi No: 10",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String address;

    @Schema(
        description = """
            Contact phone number provided
            in the barber shop application.
            """,
        example = "+90 5XX XXX XX XX",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String phone;

    @Schema(
        description = """
            Optional description provided by the applicant
            about the proposed barber shop.
            May be null if no description was provided.
            """,
        example = "Profesyonel sac ve sakal kesim hizmetleri.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String description;

    // ==========================================
    // APPLICATION STATUS
    // ==========================================

    @Schema(
        description = """
            Current review status of the barber shop
            application, represented by the
            ApplicationStatus enumeration.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private ApplicationStatus status;

    // ==========================================
    // AUDIT AND REVIEW INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the barber shop
            application was created.
            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDateTime createdAt;

    @Schema(
        description = """
            Date and time when the application
            was reviewed.
            May be null if the application
            has not yet been reviewed.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T14:30:00",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private LocalDateTime reviewedAt;

    @Schema(
        description = """
            Rejection reason recorded for the application.
            May be null if no rejection reason
            has been recorded.
            """,
        example = "Basvuru bilgileri eksik veya gecersiz.",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private String rejectionReason;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public BarberApplicationResponse(
            BarberApplication application) {

        this.id = application.getId();
        this.shopName = application.getShopName();
        this.city = application.getCity();
        this.district = application.getDistrict();
        this.address = application.getAddress();
        this.phone = application.getPhone();
        this.description = application.getDescription();
        this.status = application.getStatus();
        this.createdAt = application.getCreatedAt();
        this.reviewedAt = application.getReviewedAt();
        this.rejectionReason = application.getRejectionReason();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {
        return id;
    }

    public String getShopName() {
        return shopName;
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

    public ApplicationStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }
}