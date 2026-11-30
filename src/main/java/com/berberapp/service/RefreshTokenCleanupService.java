package com.berberapp.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import com.berberapp.config.RefreshTokenProperties;
import com.berberapp.repository.RefreshTokenRepository;

@Service
public class RefreshTokenCleanupService {
    private final RefreshTokenRepository tokens;
    private final RefreshTokenCleanupTransactionService worker;
    private final RefreshTokenProperties properties;
    private final Clock clock;

    public RefreshTokenCleanupService(RefreshTokenRepository tokens,
            RefreshTokenCleanupTransactionService worker,
            RefreshTokenProperties properties, Clock clock) {
        this.tokens = tokens;
        this.worker = worker;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.NEVER)
    public long cleanupExpiredTokens() {
        Instant cutoff = clock.instant().minus(properties.getRetention())
                .truncatedTo(ChronoUnit.MICROS);
        long deleted = 0;
        // Bound the work of each scheduled execution.
        for (int batch = 0; batch < 100; batch++) {
            var families = tokens.findCleanupCandidates(cutoff, PageRequest.of(0, 100));
            if (families.isEmpty()) break;
            long count = 0;
            for (UUID family : families) count += worker.deleteFamily(family, cutoff);
            deleted += count;
            if (count == 0) break;
        }
        return deleted;
    }
}
