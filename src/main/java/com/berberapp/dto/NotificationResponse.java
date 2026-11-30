package com.berberapp.dto;

import java.time.LocalDateTime;

import com.berberapp.entity.Notification;
import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(
    name = "NotificationResponse",
    description = """
        Response payload containing notification
        information for the authenticated user.

        Includes notification identification, type,
        title, message, related resource information,
        read status and notification timestamps.

        Used in individual notification operations
        and paginated notification responses.
        """
)
public class NotificationResponse {

    // ==========================================
    // NOTIFICATION IDENTIFICATION
    // ==========================================

    @Schema(
        description = """
            Unique identifier of the notification.
            """,
        example = "125",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long id;

    // ==========================================
    // NOTIFICATION CONTENT
    // ==========================================

    @Schema(
        description = """
            Type of the notification.

            Represented by the NotificationType
            enumeration.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final NotificationType type;

    @Schema(
        description = """
            Short title describing the notification.
            """,
        example = "Randevu Hatirlatmasi",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String title;

    @Schema(
        description = """
            Detailed notification message
            displayed to the recipient.
            """,
        example = "Yaklasan bir randevunuz bulunmaktadir.",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final String message;

    // ==========================================
    // REFERENCE INFORMATION
    // ==========================================

    @Schema(
        description = """
            Type of the resource associated
            with the notification.

            Represented by the
            NotificationReferenceType enumeration.

            Used together with referenceId to
            identify the related resource.
            """,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final NotificationReferenceType referenceType;

    @Schema(
        description = """
            Identifier of the resource associated
            with the notification.

            Should be interpreted together with
            the referenceType field.
            """,
        example = "42",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final Long referenceId;

    // ==========================================
    // READ STATUS
    // ==========================================

    @Schema(
        description = """
            Indicates whether the notification
            has been marked as read.

            True indicates a read notification.
            False indicates an unread notification.
            """,
        example = "false",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final boolean read;

    @Schema(
        description = """
            Date and time when the notification
            was marked as read.

            May be null for unread notifications.

            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T11:30:00",
        nullable = true,
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime readAt;

    // ==========================================
    // AUDIT INFORMATION
    // ==========================================

    @Schema(
        description = """
            Date and time when the notification
            record was created.

            Uses ISO-8601 local date-time format
            without a timezone offset.
            """,
        type = "string",
        format = "local-date-time",
        example = "2026-11-27T10:00:00",
        accessMode = Schema.AccessMode.READ_ONLY
    )
    private final LocalDateTime createdAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public NotificationResponse(
            Notification notification) {

        this.id =
                notification.getId();

        this.type =
                notification.getType();

        this.title =
                notification.getTitle();

        this.message =
                notification.getMessage();

        this.referenceType =
                notification.getReferenceType();

        this.referenceId =
                notification.getReferenceId();

        this.read =
                notification.isRead();

        this.readAt =
                notification.getReadAt();

        this.createdAt =
                notification.getCreatedAt();
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {

        return id;
    }

    public NotificationType getType() {

        return type;
    }

    public String getTitle() {

        return title;
    }

    public String getMessage() {

        return message;
    }

    public NotificationReferenceType getReferenceType() {

        return referenceType;
    }

    public Long getReferenceId() {

        return referenceId;
    }

    public boolean isRead() {

        return read;
    }

    public LocalDateTime getReadAt() {

        return readAt;
    }

    public LocalDateTime getCreatedAt() {

        return createdAt;
    }
}