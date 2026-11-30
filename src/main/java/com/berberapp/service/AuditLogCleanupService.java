package com.berberapp.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogCleanupService {
    private final AuditLogCleanupTransactionService worker;
    private final Clock clock;
    private final int retentionDays;
    private final int batchSize;
    private final int maxBatches;

    public AuditLogCleanupService(AuditLogCleanupTransactionService worker,
            Clock clock,
            @Value("${app.audit.cleanup.retention-days:365}") int retentionDays,
            @Value("${app.audit.cleanup.batch-size:1000}") int batchSize,
            @Value("${app.audit.cleanup.max-batches:100}") int maxBatches) {
        if (retentionDays < 1 || retentionDays > 36500 || batchSize < 1
                || batchSize > 1000 || maxBatches < 1 || maxBatches > 100) {
            throw new IllegalArgumentException("Invalid audit cleanup configuration");
        }
        this.worker = worker;
        this.clock = clock;
        this.retentionDays = retentionDays;
        this.batchSize = batchSize;
        this.maxBatches = maxBatches;
    }

    @Transactional(propagation = Propagation.NEVER)
    public long cleanupExpiredLogs() {
        Instant cutoff = clock.instant().minus(retentionDays, ChronoUnit.DAYS)
                .truncatedTo(ChronoUnit.MICROS);
        long deleted = 0;
        for (int i = 0; i < maxBatches; i++) {
            int count = worker.deleteBatch(cutoff, batchSize);
            deleted += count;
            if (count < batchSize) break;
        }
        return deleted;
    }
}
