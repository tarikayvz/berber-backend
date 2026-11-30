package com.berberapp.entity;

import java.time.Instant;
import java.util.Objects;
import jakarta.persistence.*;
import com.berberapp.enums.AuditAction;
import com.berberapp.enums.AuditOutcome;

@Entity
@Table(name = "audit_logs", schema = "public")
public class AuditLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "actor_user_id", updatable = false)
    private Long actorUserId;
    @Column(name = "actor_role", length = 30, updatable = false)
    private String actorRole;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 60, updatable = false)
    private AuditAction action;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, updatable = false)
    private AuditOutcome outcome;
    @Column(name = "target_type", length = 50, updatable = false)
    private String targetType;
    @Column(name = "target_id", updatable = false)
    private Long targetId;
    @Column(name = "request_id", length = 36, updatable = false)
    private String requestId;
    @Column(name = "reason_code", length = 80, updatable = false)
    private String reasonCode;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AuditLog() {}

    public AuditLog(Long actorUserId, String actorRole, AuditAction action,
            AuditOutcome outcome, String targetType, Long targetId,
            String requestId, String reasonCode, Instant createdAt) {
        if (actorUserId != null && actorUserId <= 0) throw new IllegalArgumentException("Invalid actor ID");
        if (targetId != null && (targetId <= 0 || targetType == null)) throw new IllegalArgumentException("Invalid target");
        this.actorUserId = actorUserId;
        this.actorRole = code(actorRole, 30);
        this.action = Objects.requireNonNull(action);
        this.outcome = Objects.requireNonNull(outcome);
        this.targetType = code(targetType, 50);
        this.targetId = targetId;
        this.requestId = requestId == null ? null : java.util.UUID.fromString(requestId).toString();
        this.reasonCode = code(reasonCode, 80);
        this.createdAt = Objects.requireNonNull(createdAt);
    }
    private static String code(String value, int max) {
        if (value != null && (value.length() > max || !value.matches("[A-Z][A-Z0-9_]*")))
            throw new IllegalArgumentException("Invalid audit code");
        return value;
    }
    public Long getId() { return id; }
    public Long getActorUserId() { return actorUserId; }
    public String getActorRole() { return actorRole; }
    public AuditAction getAction() { return action; }
    public AuditOutcome getOutcome() { return outcome; }
    public String getTargetType() { return targetType; }
    public Long getTargetId() { return targetId; }
    public String getRequestId() { return requestId; }
    public String getReasonCode() { return reasonCode; }
    public Instant getCreatedAt() { return createdAt; }
}
