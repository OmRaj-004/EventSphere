package com.eventsphere.security;

/** Structured security event. Only hashed identifiers are allowed in its fields. */
public record SecurityEvent(
        String eventType,
        String identifierHash,
        String ipHash,
        int riskScore,
        String riskLevel,
        String actionTaken) {

    public SecurityEvent {
        eventType = capped(eventType, 50);
        identifierHash = capped(identifierHash, 64);
        ipHash = capped(ipHash, 64);
        riskLevel = capped(riskLevel, 16);
        actionTaken = capped(actionTaken, 32);
        riskScore = Math.max(0, Math.min(100, riskScore));
    }

    private static String capped(String value, int maximum) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.length() > maximum ? trimmed.substring(0, maximum) : trimmed;
    }
}
