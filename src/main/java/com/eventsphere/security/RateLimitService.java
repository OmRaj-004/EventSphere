package com.eventsphere.security;

/**
 * Counter storage abstraction. Implementations must be thread-safe, apply a TTL
 * to every temporary key, and update counters atomically.
 *
 * Dimensions are independent: request counts are incremented before password
 * verification, failure counts only after a failed verification. Pass the base
 * dimension name (for example "account") to recordFailure; implementations add
 * the ":failure" suffix. Pass the suffixed name ("account:failure") to reset().
 */
public interface RateLimitService {

    RateLimitResult check(String dimension, String endpoint, String keyHash, RateLimitPolicy policy);

    /** Reads a counter without incrementing it; returns 0 for missing/expired keys. */
    long count(String dimension, String endpoint, String keyHash);

    void recordFailure(String dimension, String endpoint, String keyHash, RateLimitPolicy policy);

    void reset(String dimension, String endpoint, String keyHash);
}
