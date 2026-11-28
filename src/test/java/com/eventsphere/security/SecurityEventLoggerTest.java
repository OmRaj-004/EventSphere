package com.eventsphere.security;

import com.eventsphere.dao.AuthSecurityEventDAO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SecurityEventLoggerTest {

    private static SecurityEvent event(String type) {
        return new SecurityEvent(type, "a".repeat(64), "b".repeat(64), 50, "HIGH", "CHALLENGE");
    }

    @Test
    void eventsAreWrittenAsynchronouslyWithoutBlockingTheCaller() {
        CountingDao dao = new CountingDao(false, 0);
        SecurityEventLogger logger = new SecurityEventLogger(dao, 10);
        try {
            long before = System.nanoTime();
            for (int i = 0; i < 5; i++) {
                logger.log(event("LOGIN_FAILURE"));
            }
            assertTrue(System.nanoTime() - before < 500_000_000L, "log() must not block");
            waitFor(() -> dao.count >= 5);
            assertEquals(5, dao.count);
            assertEquals(0, logger.droppedCount());
        } finally {
            logger.shutdown();
        }
    }

    @Test
    void boundedQueueCountsDroppedEvents() {
        CountingDao dao = new CountingDao(false, 80);
        SecurityEventLogger logger = new SecurityEventLogger(dao, 1);
        try {
            for (int i = 0; i < 10; i++) {
                logger.log(event("LOGIN_RATE_LIMITED"));
            }
            waitFor(() -> logger.droppedCount() > 0);
            assertTrue(logger.droppedCount() > 0);
        } finally {
            logger.shutdown();
        }
    }

    @Test
    void failedWritesAreCountedNotSilentlyIgnored() {
        CountingDao dao = new CountingDao(true, 0);
        SecurityEventLogger logger = new SecurityEventLogger(dao, 5);
        try {
            logger.log(event("SUSPICIOUS_CLIENT"));
            waitFor(() -> logger.failedWriteCount() >= 1);
            assertEquals(1, logger.failedWriteCount());
        } finally {
            logger.shutdown();
        }
    }

    @Test
    void eventFieldsAreLengthBounded() {
        SecurityEvent event = new SecurityEvent("X".repeat(200), "i".repeat(200), "p".repeat(200),
                500, "L".repeat(50), "A".repeat(100));
        assertEquals(50, event.eventType().length());
        assertEquals(64, event.identifierHash().length());
        assertEquals(64, event.ipHash().length());
        assertEquals(16, event.riskLevel().length());
        assertEquals(32, event.actionTaken().length());
        assertEquals(100, event.riskScore());
    }

    private static void waitFor(java.util.function.BooleanSupplier condition) {
        long deadline = System.nanoTime() + 5_000_000_000L;
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            Thread.onSpinWait();
        }
    }

    private static final class CountingDao extends AuthSecurityEventDAO {
        private final boolean fail;
        private final long delayMillis;
        private volatile int count;

        private CountingDao(boolean fail, long delayMillis) {
            this.fail = fail;
            this.delayMillis = delayMillis;
        }

        @Override
        public boolean insert(SecurityEvent event) {
            if (delayMillis > 0) {
                try {
                    Thread.sleep(delayMillis);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
            count++;
            return !fail;
        }
    }
}
