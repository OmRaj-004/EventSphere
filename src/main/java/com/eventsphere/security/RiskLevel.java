package com.eventsphere.security;

/** Ordered decision bands; thresholds themselves are configurable. */
public enum RiskLevel {
    LOW, MODERATE, HIGH, VERY_HIGH;

    public boolean isAtLeast(RiskLevel other) {
        return this.ordinal() >= other.ordinal();
    }
}
