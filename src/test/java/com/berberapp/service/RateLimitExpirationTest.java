package com.berberapp.service;

import static org.junit.jupiter.api.Assertions.*;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import com.berberapp.config.RateLimitProperties;
import com.berberapp.config.RateLimitProperties.Limit;

class RateLimitExpirationTest {
    private final Limit limit = new Limit(1, Duration.ofSeconds(1));
    private RateLimitService service() {
        return new RateLimitService(new RateLimitProperties(true,1,limit,limit,limit,limit,limit,limit,limit));
    }
    @Test @Timeout(10) void refillsAfterWindow() throws Exception {
        var s=service();
        assertTrue(s.consume("ip:a","login",limit).allowed());
        assertFalse(s.consume("ip:a","login",limit).allowed());
        Thread.sleep(1200);
        assertTrue(s.consume("ip:a","login",limit).allowed());
    }
    @Test @Timeout(10) void idleBucketReleasesCapacity() throws Exception {
        var s=service();
        assertTrue(s.consume("ip:a","login",limit).allowed());
        assertFalse(s.consume("ip:b","login",limit).allowed());
        Thread.sleep(1200);
        assertTrue(s.consume("ip:b","login",limit).allowed());
    }
}
