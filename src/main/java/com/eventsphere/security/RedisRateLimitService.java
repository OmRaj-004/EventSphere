package com.eventsphere.security;

import java.util.List;
import java.util.function.Supplier;

/**
 * Distributed, atomic counters backed by Redis.
 *
 * A single Lua script increments the counter, sets its TTL on first use and
 * returns the remaining TTL. INCR + PEXPIRE therefore happen atomically, and
 * every counter key expires even if traffic stops. Connections are borrowed
 * from a shared pool and always returned via try-with-resources.
 */
public final class RedisRateLimitService implements RateLimitService {

    static final String INCREMENT_SCRIPT =
            "local current = redis.call('INCR', KEYS[1]) "
            + "if current == 1 then redis.call('PEXPIRE', KEYS[1], ARGV[1]) end "
            + "local ttl = redis.call('PTTL', KEYS[1]) "
            + "return {current, ttl}";

    private final Supplier<RedisCommands> connections;
    private final String keyPrefix;

    public RedisRateLimitService(Supplier<RedisCommands> connections, String keyPrefix) {
        this.connections = connections;
        this.keyPrefix = keyPrefix == null || keyPrefix.isBlank() ? "eventsphere:auth" : keyPrefix;
    }

    @Override
    public RateLimitResult check(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
        String key = counterKey(dimension, endpoint, keyHash);
        try (RedisCommands redis = connections.get()) {
            Object raw = redis.eval(INCREMENT_SCRIPT, List.of(key), List.of(String.valueOf(policy.windowMillis())));
            long count = numberAt(raw, 0);
            long ttlMillis = numberAt(raw, 1);
            boolean allowed = count <= policy.maxRequests();
            int retry = allowed ? 0 : retrySeconds(ttlMillis, policy.windowSeconds());
            return allowed ? RateLimitResult.allow(count) : RateLimitResult.deny(count, retry);
        }
    }

    @Override
    public long count(String dimension, String endpoint, String keyHash) {
        try (RedisCommands redis = connections.get()) {
            String value = redis.get(counterKey(dimension, endpoint, keyHash));
            if (value == null || value.isBlank()) {
                return 0;
            }
            try {
                return Long.parseLong(value);
            } catch (NumberFormatException e) {
                return 0;
            }
        }
    }

    @Override
    public void recordFailure(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
        check(dimension + ":failure", endpoint, keyHash, policy);
    }

    @Override
    public void reset(String dimension, String endpoint, String keyHash) {
        try (RedisCommands redis = connections.get()) {
            redis.del(counterKey(dimension, endpoint, keyHash));
        }
    }

    private String counterKey(String dimension, String endpoint, String keyHash) {
        return keyPrefix + ":" + dimension + ":" + endpoint + ":" + keyHash;
    }

    private static long numberAt(Object raw, int index) {
        if (raw instanceof List<?> values && values.size() > index && values.get(index) instanceof Number number) {
            return number.longValue();
        }
        throw new IllegalStateException("Unexpected Redis counter response");
    }

    private static int retrySeconds(long ttlMillis, int fallbackSeconds) {
        long millis = ttlMillis > 0 ? ttlMillis : fallbackSeconds * 1000L;
        return (int) Math.max(1, Math.ceil(millis / 1000.0));
    }
}
