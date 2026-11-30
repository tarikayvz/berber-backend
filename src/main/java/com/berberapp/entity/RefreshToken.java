package com.berberapp.entity;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

import com.berberapp.enums.RefreshTokenRevocationReason;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "refresh_tokens", schema = "public")
public class RefreshToken {

    // ==========================================
    // FIELDS
    // ==========================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(
        name = "user_id",
        nullable = false,
        updatable = false
    )
    private User user;

    @Column(
        name = "token_hash",
        nullable = false,
        unique = true,
        length = 64,
        updatable = false
    )
    private String tokenHash;

    @Column(
        name = "family_id",
        nullable = false,
        updatable = false
    )
    private UUID familyId;

    @Column(
        name = "token_version",
        nullable = false,
        updatable = false
    )
    private long tokenVersion;

    @Column(
        name = "created_at",
        nullable = false,
        updatable = false
    )
    private Instant createdAt;

    @Column(
        name = "expires_at",
        nullable = false,
        updatable = false
    )
    private Instant expiresAt;

    @Column(name = "used_at")
    private Instant usedAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(
        name = "replaced_by_id",
        unique = true
    )
    private RefreshToken replacedBy;

    @Enumerated(EnumType.STRING)
    @Column(
        name = "revocation_reason",
        length = 50
    )
    private RefreshTokenRevocationReason revocationReason;

    // ==========================================
    // CONSTRUCTORS
    // ==========================================

    protected RefreshToken() {
        // Required by JPA
    }

    public RefreshToken(
            User user,
            String tokenHash,
            UUID familyId,
            long tokenVersion,
            Instant createdAt,
            Instant expiresAt) {

        this.user = Objects.requireNonNull(
            user,
            "User cannot be null"
        );

        this.familyId = Objects.requireNonNull(
            familyId,
            "Family ID cannot be null"
        );

        if (tokenHash == null
                || !tokenHash.matches("[0-9a-f]{64}")) {

            throw new IllegalArgumentException(
                "Invalid refresh token hash"
            );
        }

        if (tokenVersion < 0) {

            throw new IllegalArgumentException(
                "Token version cannot be negative"
            );
        }

        this.createdAt = normalize(createdAt);
        this.expiresAt = normalize(expiresAt);

        if (!this.expiresAt.isAfter(this.createdAt)) {

            throw new IllegalArgumentException(
                "Expiration must be after creation"
            );
        }

        this.tokenHash = tokenHash;
        this.tokenVersion = tokenVersion;
    }

    // ==========================================
    // TOKEN STATUS METHODS
    // ==========================================

    public boolean isUsed() {

        return usedAt != null;
    }

    public boolean isRevoked() {

        return revokedAt != null;
    }

    public boolean isExpired(Instant now) {

        Instant currentTime = normalize(now);

        return !expiresAt.isAfter(currentTime);
    }

    public boolean isActive(Instant now) {

        Instant currentTime = normalize(now);

        return !isUsed()
            && !isRevoked()
            && !currentTime.isBefore(createdAt)
            && !isExpired(currentTime);
    }

    public boolean hasReplacement() {

        return replacedBy != null;
    }

    public boolean matchesTokenVersion(
            long currentTokenVersion) {

        return tokenVersion == currentTokenVersion;
    }

    // ==========================================
    // TOKEN LIFECYCLE METHODS
    // ==========================================

    public void markAsUsed(Instant now) {

        Instant usedTime = normalize(now);

        if (!isActive(usedTime)) {

            throw new IllegalStateException(
                "Refresh token is not active"
            );
        }

        this.usedAt = usedTime;
    }

    public void revoke(
            RefreshTokenRevocationReason reason,
            Instant now) {

        Objects.requireNonNull(
            reason,
            "Revocation reason cannot be null"
        );

        Instant revocationTime = normalize(now);

        if (isRevoked()) {
            return;
        }

        if (revocationTime.isBefore(createdAt)
                || (usedAt != null
                    && revocationTime.isBefore(usedAt))) {

            throw new IllegalArgumentException(
                "Invalid revocation time"
            );
        }

        this.revokedAt = revocationTime;
        this.revocationReason = reason;
    }

    public void assignReplacement(
            RefreshToken replacement) {

        Objects.requireNonNull(
            replacement,
            "Replacement token cannot be null"
        );

        if (!isUsed()) {

            throw new IllegalStateException(
                "Token must be used before replacement"
            );
        }

        if (isRevoked()) {

            throw new IllegalStateException(
                "Revoked token cannot be replaced"
            );
        }

        if (hasReplacement()) {

            throw new IllegalStateException(
                "Token already has a replacement"
            );
        }

        if (replacement == this
                || (id != null
                    && id.equals(replacement.getId()))) {

            throw new IllegalArgumentException(
                "Token cannot replace itself"
            );
        }

        if (id == null || replacement.getId() == null) {

            throw new IllegalStateException(
                "Tokens must be persisted before linking"
            );
        }

        if (!familyId.equals(replacement.getFamilyId())) {

            throw new IllegalArgumentException(
                "Replacement must belong to same family"
            );
        }

        if (user.getId() == null
                || !user.getId().equals(
                    replacement.getUser().getId())) {

            throw new IllegalArgumentException(
                "Replacement must belong to same user"
            );
        }

        if (tokenVersion != replacement.getTokenVersion()) {

            throw new IllegalArgumentException(
                "Replacement token version mismatch"
            );
        }

        if (replacement.isUsed()
                || replacement.isRevoked()) {

            throw new IllegalArgumentException(
                "Replacement token must be unused"
            );
        }

        if (!expiresAt.equals(replacement.getExpiresAt())) {

            throw new IllegalArgumentException(
                "Replacement expiration mismatch"
            );
        }

        if (replacement.getCreatedAt().isBefore(usedAt)) {

            throw new IllegalArgumentException(
                "Invalid replacement creation time"
            );
        }

        this.replacedBy = replacement;
    }

    // ==========================================
    // PRIVATE HELPER METHODS
    // ==========================================

    private static Instant normalize(Instant instant) {

        return Objects.requireNonNull(
            instant,
            "Timestamp cannot be null"
        ).truncatedTo(ChronoUnit.MICROS);
    }

    // ==========================================
    // GETTERS
    // ==========================================

    public Long getId() {

        return id;
    }

    public User getUser() {

        return user;
    }

    public String getTokenHash() {

        return tokenHash;
    }

    public UUID getFamilyId() {

        return familyId;
    }

    public long getTokenVersion() {

        return tokenVersion;
    }

    public Instant getCreatedAt() {

        return createdAt;
    }

    public Instant getExpiresAt() {

        return expiresAt;
    }

    public Instant getUsedAt() {

        return usedAt;
    }

    public Instant getRevokedAt() {

        return revokedAt;
    }

    public RefreshToken getReplacedBy() {

        return replacedBy;
    }

    public RefreshTokenRevocationReason
            getRevocationReason() {

        return revocationReason;
    }
}