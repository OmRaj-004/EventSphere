package com.eventsphere.security;

import redis.clients.jedis.Jedis;

import java.util.List;

/** Adapter that binds one pooled Jedis connection to the RedisCommands surface. */
final class JedisRedisCommands implements RedisCommands {

    private final Jedis jedis;

    JedisRedisCommands(Jedis jedis) {
        this.jedis = jedis;
    }

    @Override
    public Object eval(String script, List<String> keys, List<String> args) {
        return jedis.eval(script, keys, args);
    }

    @Override
    public String get(String key) {
        return jedis.get(key);
    }

    @Override
    public long del(String key) {
        return jedis.del(key);
    }

    @Override
    public String ping() {
        return jedis.ping();
    }

    @Override
    public void close() {
        jedis.close();
    }
}
