package com.berberapp.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.berberapp.service.AuditLogCleanupService;

@Component
@ConditionalOnProperty(name = "app.audit.cleanup.enabled", havingValue = "true", matchIfMissing = true)
public class AuditLogCleanupScheduler {
    private static final Logger logger = LoggerFactory.getLogger(AuditLogCleanupScheduler.class);
    private final AuditLogCleanupService cleanup;

    public AuditLogCleanupScheduler(AuditLogCleanupService cleanup) {
        this.cleanup = cleanup;
    }

    @Scheduled(cron = "${app.audit.cleanup.cron:0 0 4 * * *}",
            zone = "${app.audit.cleanup.zone:Europe/Istanbul}")
    public void cleanupExpiredLogs() {
        try {
            logger.info("Audit cleanup completed. Deleted rows: {}", cleanup.cleanupExpiredLogs());
        } catch (RuntimeException ex) {
            logger.error("Audit cleanup failed. Error type: {}", ex.getClass().getSimpleName());
        }
    }
}
