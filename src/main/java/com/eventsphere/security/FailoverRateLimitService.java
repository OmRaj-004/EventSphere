package com.eventsphere.security;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Delegates to Redis while healthy and switches permanently to conservative
 * in-process limits when Redis fails. The switch is logged exactly once, so an
 * outage produces an operational alert instead of silently disabling
 * protection. The local fallback remains fail-closed if it saturates.
 */
public final class FailoverRateLimitService implements RateLimitService {

    private final RateLimitService primary;
    private final RateLimitService fallback;
    private final Consumer<String> alert;
    private final AtomicBoolean usingFallback = new AtomicBoolean(false);

    public FailoverRateLimitService(RateLimitService primary, RateLimitService fallback, Consumer<String> alert) {
        this.primary = primary;
        this.fallback = fallback;
        this.alert = alert;
    }

    public boolean isUsingFallback() {
        return usingFallback.get();
    }

    @Override
    public RateLimitResult check(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
        return execute(service -> service.check(dimension, endpoint, keyHash, policy));
    }

    @Override
    public long count(String dimension, String endpoint, String keyHash) {
        return execute(service -> service.count(dimension, endpoint, keyHash));
    }

    @Override
    public void recordFailure(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
        execute(service -> {
            service.recordFailure(dimension, endpoint, keyHash, policy);
            return null;
        });
    }

    @Override
    public void reset(String dimension, String endpoint, String keyHash) {
        execute(service -> {
            service.reset(dimension, endpoint, keyHash);
            return null;
        });
    }

    private <T> T execute(Function<RateLimitService, T> operation) {
        if (usingFallback.get()) {
            return operation.apply(fallback);
        }
        try {
            return operation.apply(primary);
        } catch (RuntimeException failure) {
            if (usingFallback.compareAndSet(false, true)) {
                alert.accept("REDIS_FALLBACK_ENTERED reason=" + failure.getClass().getSimpleName());
            }
            return operation.apply(fallback);
        }
    }
}
