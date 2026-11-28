package com.eventsphere.security;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class RedisRateLimitServiceTest {

    private static final RateLimitPolicy POLICY = new RateLimitPolicy("login-ip", 3, 60);

    @Test
    void atomicScriptEnforcesThresholdAndReturnsRetryAfter() {
        FakeRedis redis = new FakeRedis();
        RedisRateLimitService service = new RedisRateLimitService(() -> redis, "eventsphere:auth");

        assertTrue(service.check("ip", "/login", "hash-a", POLICY).allowed());
        assertTrue(service.check("ip", "/login", "hash-a", POLICY).allowed());
        assertTrue(service.check("ip", "/login", "hash-a", POLICY).allowed());
        RateLimitResult denied = service.check("ip", "/login", "hash-a", POLICY);
        assertFalse(denied.allowed());
        assertEquals(4, denied.count());
        assertTrue(denied.retryAfterSeconds() > 0 && denied.retryAfterSeconds() <= 60);
    }

    @Test
    void counterKeyIsNamespacedAndNeverContainsRawIdentifier() {
        FakeRedis redis = new FakeRedis();
        RedisRateLimitService service = new RedisRateLimitService(() -> redis, "eventsphere:auth");
        service.check("ip", "/login", "deadbeef", POLICY);

        String key = redis.counters.keySet().iterator().next();
        assertTrue(key.startsWith("eventsphere:auth:ip:/login:"));
        assertTrue(key.endsWith("deadbeef"));
        assertFalse(key.contains("user@example.com"));
    }

    @Test
    void ttlExpiresAndRestartsTheWindow() {
        FakeRedis redis = new FakeRedis();
        RedisRateLimitService service = new RedisRateLimitService(() -> redis, "eventsphere:auth");
        String key = "eventsphere:auth:ip:/login:hash-a";

        for (int i = 0; i < 3; i++) {
            service.check("ip", "/login", "hash-a", POLICY);
        }
        assertFalse(service.check("ip", "/login", "hash-a", POLICY).allowed());
        long firstExpiry = redis.counters.get(key).expiresAt;

        redis.now.addAndGet(61_000L);
        assertTrue(service.check("ip", "/login", "hash-a", POLICY).allowed());
        assertEquals(1, redis.counters.get(key).count);
        assertTrue(redis.counters.get(key).expiresAt > firstExpiry);
    }

    @Test
    void failureCountersUseTheirOwnNamespaceAndResetDeletesKeys() {
        FakeRedis redis = new FakeRedis();
        RedisRateLimitService service = new RedisRateLimitService(() -> redis, "eventsphere:auth");

        for (int i = 0; i < 3; i++) {
            service.check("ip", "/login", "hash-a", POLICY);
            service.recordFailure("account", "/login", "hash-a", POLICY);
        }
        assertEquals(2, redis.counters.size());
        assertTrue(redis.counters.keySet().stream().anyMatch(k -> k.contains("account:failure")));

        service.reset("account:failure", "/login", "hash-a");
        assertFalse(redis.counters.keySet().stream().anyMatch(k -> k.contains("account:failure")));
    }

    @Test
    void borrowedConnectionIsAlwaysClosed() {
        FakeRedis redis = new FakeRedis();
        RedisRateLimitService service = new RedisRateLimitService(() -> redis, "eventsphere:auth");
        service.check("ip", "/login", "hash-a", POLICY);
        service.reset("ip", "/login", "hash-a");
        assertTrue(redis.closeCount >= 2);
    }

    private static final class FakeRedis implements RedisCommands {
        private final Map<String, Counter> counters = new HashMap<>();
        private final AtomicLong now = new AtomicLong(1_000L);
        private int closeCount;

        @Override
        public Object eval(String script, List<String> keys, List<String> args) {
            assertTrue(script.contains("INCR") && script.contains("PEXPIRE"));
            String key = keys.get(0);
            long ttlMillis = Long.parseLong(args.get(0));
            Counter counter = counters.computeIfAbsent(key, ignored -> new Counter());
            if (counter.expiresAt > 0 && now.get() >= counter.expiresAt) {
                counter.count = 0;
                counter.expiresAt = -1;
            }
            counter.count++;
            if (counter.count == 1) {
                counter.expiresAt = now.get() + ttlMillis;
            }
            long remaining = counter.expiresAt > 0 ? counter.expiresAt - now.get() : -2;
            return List.of(counter.count, remaining);
        }

        @Override
        public String get(String key) {
            Counter counter = counters.get(key);
            if (counter == null || (counter.expiresAt > 0 && now.get() >= counter.expiresAt)) {
                return null;
            }
            return String.valueOf(counter.count);
        }

        @Override
        public long del(String key) {
            return counters.remove(key) == null ? 0 : 1;
        }

        @Override
        public String ping() {
            return "PONG";
        }

        @Override
        public void close() {
            closeCount++;
        }
    }

    private static final class Counter {
        private long count;
        private long expiresAt = -1;
    }
}
