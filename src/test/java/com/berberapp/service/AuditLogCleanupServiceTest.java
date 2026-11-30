package com.berberapp.service;

import java.time.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditLogCleanupServiceTest {
    private final Instant now = Instant.parse("2026-11-29T00:00:00Z");
    private final Instant cutoff = now.minus(Duration.ofDays(365));
    private final AuditLogCleanupTransactionService worker = mock(AuditLogCleanupTransactionService.class);
    private AuditLogCleanupService service(int max) {
        return new AuditLogCleanupService(worker, Clock.fixed(now, ZoneOffset.UTC), 365, 1000, max);
    }
    @Test void stopsOnEmptyBatch() {
        assertEquals(0L, service(100).cleanupExpiredLogs());
        verify(worker).deleteBatch(cutoff, 1000);
        verifyNoMoreInteractions(worker);
    }
    @Test void sumsBatchesAndStopsOnPartialBatch() {
        when(worker.deleteBatch(cutoff, 1000)).thenReturn(1000, 12);
        assertEquals(1012L, service(100).cleanupExpiredLogs());
        verify(worker, times(2)).deleteBatch(cutoff, 1000);
    }
    @Test void respectsMaximumBatches() {
        when(worker.deleteBatch(cutoff, 1000)).thenReturn(1000);
        assertEquals(100000L, service(100).cleanupExpiredLogs());
        verify(worker, times(100)).deleteBatch(cutoff, 1000);
    }
    @Test void rejectsInvalidConfiguration() {
        Clock clock = Clock.fixed(now, ZoneOffset.UTC);
        assertThrows(IllegalArgumentException.class, () -> new AuditLogCleanupService(worker, clock, 0, 1000, 100));
        assertThrows(IllegalArgumentException.class, () -> new AuditLogCleanupService(worker, clock, 365, 1001, 100));
        assertThrows(IllegalArgumentException.class, () -> new AuditLogCleanupService(worker, clock, 365, 1000, 101));
    }
}
