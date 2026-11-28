package com.eventsphere.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Service-level integration of counter failure signals with risk decisions (no Servlet/JDBC needed). */
class SecurityFlowIntegrationTest {

    private final AuthSecurityConfig config = new AuthSecurityConfig(key -> null);
    private final AuthRiskEngine engine = new AuthRiskEngine(config);
    private final LocalRateLimitFallback counters = new LocalRateLimitFallback();
    private final IdentifierNormalizer normalizer = new IdentifierNormalizer("hmac-secret");

    @Test
    void repeatedFailuresForOneAccountRaiseRiskFromLowToModerate() {
        String account = normalizer.accountKey("victim@example.com", "CUSTOMER");
        RateLimitPolicy policy = new RateLimitPolicy("account-failures", 5, 600);

        assertEquals(RiskLevel.LOW, engine.evaluate(RiskSignals.none()).level());
        for (int i = 0; i < 5; i++) {
            counters.recordFailure("account", "/login", account, policy);
        }
        boolean anomaly = counters.count("account:failure", "/login", account) >= config.accountFailureLimit();
        assertTrue(anomaly);
        RiskDecision decision = engine.evaluate(new RiskSignals(false, anomaly, false, false, false, false, false, false));
        assertEquals(RiskLevel.MODERATE, decision.level());
        assertEquals(RiskAction.MONITOR, decision.action());
    }

    @Test
    void distributedAttemptsAgainstSameAccountAccumulateOneFailureCounter() {
        String account = normalizer.accountKey("victim@example.com", "CUSTOMER");
        String ipA = normalizer.ipKey("198.51.100.10");
        String ipB = normalizer.ipKey("203.0.113.20");
        RateLimitPolicy policy = new RateLimitPolicy("account-failures", 5, 600);

        // Different source IPs, same account identifier.
        counters.check("ip", "/login", ipA, new RateLimitPolicy("login-ip", 10, 300));
        counters.check("ip", "/login", ipB, new RateLimitPolicy("login-ip", 10, 300));
        counters.recordFailure("account", "/login", account, policy);
        counters.recordFailure("account", "/login", account, policy);
        assertEquals(2, counters.count("account:failure", "/login", account));
        assertEquals(1, counters.count("ip", "/login", ipA));
        assertEquals(1, counters.count("ip", "/login", ipB));
    }

    @Test
    void globalSpikeAndCaptchaFailuresReachChallengeBeforeVerification() {
        int global = (int) counters.check("global", "/login", "all",
                new RateLimitPolicy("global", 100, 600)).count();
        for (int i = 0; i < 3; i++) {
            counters.recordFailure("captcha", "/login", "ip-hash",
                    new RateLimitPolicy("captcha", 3, 600));
        }
        boolean velocity = global >= config.globalFailureThreshold();
        boolean captcha = counters.count("captcha:failure", "/login", "ip-hash") >= config.captchaFailureLimit();
        RiskDecision decision = engine.evaluate(new RiskSignals(false, false, false, false, captcha, velocity, false, false));
        assertEquals(30, decision.score());
        assertEquals(RiskAction.MONITOR, decision.action());
        assertFalse(decision.isBlocked());
    }
}
