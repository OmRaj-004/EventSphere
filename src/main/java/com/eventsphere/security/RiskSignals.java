package com.eventsphere.security;

/**
 * Input to the risk engine. Contains only boolean signals — no request,
 * session or database objects — so scoring is independent of Servlet/JDBC code.
 */
public record RiskSignals(
        boolean ipRateAnomaly,
        boolean accountFailureAnomaly,
        boolean subnetFailureAnomaly,
        boolean suspiciousEdgeSignal,
        boolean repeatedCaptchaFailure,
        boolean abnormalVelocity,
        boolean suspiciousClient,
        boolean trustedDevice) {

    public static RiskSignals none() {
        return new RiskSignals(false, false, false, false, false, false, false, false);
    }
}
