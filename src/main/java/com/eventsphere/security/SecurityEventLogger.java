package com.eventsphere.security;

import com.eventsphere.dao.AuthSecurityEventDAO;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bounded asynchronous security event writer.
 *
 * Authentication requests never block on the database: events are offered to
 * a bounded queue and drained by one daemon worker. Overflow and write
 * failures are counted for operational monitoring instead of being silently
 * discarded or allowed to exhaust the request threads.
 */
public final class SecurityEventLogger {

    private static final SecurityEventLogger INSTANCE = new SecurityEventLogger();

    private final AtomicLong dropped = new AtomicLong();
    private final AtomicLong failedWrites = new AtomicLong();
    private volatile BlockingQueue<SecurityEvent> queue = new ArrayBlockingQueue<>(100);
    private volatile AuthSecurityEventDAO dao;
    private volatile boolean running;
    private Thread worker;

    public static SecurityEventLogger instance() {
        return INSTANCE;
    }

    SecurityEventLogger() {
    }

    SecurityEventLogger(AuthSecurityEventDAO dao, int capacity) {
        configure(dao, capacity);
    }

    public synchronized void configure(AuthSecurityEventDAO dao, int capacity) {
        if (running) {
            return;
        }
        this.dao = dao;
        this.queue = new ArrayBlockingQueue<>(Math.max(1, capacity));
        this.running = true;
        this.worker = new Thread(this::drain, "eventsphere-security-events");
        this.worker.setDaemon(true);
        this.worker.start();
    }

    public void log(SecurityEvent event) {
        if (event == null) {
            return;
        }
        if (!running || dao == null || !queue.offer(event)) {
            dropped.incrementAndGet();
        }
    }

    public long droppedCount() {
        return dropped.get();
    }

    public long failedWriteCount() {
        return failedWrites.get();
    }

    public synchronized void shutdown() {
        if (!running) {
            return;
        }
        running = false;
        if (worker != null) {
            try {
                worker.join(2000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void drain() {
        while (running || !queue.isEmpty()) {
            try {
                SecurityEvent event = queue.poll(200, TimeUnit.MILLISECONDS);
                if (event != null && !dao.insert(event)) {
                    failedWrites.incrementAndGet();
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (RuntimeException e) {
                failedWrites.incrementAndGet();
            }
        }
    }
}
