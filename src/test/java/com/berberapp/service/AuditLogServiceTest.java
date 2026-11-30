package com.berberapp.service;

import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.mockito.ArgumentCaptor;
import com.berberapp.entity.AuditLog;
import com.berberapp.enums.*;
import com.berberapp.repository.AuditLogRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuditLogServiceTest {
    private final Instant now = Instant.parse("2026-11-28T12:00:00.123456789Z");
    private final AuditLogRepository repo = mock(AuditLogRepository.class);
    private final AuditLogService service = new AuditLogService(repo, Clock.fixed(now, ZoneOffset.UTC));

    @Test void recordsSuccessWithRequestIdAndClock() {
        String requestId = UUID.randomUUID().toString();
        String previous = MDC.get("requestId");
        try {
            MDC.put("requestId", requestId);
            service.recordSuccess(1L, "CUSTOMER", AuditAction.LOGIN_SUCCESS, "USER", 1L, null);
            AuditLog log = captured();
            assertEquals(requestId, log.getRequestId());
            assertEquals(1L, log.getActorUserId());
            assertEquals("CUSTOMER", log.getActorRole());
            assertEquals(AuditAction.LOGIN_SUCCESS, log.getAction());
            assertEquals(AuditOutcome.SUCCESS, log.getOutcome());
            assertEquals("USER", log.getTargetType());
            assertEquals(1L, log.getTargetId());
            assertEquals(Instant.parse("2026-11-28T12:00:00.123456Z"), log.getCreatedAt());
        } finally {
            if (previous == null) MDC.remove("requestId"); else MDC.put("requestId", previous);
        }
    }
    @Test void recordsFailureWithoutActor() {
        service.recordFailure(null, null, AuditAction.LOGIN_FAILED, null, null, "INVALID_CREDENTIALS");
        AuditLog log = captured();
        assertNull(log.getActorUserId());
        assertEquals(AuditOutcome.FAILURE, log.getOutcome());
        assertEquals("INVALID_CREDENTIALS", log.getReasonCode());
    }
    @Test void recordsCommittedFailure() {
        service.recordCommittedFailure(1L, "CUSTOMER", AuditAction.TOKEN_REUSE_DETECTED, "USER", 1L, "TOKEN_REUSE");
        assertEquals(AuditOutcome.FAILURE, captured().getOutcome());
    }
    @Test void rejectsInvalidActor() {
        assertThrows(IllegalArgumentException.class, () -> service.recordSuccess(0L, "CUSTOMER", AuditAction.LOGIN_SUCCESS, null, null, null));
        verifyNoInteractions(repo);
    }
    @Test void rejectsFreeTextReason() {
        assertThrows(IllegalArgumentException.class, () -> service.recordFailure(null, null, AuditAction.LOGIN_FAILED, null, null, "raw password"));
        verifyNoInteractions(repo);
    }
    @Test void rejectsTargetWithoutType() {
        assertThrows(IllegalArgumentException.class, () -> service.recordSuccess(1L, "CUSTOMER", AuditAction.LOGIN_SUCCESS, null, 1L, null));
        verifyNoInteractions(repo);
    }
    private AuditLog captured() {
        var captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(repo).save(captor.capture());
        return captor.getValue();
    }
}
