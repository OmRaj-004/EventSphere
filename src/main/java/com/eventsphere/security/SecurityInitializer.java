package com.eventsphere.security;

import com.eventsphere.dao.AuthSecurityEventDAO;
import jakarta.servlet.ServletContext;
import java.time.Duration;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;
import redis.clients.jedis.DefaultJedisClientConfig;
import redis.clients.jedis.HostAndPort;
import redis.clients.jedis.JedisPool;

/**
 * Owns shared security resources for the web application.
 *
 * Creates the Jedis pool once (never per request), verifies connectivity with
 * PING, installs a resilient rate limiter into the ServletContext, and closes
 * the pool on shutdown. Redis is optional; its absence only downgrades the
 * counter store to conservative local limits.
 */
public final class SecurityInitializer implements ServletContextListener {

    public static final String RATE_LIMITER_ATTRIBUTE = "eventsphere.security.rateLimiter";
    private static final String POOL_ATTRIBUTE = "eventsphere.security.redisPool";

    @Override
    public void contextInitialized(ServletContextEvent event) {
        ServletContext context = event.getServletContext();
        AuthSecurityConfig config = AuthSecurityConfig.instance();

        var cookies = context.getSessionCookieConfig();
        cookies.setHttpOnly(true);
        cookies.setSecure(config.profile() == AuthSecurityConfig.Profile.PROD);

        if (config.isSecurityEventsEnabled()) {
            AuthSecurityEventDAO eventDao = new AuthSecurityEventDAO();
            if (!eventDao.isAvailable()) {
                context.log("SECURITY_ALERT EVENT_TABLE_MISSING apply sql/migrations/V1__auth_security_events.sql");
            } else {
                eventDao.deleteOlderThanDays(config.securityEventRetentionDays());
            }
            SecurityEventLogger.instance().configure(eventDao, config.securityEventQueueSize());
        }

        if (!config.isRedisEnabled() || !config.isProductionReady()) {
            context.setAttribute(RATE_LIMITER_ATTRIBUTE, new LocalRateLimitFallback());
            context.log("SECURITY_EVENT COUNTER_STORE=local reason=redis_disabled_or_config_incomplete");
            return;
        }

        try {
            JedisPool pool = createPool(config);
            try (JedisRedisCommands commands = new JedisRedisCommands(pool.getResource())) {
                if (!"PONG".equalsIgnoreCase(commands.ping())) {
                    throw new IllegalStateException("Unexpected Redis PING response");
                }
            }

            RateLimitService redis = new RedisRateLimitService(
                    () -> new JedisRedisCommands(pool.getResource()), config.redisKeyPrefix());
            RateLimitService resilient = new FailoverRateLimitService(
                    redis,
                    new LocalRateLimitFallback(0.5),
                    message -> context.log("SECURITY_ALERT " + message));
            context.setAttribute(POOL_ATTRIBUTE, pool);
            context.setAttribute(RATE_LIMITER_ATTRIBUTE, resilient);
            context.log("SECURITY_EVENT COUNTER_STORE=redis status=connected");
        } catch (RuntimeException failure) {
            context.log("SECURITY_ALERT REDIS_UNAVAILABLE reason=" + failure.getClass().getSimpleName());
            context.setAttribute(RATE_LIMITER_ATTRIBUTE, new LocalRateLimitFallback(0.5));
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        Object pool = event.getServletContext().getAttribute(POOL_ATTRIBUTE);
        if (pool instanceof JedisPool jedisPool && !jedisPool.isClosed()) {
            jedisPool.close();
        }
        PasswordVerifier.shared().close();
        SecurityEventLogger.instance().shutdown();
        com.eventsphere.util.DBUtil.shutdown();
    }

    private static JedisPool createPool(AuthSecurityConfig config) {
        GenericObjectPoolConfig<redis.clients.jedis.Jedis> poolConfig = new GenericObjectPoolConfig<>();
        poolConfig.setMaxTotal(config.redisPoolMaxTotal());
        poolConfig.setMaxIdle(config.redisPoolMaxTotal());
        poolConfig.setMinIdle(Math.min(config.redisPoolMinIdle(), config.redisPoolMaxTotal()));
        poolConfig.setTestOnBorrow(true);
        poolConfig.setMaxWait(Duration.ofMillis(config.redisSocketTimeoutMillis()));

        DefaultJedisClientConfig.Builder clientConfig = DefaultJedisClientConfig.builder()
                .connectionTimeoutMillis(config.redisConnectTimeoutMillis())
                .socketTimeoutMillis(config.redisSocketTimeoutMillis());
        if (!config.redisPassword().isBlank()) {
            clientConfig.password(config.redisPassword());
        }
        return new JedisPool(poolConfig,
                new HostAndPort(config.redisHost(), config.redisPort()), clientConfig.build());
    }
}
