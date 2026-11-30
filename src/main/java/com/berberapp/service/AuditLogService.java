package com.berberapp.service;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.entity.AuditLog;
import com.berberapp.enums.AuditAction;
import com.berberapp.enums.AuditOutcome;
import com.berberapp.repository.AuditLogRepository;

@Service
public class AuditLogService {
    private final AuditLogRepository repository;
    private final Clock clock;

    public AuditLogService(AuditLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSuccess(Long actorId, String actorRole, AuditAction action,
            String targetType, Long targetId, String reasonCode) {
        save(actorId, actorRole, action, AuditOutcome.SUCCESS, targetType, targetId, reasonCode);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Long actorId, String actorRole, AuditAction action,
            String targetType, Long targetId, String reasonCode) {
        save(actorId, actorRole, action, AuditOutcome.FAILURE, targetType, targetId, reasonCode);
    }

    // A rejected operation whose security changes must commit atomically.
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordCommittedFailure(Long actorId, String actorRole, AuditAction action,
            String targetType, Long targetId, String reasonCode) {
        save(actorId, actorRole, action, AuditOutcome.FAILURE, targetType, targetId, reasonCode);
    }

    private void save(Long actorId, String actorRole, AuditAction action, AuditOutcome outcome,
            String targetType, Long targetId, String reasonCode) {
        repository.save(new AuditLog(actorId, actorRole, action, outcome, targetType,
            targetId, MDC.get("requestId"), reasonCode, clock.instant().truncatedTo(ChronoUnit.MICROS)));
    }
}
