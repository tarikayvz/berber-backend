package com.berberapp.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import com.berberapp.config.RefreshTokenProperties;
import com.berberapp.repository.RefreshTokenRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefreshTokenCleanupServiceTest {
    private final RefreshTokenRepository tokens = mock(RefreshTokenRepository.class);
    private final RefreshTokenCleanupTransactionService worker = mock(RefreshTokenCleanupTransactionService.class);
    private final Instant now = Instant.parse("2026-02-01T00:00:00Z");
    private final Instant cutoff = now.minusSeconds(7*86400L);
    private final PageRequest page = PageRequest.of(0, 100);
    private final RefreshTokenCleanupService service = new RefreshTokenCleanupService(tokens, worker,
            new RefreshTokenProperties(), Clock.fixed(now, ZoneOffset.UTC));

    @Test void deletesCandidatesUsingRetentionCutoff() {
        UUID family = UUID.randomUUID();
        when(tokens.findCleanupCandidates(cutoff, page)).thenReturn(List.of(family), List.of());
        when(worker.deleteFamily(family, cutoff)).thenReturn(2);
        assertEquals(2L, service.cleanupExpiredTokens());
        verify(worker).deleteFamily(family, cutoff);
    }
    @Test void emptyCandidatesDoNothing() {
        when(tokens.findCleanupCandidates(cutoff, page)).thenReturn(List.of());
        assertEquals(0L, service.cleanupExpiredTokens());
        verifyNoInteractions(worker);
    }
    @Test void stopsWhenAnotherWorkerAlreadyDeletedCandidates() {
        UUID family = UUID.randomUUID();
        when(tokens.findCleanupCandidates(cutoff, page)).thenReturn(List.of(family));
        assertEquals(0L, service.cleanupExpiredTokens());
        verify(tokens).findCleanupCandidates(cutoff, page);
    }
}
