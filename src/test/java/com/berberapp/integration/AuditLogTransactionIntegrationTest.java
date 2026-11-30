package com.berberapp.integration;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.support.TransactionTemplate;
import com.berberapp.enums.*;
import com.berberapp.entity.AuditLog;
import com.berberapp.repository.AuditLogRepository;
import com.berberapp.service.AuditLogService;
import static org.junit.jupiter.api.Assertions.*;

class AuditLogTransactionIntegrationTest extends BaseIntegrationTest {
    @Autowired private AuditLogService service;
    @Autowired private AuditLogRepository repository;
    @Autowired private TransactionTemplate tx;

    @Test void successRequiresTransaction() {
        assertThrows(IllegalTransactionStateException.class, this::success);
    }
    @Test void successCommits() { withRequest(() -> tx.executeWithoutResult(s -> success()), 1); }
    @Test void successRollsBack() { withRequest(() -> tx.executeWithoutResult(s -> { success(); s.setRollbackOnly(); }), 0); }
    @Test void independentFailureSurvivesRollback() {
        withRequest(() -> tx.executeWithoutResult(s -> {
            service.recordFailure(null, null, AuditAction.LOGIN_FAILED, null, null, "INVALID_CREDENTIALS");
            s.setRollbackOnly();
        }), 1);
    }
    @Test void committedFailureRollsBackWithTransaction() {
        withRequest(() -> tx.executeWithoutResult(s -> {
            service.recordCommittedFailure(1L, "CUSTOMER", AuditAction.TOKEN_REUSE_DETECTED, "USER", 1L, "TOKEN_REUSE");
            s.setRollbackOnly();
        }), 0);
    }
    private void success() { service.recordSuccess(1L, "CUSTOMER", AuditAction.LOGIN_SUCCESS, "USER", 1L, null); }
    private void withRequest(Runnable work, long expected) {
        String id = UUID.randomUUID().toString();
        String previous = MDC.get("requestId");
        try {
            MDC.put("requestId", id);
            work.run();
            assertEquals(expected, repository.count((root, query, cb) -> cb.equal(root.get("requestId"), id)));
        } finally {
            if (previous == null) MDC.remove("requestId"); else MDC.put("requestId", previous);
        }
    }
}
