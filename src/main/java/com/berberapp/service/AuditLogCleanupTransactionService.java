package com.berberapp.service;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.repository.AuditLogRepository;

@Service
public class AuditLogCleanupTransactionService {
    private final AuditLogRepository repository;

    public AuditLogCleanupTransactionService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public int deleteBatch(Instant cutoff, int batchSize) {
        if (cutoff == null || batchSize < 1 || batchSize > 1000) {
            throw new IllegalArgumentException("Invalid audit cleanup parameters");
        }
        return repository.deleteExpiredBatch(cutoff, batchSize);
    }
}
