package com.eventsphere.security;

import at.favre.lib.crypto.bcrypt.BCrypt;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Bounded BCrypt execution. Verification and hashing never run on unlimited
 * Tomcat threads: a fixed pool with a bounded queue rejects excess work, and
 * each task has a timeout. A precomputed dummy hash is used for unknown users
 * to reduce timing-based account enumeration.
 */
public final class PasswordVerifier implements AutoCloseable {

    public static final int MAX_PASSWORD_LENGTH = 128;
    private static final int BCRYPT_COST = 12;
    private static final long VERIFY_TIMEOUT_SECONDS = 3;
    private static final long HASH_TIMEOUT_SECONDS = 5;

    private static final PasswordVerifier SHARED = new PasswordVerifier(
            intSetting("EVENTSPHERE_AUTH_BCRYPT_THREADS", 4, 1, 32),
            intSetting("EVENTSPHERE_AUTH_BCRYPT_QUEUE", 100, 0, 1000));

    private final ExecutorService executor;
    private final String dummyHash;

    public PasswordVerifier(int threads, int queueCapacity) {
        AtomicInteger sequence = new AtomicInteger();
        ThreadFactory factory = runnable -> {
            Thread thread = new Thread(runnable, "eventsphere-bcrypt-" + sequence.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        };
        this.executor = new ThreadPoolExecutor(threads, threads, 60L, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(Math.max(0, queueCapacity)), factory,
                new ThreadPoolExecutor.AbortPolicy());
        this.dummyHash = BCrypt.withDefaults().hashToString(BCRYPT_COST,
                "eventsphere-dummy-password-not-used-for-login".toCharArray());
    }

    public static PasswordVerifier shared() {
        return SHARED;
    }

    /** Verifies a password against a stored hash; invalid input and overload fail closed. */
    public boolean verify(String password, String hash) {
        if (password == null || password.length() > MAX_PASSWORD_LENGTH || hash == null || hash.isBlank()) {
            return false;
        }
        try {
            return executor.submit(() -> BCrypt.verifyer()
                    .verify(password.toCharArray(), hash).verified)
                    .get(VERIFY_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (ExecutionException | TimeoutException | RejectedExecutionException e) {
            return false;
        }
    }

    /** Equal-cost verification for accounts that do not exist. */
    public boolean verifyAgainstDummy(String password) {
        return verify(password, dummyHash);
    }

    /** Hashes a registration or reset password with the existing cost-12 BCrypt library. */
    public String hash(String password) {
        if (password == null || password.isBlank() || password.length() > MAX_PASSWORD_LENGTH) {
            return null;
        }
        try {
            return executor.submit(() -> BCrypt.withDefaults()
                    .hashToString(BCRYPT_COST, password.toCharArray()))
                    .get(HASH_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (ExecutionException | TimeoutException | RejectedExecutionException e) {
            return null;
        }
    }

    @Override
    public void close() {
        executor.shutdown();
    }

    private static int intSetting(String name, int fallback, int minimum, int maximum) {
        try {
            String raw = System.getenv(name);
            int parsed = raw == null || raw.isBlank() ? fallback : Integer.parseInt(raw);
            return Math.max(minimum, Math.min(maximum, parsed));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
