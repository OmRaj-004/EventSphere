package com.eventsphere.security;

import java.util.List;

/** Result of risk evaluation. Signal names are safe for structured logging. */
public record RiskDecision(
        int score,
        RiskLevel level,
        RiskAction action,
        List<String> signals,
        int retryAfterSeconds) {

    public RiskDecision {
        signals = List.copyOf(signals);
    }

    public static RiskDecision none() {
        return new RiskDecision(0, RiskLevel.LOW, RiskAction.CONTINUE, List.of(), 0);
    }

    public boolean isChallengeRequired() {
        return action == RiskAction.CHALLENGE;
    }

    public boolean isBlocked() {
        return action == RiskAction.THROTTLE || action == RiskAction.DENY;
    }
}
