package com.berberapp.service;

import java.util.concurrent.TimeUnit;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import com.berberapp.enums.AuditAction;

@Service
public class SecurityAuditReporter {
    private final AuditLogService audit;
    private final java.util.EnumMap<AuditAction, Long> last = new java.util.EnumMap<>(AuditAction.class);
    public SecurityAuditReporter(AuditLogService audit) { this.audit = audit; }

    private synchronized boolean permit(AuditAction action) {
        long now = System.nanoTime();
        Long previous = last.get(action);
        if (previous != null && now - previous < TimeUnit.SECONDS.toNanos(1)) return false;
        last.put(action, now);
        return true;
    }

    public void report(AuditAction action, String reason) {
        if (!permit(action)) return;
        try {
            audit.recordFailure(null, null, action, null, null, reason);
        } catch (RuntimeException ex) {
            LoggerFactory.getLogger(SecurityAuditReporter.class)
                .warn("SECURITY_AUDIT_WRITE_FAILED action={} exceptionType={}", action, ex.getClass().getName());
        }
    }
}
