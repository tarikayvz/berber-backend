package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;
import java.util.concurrent.*;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import com.berberapp.config.RateLimitProperties;
import com.berberapp.config.RateLimitProperties.Limit;

class RateLimitServiceTest {
    private final Limit limit = new Limit(5, Duration.ofMinutes(1));
    private RateLimitService service(boolean enabled, int max) {
        return new RateLimitService(new RateLimitProperties(enabled, max,
            limit, limit, limit, limit, limit, limit, limit));
    }
    @Test void rejectsAfterCapacity() {
        var s = service(true, 100);
        for (int i=0;i<5;i++) assertTrue(s.consume("ip:a", "login", limit).allowed());
        var d = s.consume("ip:a", "login", limit);
        assertFalse(d.allowed());
        assertTrue(d.retryAfterSeconds() >= 1 && d.retryAfterSeconds() <= 60);
    }
    @Test void isolatesIdentitiesAndRules() {
        var s = service(true, 100);
        for (int i=0;i<5;i++) s.consume("ip:a", "login", limit);
        assertFalse(s.consume("ip:a", "login", limit).allowed());
        assertTrue(s.consume("ip:b", "login", limit).allowed());
        assertTrue(s.consume("ip:a", "general", limit).allowed());
        assertTrue(s.consume("user:a", "login", limit).allowed());
    }
    @Test void disabledAllowsAll() {
        var s = service(false, 1);
        for (int i=0;i<100;i++) assertTrue(s.consume("ip:"+i, "login", limit).allowed());
    }
    @Test void fullStoreDoesNotEvictLiveBuckets() {
        var s = service(true, 1);
        for (int i=0;i<5;i++) assertTrue(s.consume("ip:a", "login", limit).allowed());
        assertFalse(s.consume("ip:b", "login", limit).allowed());
        assertFalse(s.consume("ip:a", "login", limit).allowed());
    }
    @Test void concurrentRequestsRespectCapacity() throws Exception {
        var s = service(true, 100);
        try (var pool = Executors.newFixedThreadPool(8)) {
            var start = new CountDownLatch(1);
            var futures = IntStream.range(0, 40).mapToObj(i -> pool.submit(() -> {
                start.await(); return s.consume("ip:a", "login", limit).allowed();
            })).toList();
            start.countDown();
            int allowed = 0;
            for (var f : futures) if (f.get(10, TimeUnit.SECONDS)) allowed++;
            assertEquals(5, allowed);
        }
    }
}
