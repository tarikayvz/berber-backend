package com.berberapp.entity;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.hibernate.annotations.Check;

import com.berberapp.enums.NotificationType;
import com.berberapp.enums.NotificationReferenceType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "notifications",

    uniqueConstraints = {

        @UniqueConstraint(
            name = "uk_notification_deduplication_key",
            columnNames = "deduplication_key"
        )
    },

    indexes = {

        @Index(
            name = "idx_notification_recipient_created",
            columnList = "recipient_id, deleted, created_at, id"
        ),

        @Index(
            name = "idx_notification_recipient_unread",
            columnList = "recipient_id, deleted, is_read, created_at, id"
        ),

        @Index(
            name = "idx_notification_reference",
            columnList = "reference_type, reference_id"
        )
    }
)

// ==========================================
// DATABASE CONSISTENCY CHECK
// ==========================================

@Check(
    name = "chk_notification_consistency",

    constraints = """
        (
            (is_read = true AND read_at IS NOT NULL)
            OR
            (is_read = false AND read_at IS NULL)
        )
        AND
        (
            (deleted = true AND deleted_at IS NOT NULL)
            OR
            (deleted = false AND deleted_at IS NULL)
        )
        AND
        (
            (reference_type IS NULL AND reference_id IS NULL)
            OR
            (
                reference_type IS NOT NULL
                AND reference_id IS NOT NULL
                AND reference_id > 0
            )
        )
        """
)
public class Notification {

    private static final ZoneId ZONE_ID =
            ZoneId.of("Europe/Istanbul");

    // ==========================================
    // PRIMARY KEY
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ==========================================
    // RECIPIENT
    // ==========================================

    @ManyToOne(
        fetch = FetchType.LAZY,
        optional = false
    )
    @JoinColumn(
        name = "recipient_id",
        nullable = false
    )
    private User recipient;

    // ==========================================
    // NOTIFICATION CONTENT
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
        name = "type",
        nullable = false,
        length = 60
    )
    private NotificationType type;

    @Column(
        name = "title",
        nullable = false,
        length = 255
    )
    private String title;

    @Column(
        name = "message",
        nullable = false,
        length = 2000
    )
    private String message;

    // ==========================================
    // REFERENCE INFORMATION
    // ==========================================

    @Enumerated(EnumType.STRING)
    @Column(
        name = "reference_type",
        length = 50
    )
    private NotificationReferenceType referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    // ==========================================
    // READ STATUS
    // ==========================================

    @Column(
        name = "is_read",
        nullable = false
    )
    private boolean read = false;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    // ==========================================
    // SOFT DELETE
    // ==========================================

    @Column(
        name = "deleted",
        nullable = false
    )
    private boolean deleted = false;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    // ==========================================
    // DUPLICATE PROTECTION
    // ==========================================

    @Column(
        name = "deduplication_key",
        length = 255,
        updatable = false
    )
    private String deduplicationKey;

    // ==========================================
    // TIMESTAMP
    // ==========================================

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private LocalDateTime createdAt;

    // ==========================================
    // CONSTRUCTOR
    // ==========================================

    public Notification() {

    }

    // ==========================================
    // ENTITY LIFECYCLE
    // ==========================================

    @PrePersist
    protected void onCreate() {

        if (createdAt == null) {

            createdAt =
                    LocalDateTime.now(ZONE_ID);
        }
    }

    // ==========================================
    // BUSINESS METHODS
    // ==========================================

    public void markAsRead() {

        if (!this.read) {

            this.read = true;

            this.readAt =
                    LocalDateTime.now(ZONE_ID);
        }
    }

    public void markAsDeleted() {

        if (!this.deleted) {

            this.deleted = true;

            this.deletedAt =
                    LocalDateTime.now(ZONE_ID);
        }
    }

    // ==========================================
    // GETTERS AND SETTERS
    // ==========================================

    public Long getId() {

        return id;
    }

    public User getRecipient() {

        return recipient;
    }

    public void setRecipient(User recipient) {

        this.recipient = recipient;
    }

    public NotificationType getType() {

        return type;
    }

    public void setType(NotificationType type) {

        this.type = type;
    }

    public String getTitle() {

        return title;
    }

    public void setTitle(String title) {

        this.title = title;
    }

    public String getMessage() {

        return message;
    }

    public void setMessage(String message) {

        this.message = message;
    }

    public NotificationReferenceType getReferenceType() {

        return referenceType;
    }

    public void setReferenceType(
            NotificationReferenceType referenceType) {

        this.referenceType = referenceType;
    }

    public Long getReferenceId() {

        return referenceId;
    }

    public void setReferenceId(Long referenceId) {

        this.referenceId = referenceId;
    }

    public boolean isRead() {

        return read;
    }

    public LocalDateTime getReadAt() {

        return readAt;
    }

    public boolean isDeleted() {

        return deleted;
    }

    public LocalDateTime getDeletedAt() {

        return deletedAt;
    }

    public String getDeduplicationKey() {

        return deduplicationKey;
    }

    public void setDeduplicationKey(
            String deduplicationKey) {

        this.deduplicationKey =
                deduplicationKey;
    }

    public LocalDateTime getCreatedAt() {

        return createdAt;
    }
}