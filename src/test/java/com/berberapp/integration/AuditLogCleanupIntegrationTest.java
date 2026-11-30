package com.berberapp.integration;

import java.time.*;
import java.util.UUID;
import java.util.concurrent.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.IllegalTransactionStateException;
import com.berberapp.service.AuditLogCleanupService;
import com.berberapp.service.AuditLogCleanupTransactionService;
import static org.junit.jupiter.api.Assertions.*;

class AuditLogCleanupIntegrationTest extends BaseIntegrationTest {
    @Autowired private JdbcTemplate jdbc;
    @Autowired private TransactionTemplate tx;
    @Autowired private AuditLogCleanupTransactionService worker;
    @Autowired private AuditLogCleanupService cleanup;
    private static final Instant CUTOFF = Instant.parse("2000-01-01T00:00:00Z");
    private final String requestId = UUID.randomUUID().toString();
    private long insert(Instant time) {
        return jdbc.queryForObject("INSERT INTO public.audit_logs(action,outcome,request_id,created_at) VALUES ('LOGIN_SUCCESS','SUCCESS',?,?) RETURNING id", Long.class, requestId, time.atOffset(ZoneOffset.UTC));
    }
    private boolean exists(long id) {
        return jdbc.queryForObject("SELECT count(*) FROM public.audit_logs WHERE id=?", Long.class, id) == 1L;
    }
    @AfterEach void removeFixtures() {
        jdbc.update("DELETE FROM public.audit_logs WHERE request_id=?", requestId);
    }
    @Test void deletesOldRowsButPreservesBoundaryAndNewerRows() {
        long old = insert(CUTOFF.minusSeconds(1));
        long boundary = insert(CUTOFF);
        long newer = insert(CUTOFF.plusSeconds(1));
        worker.deleteBatch(CUTOFF, 1000);
        assertFalse(exists(old));
        assertTrue(exists(boundary));
        assertTrue(exists(newer));
    }
    @Test void deletesOldestFirstWithinBatchLimit() {
        long first = insert(CUTOFF.minusSeconds(20));
        long second = insert(CUTOFF.minusSeconds(10));
        assertEquals(1, worker.deleteBatch(CUTOFF, 1));
        assertFalse(exists(first));
        assertTrue(exists(second));
        assertEquals(1, worker.deleteBatch(CUTOFF, 1));
        assertFalse(exists(second));
    }
    @Test void rejectsInvalidBatchParameters() {
        assertThrows(IllegalArgumentException.class, () -> worker.deleteBatch(null, 1));
        assertThrows(IllegalArgumentException.class, () -> worker.deleteBatch(CUTOFF, 0));
        assertThrows(IllegalArgumentException.class, () -> worker.deleteBatch(CUTOFF, 1001));
    }
    @Test void committedBatchSurvivesOuterRollback() {
        long id = insert(CUTOFF.minusSeconds(1));
        tx.executeWithoutResult(s -> {
            assertEquals(1, worker.deleteBatch(CUTOFF, 1));
            s.setRollbackOnly();
        });
        assertFalse(exists(id));
    }
    @Test void cleanupRejectsExistingTransaction() {
        tx.executeWithoutResult(s -> assertThrows(IllegalTransactionStateException.class, cleanup::cleanupExpiredLogs));
    }
    @Test @Timeout(60) void concurrentWorkersDeleteEachRowOnce() throws Exception {
        long first = insert(CUTOFF.minusSeconds(20));
        long second = insert(CUTOFF.minusSeconds(10));
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<Integer> task = () -> { start.await(); return worker.deleteBatch(CUTOFF, 1); };
            Future<Integer> a = pool.submit(task);
            Future<Integer> b = pool.submit(task);
            start.countDown();
            assertEquals(2, a.get(20, TimeUnit.SECONDS) + b.get(20, TimeUnit.SECONDS));
            assertFalse(exists(first));
            assertFalse(exists(second));
        } finally { pool.shutdownNow(); }
    }
}
