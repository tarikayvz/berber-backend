package com.berberapp.integration;

import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import com.berberapp.enums.AuditAction;
import com.berberapp.service.AuditLogService;
import static org.junit.jupiter.api.Assertions.*;

class AuditLogConcurrencyIntegrationTest extends BaseIntegrationTest {
    @Autowired private AuditLogService service;
    @Autowired private TransactionTemplate tx;
    @Autowired private JdbcTemplate jdbc;

    @Test @Timeout(90)
    void concurrentCommitsPreserveBothRecords() throws Exception {
        race(false);
    }

    @Test @Timeout(90)
    void concurrentRollbackDoesNotRemoveCommittedRecord() throws Exception {
        race(true);
    }

    private void race(boolean rollbackSecond) throws Exception {
        String first = UUID.randomUUID().toString();
        String second = UUID.randomUUID().toString();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> a = pool.submit(() -> write(first, false, ready, start));
            Future<?> b = pool.submit(() -> write(second, rollbackSecond, ready, start));
            assertTrue(ready.await(10, TimeUnit.SECONDS));
            start.countDown();
            a.get(30, TimeUnit.SECONDS);
            b.get(30, TimeUnit.SECONDS);
            assertEquals(1L, count(first));
            assertEquals(rollbackSecond ? 0L : 1L, count(second));
        } finally {
            start.countDown();
            pool.shutdownNow();
            if (pool.awaitTermination(15, TimeUnit.SECONDS)) {
                jdbc.update("DELETE FROM audit_logs WHERE request_id IN (?, ?)", first, second);
            }
        }
    }

    private void write(String id, boolean rollback, CountDownLatch ready, CountDownLatch start) {
        MDC.put("requestId", id);
        try {
            tx.executeWithoutResult(status -> {
                ready.countDown();
                try {
                    if (!start.await(15, TimeUnit.SECONDS)) throw new IllegalStateException("Start timeout");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(e);
                }
                service.recordSuccess(1L, "CUSTOMER", AuditAction.LOGIN_SUCCESS, "USER", 1L, null);
                if (rollback) status.setRollbackOnly();
            });
        } finally {
            MDC.remove("requestId");
        }
    }

    private long count(String id) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM audit_logs WHERE request_id=? AND outcome='SUCCESS'", Long.class, id);
    }
}
