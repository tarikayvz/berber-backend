package com.berberapp.integration;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;
import com.berberapp.entity.User;
import com.berberapp.entity.RefreshToken;
import com.berberapp.repository.UserRepository;
import com.berberapp.repository.RefreshTokenRepository;
import com.berberapp.service.RefreshTokenCleanupTransactionService;
import static org.junit.jupiter.api.Assertions.*;

class RefreshTokenCleanupIntegrationTest extends BaseIntegrationTest {
    private static final Instant CUTOFF = Instant.parse("2026-01-01T00:00:00Z");
    @Autowired private UserRepository users;
    @Autowired private RefreshTokenRepository tokens;
    @Autowired private TransactionTemplate tx;
    @Autowired private RefreshTokenCleanupTransactionService worker;

    @Test void deletesCompleteExpiredChain() {
        UUID family = chain(CUTOFF);
        assertEquals(2, worker.deleteFamily(family, CUTOFF));
        assertTrue(tokens.findAllByFamilyIdOrderByIdAsc(family).isEmpty());
        assertEquals(0, worker.deleteFamily(family, CUTOFF));
    }
    @Test void preservesFamilyWithinRetention() {
        UUID family = chain(CUTOFF.plusSeconds(1));
        assertEquals(0, worker.deleteFamily(family, CUTOFF));
        assertEquals(2, tokens.findAllByFamilyIdOrderByIdAsc(family).size());
    }
    @Test void preservesOtherFamily() {
        UUID expired = chain(CUTOFF);
        UUID other = chain(CUTOFF);
        assertEquals(2, worker.deleteFamily(expired, CUTOFF));
        assertEquals(2, tokens.findAllByFamilyIdOrderByIdAsc(other).size());
    }
    @Test void missingFamilyIsNoOp() {
        assertEquals(0, worker.deleteFamily(UUID.randomUUID(), CUTOFF));
    }
    @Test
    @org.junit.jupiter.api.Timeout(45)
    void concurrentCleanupDeletesFamilyOnlyOnce() throws Exception {
        UUID family = chain(CUTOFF);
        var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        var ready = new java.util.concurrent.CountDownLatch(2);
        var start = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.Callable<Integer> task = () -> {
            ready.countDown();
            if (!start.await(10, java.util.concurrent.TimeUnit.SECONDS)) {
                throw new IllegalStateException("Start timeout");
            }
            return worker.deleteFamily(family, CUTOFF);
        };
        try {
            var first = pool.submit(task);
            var second = pool.submit(task);
            assertTrue(ready.await(10, java.util.concurrent.TimeUnit.SECONDS));
            start.countDown();
            int a = first.get(15, java.util.concurrent.TimeUnit.SECONDS);
            int b = second.get(15, java.util.concurrent.TimeUnit.SECONDS);
            assertTrue((a == 2 && b == 0) || (a == 0 && b == 2));
            assertTrue(tokens.findAllByFamilyIdOrderByIdAsc(family).isEmpty());
        } finally {
            start.countDown();
            pool.shutdownNow();
        }
    }

    private UUID chain(Instant expiry) {
        return tx.execute(status -> {
            User u = new User();
            u.setName("Cleanup Test"); u.setEmail(UUID.randomUUID()+"@test.com");
            u.setPassword("unused-test-password"); u.setPhone("05551234567");
            u.setRole("CUSTOMER"); u.setActive(true); u.setPasswordChangeRequired(false);
            u = users.saveAndFlush(u);
            UUID family = UUID.randomUUID();
            Instant created = CUTOFF.minus(30, ChronoUnit.DAYS);
            RefreshToken first = tokens.saveAndFlush(new RefreshToken(u, hash(), family, u.getTokenVersion(), created, expiry));
            first.markAsUsed(created.plusSeconds(1)); tokens.saveAndFlush(first);
            RefreshToken second = tokens.saveAndFlush(new RefreshToken(u, hash(), family, u.getTokenVersion(), created.plusSeconds(1), expiry));
            first.assignReplacement(second); tokens.saveAndFlush(first);
            return family;
        });
    }
    private String hash() { return (UUID.randomUUID().toString()+UUID.randomUUID()).replace("-", ""); }
}
