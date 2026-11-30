package com.berberapp.service;

import java.util.HashMap;
import java.util.Map;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.stereotype.Service;
import com.berberapp.config.RateLimitProperties;
import com.berberapp.config.RateLimitProperties.Limit;

@Service
public class RateLimitService {
    private final RateLimitProperties properties;
    private final Map<Key, Entry> buckets = new HashMap<>();
    private long lastSweep = System.nanoTime();
    private record Key(String identity, String rule) {}
    private record Entry(Bucket bucket, long lastAccess, long ttl) {}
    public record Decision(boolean allowed, long retryAfterSeconds) {}

    public RateLimitService(RateLimitProperties properties) {
        this.properties = properties;
    }

    // One lock protects creation, expiration and consumption from eviction races.
    public synchronized Decision consume(String identity, String rule, Limit limit) {
        if (!properties.enabled()) return new Decision(true, 0);
        long now = System.nanoTime();
        if (now - lastSweep >= 1_000_000_000L) {
            buckets.values().removeIf(e -> now - e.lastAccess() >= e.ttl());
            lastSweep = now;
        }
        Key key = new Key(identity, rule);
        Entry entry = buckets.get(key);
        if (entry == null) {
            // Never evict a live bucket to admit an attacker-controlled key.
            if (buckets.size() >= properties.maxBuckets()) return new Decision(false, 1);
            Bucket bucket = Bucket.builder().addLimit(b -> b.capacity(limit.capacity())
                .refillIntervally(limit.capacity(), limit.window())).build();
            entry = new Entry(bucket, now, limit.window().toNanos());
        }
        ConsumptionProbe probe = entry.bucket().tryConsumeAndReturnRemaining(1);
        buckets.put(key, new Entry(entry.bucket(), now, entry.ttl()));
        if (probe.isConsumed()) return new Decision(true, 0);
        long nanos = probe.getNanosToWaitForRefill();
        return new Decision(false, Math.max(1, nanos / 1_000_000_000L
            + (nanos % 1_000_000_000L == 0 ? 0 : 1)));
    }
}
