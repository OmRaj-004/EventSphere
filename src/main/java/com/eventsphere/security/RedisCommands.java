package com.eventsphere.security;

import java.util.List;

/**
 * Minimal Redis operation surface used by {@link RedisRateLimitService}.
 * Keeping this behind an interface lets counter logic be tested without a
 * running Redis instance. Implementations must return borrowed connections
 * to their pool on close().
 */
public interface RedisCommands extends AutoCloseable {

    Object eval(String script, List<String> keys, List<String> args);

    String get(String key);

    long del(String key);

    String ping();

    @Override
    void close();
}
