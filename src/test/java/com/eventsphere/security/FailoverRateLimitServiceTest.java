package com.eventsphere.security;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FailoverRateLimitServiceTest {

    private static final RateLimitPolicy POLICY = new RateLimitPolicy("login-ip", 5, 300);

    @Test
    void healthyRedisIsUsedWithoutTouchingFallback() {
        CountingService primary = new CountingService(RateLimitResult.allow(1));
        CountingService fallback = new CountingService(RateLimitResult.allow(1));
        List<String> alerts = new ArrayList<>();
        FailoverRateLimitService service = new FailoverRateLimitService(primary, fallback, alerts::add);

        assertTrue(service.check("ip", "/login", "hash-a", POLICY).allowed());
        assertEquals(1, primary.checks);
        assertEquals(0, fallback.checks);
        assertTrue(alerts.isEmpty());
        assertFalse(service.isUsingFallback());
    }

    @Test
    void redisFailureSwitchesToConservativeFallbackAndAlertsOnce() {
        CountingService primary = new CountingService(RateLimitResult.allow(1));
        primary.fail = true;
        CountingService fallback = new CountingService(RateLimitResult.deny(1, 30));
        List<String> alerts = new ArrayList<>();
        FailoverRateLimitService service = new FailoverRateLimitService(primary, fallback, alerts::add);

        assertFalse(service.check("ip", "/login", "hash-a", POLICY).allowed());
        assertTrue(service.isUsingFallback());
        assertEquals(1, fallback.checks);
        assertEquals(1, alerts.size());
        assertTrue(alerts.get(0).contains("REDIS_FALLBACK_ENTERED"));

        service.check("ip", "/login", "hash-a", POLICY);
        assertEquals(1, primary.checks, "primary must not be retried after failover");
        assertEquals(2, fallback.checks);
        assertEquals(1, alerts.size(), "alert must be emitted only once");
    }

    @Test
    void failureRecordingAndResetAlsoFailOver() {
        CountingService primary = new CountingService(RateLimitResult.allow(1));
        primary.fail = true;
        CountingService fallback = new CountingService(RateLimitResult.allow(1));
        FailoverRateLimitService service = new FailoverRateLimitService(primary, fallback, message -> { });

        service.recordFailure("account", "/login", "hash-a", POLICY);
        service.reset("ip", "/login", "hash-a");
        assertEquals(1, fallback.failures);
        assertEquals(1, fallback.resets);
        assertTrue(service.isUsingFallback());
    }

    private static final class CountingService implements RateLimitService {
        private final RateLimitResult result;
        private boolean fail;
        private int checks;
        private int failures;
        private int resets;

        private CountingService(RateLimitResult result) {
            this.result = result;
        }

        @Override
        public RateLimitResult check(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
            checks++;
            if (fail) {
                throw new IllegalStateException("simulated Redis outage");
            }
            return result;
        }

        @Override
        public long count(String dimension, String endpoint, String keyHash) {
            return 0;
        }

        @Override
        public void recordFailure(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
            failures++;
            if (fail) {
                throw new IllegalStateException("simulated Redis outage");
            }
        }

        @Override
        public void reset(String dimension, String endpoint, String keyHash) {
            resets++;
            if (fail) {
                throw new IllegalStateException("simulated Redis outage");
            }
        }
    }
}
