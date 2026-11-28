package com.eventsphere.security;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure scoring engine. It never verifies passwords, touches a database, or
 * reads Servlet objects; all inputs arrive as {@link RiskSignals}. Weights and
 * decision bands come from {@link AuthSecurityConfig}.
 *
 * Starting weights: IP +25, account +25, subnet +20, verified edge +20,
 * CAPTCHA failures +30, securely established trusted device -10.
 */
public class AuthRiskEngine {

    private final AuthSecurityConfig config;

    public AuthRiskEngine(AuthSecurityConfig config) {
        this.config = config;
    }

    public RiskDecision evaluate(RiskSignals signals) {
        if (!config.isRiskEngineEnabled()) {
            return RiskDecision.none();
        }

        int score = 0;
        List<String> matched = new ArrayList<>();

        if (signals.ipRateAnomaly()) {
            score += config.weightIpRate();
            matched.add("IP_RATE_ANOMALY");
        }
        if (signals.accountFailureAnomaly()) {
            score += config.weightAccountFailure();
            matched.add("ACCOUNT_FAILURE_ANOMALY");
        }
        if (signals.subnetFailureAnomaly()) {
            score += config.weightSubnetFailure();
            matched.add("SUBNET_FAILURE_ANOMALY");
        }
        if (signals.suspiciousEdgeSignal()) {
            score += config.weightEdgeSignal();
            matched.add("VERIFIED_EDGE_SIGNAL");
        }
        if (signals.repeatedCaptchaFailure()) {
            score += config.weightCaptchaFailure();
            matched.add("CAPTCHA_FAILURE_ANOMALY");
        }
        if (signals.abnormalVelocity()) {
            score += config.weightIpRate();
            matched.add("ABNORMAL_VELOCITY");
        }
        if (signals.suspiciousClient()) {
            score += config.weightEdgeSignal();
            matched.add("SUSPICIOUS_CLIENT");
        }
        if (signals.trustedDevice()) {
            score += config.weightTrustedDevice();
            matched.add("TRUSTED_DEVICE");
        }

        score = Math.max(0, Math.min(100, score));
        RiskLevel level = levelFor(score);
        RiskAction action = actionFor(level);
        int retry = action == RiskAction.THROTTLE ? 300 : action == RiskAction.DENY ? 60 : 0;
        return new RiskDecision(score, level, action, matched, retry);
    }

    private RiskLevel levelFor(int score) {
        if (score >= config.veryHighThreshold()) {
            return RiskLevel.VERY_HIGH;
        }
        if (score >= config.highThreshold()) {
            return RiskLevel.HIGH;
        }
        if (score >= config.moderateThreshold()) {
            return RiskLevel.MODERATE;
        }
        return RiskLevel.LOW;
    }

    private RiskAction actionFor(RiskLevel level) {
        return switch (level) {
            case LOW -> RiskAction.CONTINUE;
            case MODERATE -> RiskAction.MONITOR;
            case HIGH -> RiskAction.CHALLENGE;
            case VERY_HIGH -> "DENY".equalsIgnoreCase(config.veryHighAction())
                    ? RiskAction.DENY : RiskAction.THROTTLE;
        };
    }
}
