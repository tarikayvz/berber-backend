package com.berberapp.scheduler;

import com.berberapp.service.AuditLogCleanupService;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditLogCleanupSchedulerTest {
    private final AuditLogCleanupService service = mock(AuditLogCleanupService.class);
    private final AuditLogCleanupScheduler scheduler = new AuditLogCleanupScheduler(service);
    @Test void invokesCleanup() {
        scheduler.cleanupExpiredLogs();
        verify(service).cleanupExpiredLogs();
    }
    @Test void handlesFailure() {
        when(service.cleanupExpiredLogs()).thenThrow(new IllegalStateException("test"));
        assertDoesNotThrow(scheduler::cleanupExpiredLogs);
        verify(service).cleanupExpiredLogs();
    }
    @Test void declaresSchedule() throws Exception {
        Scheduled s = AuditLogCleanupScheduler.class.getMethod("cleanupExpiredLogs").getAnnotation(Scheduled.class);
        assertNotNull(s);
        assertEquals("${app.audit.cleanup.cron:0 0 4 * * *}", s.cron());
        assertEquals("${app.audit.cleanup.zone:Europe/Istanbul}", s.zone());
    }
}
