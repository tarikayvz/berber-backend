package com.berberapp.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import com.berberapp.service.RefreshTokenCleanupService;

@Component
@ConditionalOnProperty(name = "app.security.refresh-token.cleanup.enabled", havingValue = "true", matchIfMissing = true)
public class RefreshTokenCleanupScheduler {
    private static final Logger logger = LoggerFactory.getLogger(RefreshTokenCleanupScheduler.class);
    private final RefreshTokenCleanupService cleanup;

    public RefreshTokenCleanupScheduler(RefreshTokenCleanupService cleanup) {
        this.cleanup = cleanup;
    }

    @Scheduled(cron = "${app.security.refresh-token.cleanup.cron:0 0 3 * * *}",
            zone = "${app.security.refresh-token.cleanup.zone:Europe/Istanbul}")
    public void cleanupExpiredTokens() {
        try {
            logger.info("Refresh token cleanup completed. Deleted rows: {}", cleanup.cleanupExpiredTokens());
        } catch (RuntimeException ex) {
            logger.error("Refresh token cleanup failed. Error type: {}", ex.getClass().getSimpleName());
        }
    }
}
