package com.eventsphere.security;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks a per-account credential version so sessions created before a
 * password reset stop being accepted. This deployment is local/single-node;
 * for multi-node deployments the versions would need to live in Redis.
 */
public final class CredentialVersionService {

    public static final String SESSION_ATTRIBUTE = "eventsphere.credentialVersion";

    private static final CredentialVersionService INSTANCE = new CredentialVersionService();
    private final ConcurrentHashMap<String, Long> versions = new ConcurrentHashMap<>();

    private CredentialVersionService() {
    }

    public static CredentialVersionService instance() {
        return INSTANCE;
    }

    public long current(String accountKey) {
        return versions.getOrDefault(accountKey, 0L);
    }

    public long bump(String accountKey) {
        return versions.compute(accountKey, (key, previous) -> (previous == null ? 0L : previous) + 1L);
    }
}
