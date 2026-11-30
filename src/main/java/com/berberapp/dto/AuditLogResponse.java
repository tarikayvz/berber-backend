package com.berberapp.dto;

import java.time.Instant;
import com.berberapp.entity.AuditLog;
import com.berberapp.enums.AuditAction;
import com.berberapp.enums.AuditOutcome;

public record AuditLogResponse(Long id, Long actorUserId, String actorRole,
        AuditAction action, AuditOutcome outcome, String targetType, Long targetId,
        String requestId, String reasonCode, Instant createdAt) {
    public AuditLogResponse(AuditLog log) {
        this(log.getId(), log.getActorUserId(), log.getActorRole(), log.getAction(),
            log.getOutcome(), log.getTargetType(), log.getTargetId(), log.getRequestId(),
            log.getReasonCode(), log.getCreatedAt());
    }
}
