package com.berberapp.scheduler;

import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Scheduled;
import com.berberapp.service.RefreshTokenCleanupService;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RefreshTokenCleanupSchedulerTest {
    @Test
    void delegatesCleanup() {
        var service = mock(RefreshTokenCleanupService.class);
        new RefreshTokenCleanupScheduler(service).cleanupExpiredTokens();
        verify(service).cleanupExpiredTokens();
    }

    @Test
    void handlesCleanupFailure() {
        var service = mock(RefreshTokenCleanupService.class);
        when(service.cleanupExpiredTokens()).thenThrow(new IllegalStateException());
        assertDoesNotThrow(() -> new RefreshTokenCleanupScheduler(service).cleanupExpiredTokens());
        verify(service).cleanupExpiredTokens();
    }

    @Test
    void declaresConfiguredSchedule() throws Exception {
        var schedule = RefreshTokenCleanupScheduler.class
                .getMethod("cleanupExpiredTokens").getAnnotation(Scheduled.class);
        assertNotNull(schedule);
        assertEquals("${app.security.refresh-token.cleanup.cron:0 0 3 * * *}", schedule.cron());
        assertEquals("${app.security.refresh-token.cleanup.zone:Europe/Istanbul}", schedule.zone());
    }
}
