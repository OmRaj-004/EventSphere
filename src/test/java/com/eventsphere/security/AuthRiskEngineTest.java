package com.eventsphere.security;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuthRiskEngineTest {

    private AuthSecurityConfig config(String key, String value) {
        return new AuthSecurityConfig(name -> name.equals(key) ? value : null);
    }

    private AuthSecurityConfig defaults() {
        return new AuthSecurityConfig(name -> null);
    }

    @Test
    void noSignalsProduceLowContinue() {
        RiskDecision decision = new AuthRiskEngine(defaults()).evaluate(RiskSignals.none());
        assertEquals(0, decision.score());
        assertEquals(RiskLevel.LOW, decision.level());
        assertEquals(RiskAction.CONTINUE, decision.action());
        assertTrue(decision.signals().isEmpty());
    }

    @Test
    void weightsAreAddedAndMappedToModerateBand() {
        RiskSignals signals = new RiskSignals(true, false, false, false, false, false, false, false);
        RiskDecision decision = new AuthRiskEngine(defaults()).evaluate(signals);
        assertEquals(25, decision.score());
        assertEquals(RiskLevel.MODERATE, decision.level());
        assertEquals(RiskAction.MONITOR, decision.action());
        assertEquals(List.of("IP_RATE_ANOMALY"), decision.signals());
    }

    @Test
    void twoSignalsReachHighAndRequireChallenge() {
        RiskSignals signals = new RiskSignals(true, true, false, false, false, false, false, false);
        RiskDecision decision = new AuthRiskEngine(defaults()).evaluate(signals);
        assertEquals(50, decision.score());
        assertEquals(RiskLevel.HIGH, decision.level());
        assertEquals(RiskAction.CHALLENGE, decision.action());
        assertTrue(decision.isChallengeRequired());
        assertFalse(decision.isBlocked());
    }

    @Test
    void fourSignalsReachVeryHighAndThrottleByDefault() {
        RiskSignals signals = new RiskSignals(true, true, true, true, false, false, false, false);
        RiskDecision decision = new AuthRiskEngine(defaults()).evaluate(signals);
        assertEquals(90, decision.score());
        assertEquals(RiskLevel.VERY_HIGH, decision.level());
        assertEquals(RiskAction.THROTTLE, decision.action());
        assertTrue(decision.isBlocked());
        assertTrue(decision.retryAfterSeconds() > 0);
    }

    @Test
    void captchaFailuresReachModerateOnTheirOwn() {
        RiskSignals signals = new RiskSignals(false, false, false, false, true, false, false, false);
        RiskDecision decision = new AuthRiskEngine(defaults()).evaluate(signals);
        assertEquals(30, decision.score());
        assertEquals(RiskLevel.MODERATE, decision.level());
        assertEquals(RiskAction.MONITOR, decision.action());
    }

    @Test
    void trustedDeviceSignalReducesScoreButNeverBelowZero() {
        RiskSignals signals = new RiskSignals(false, false, false, false, false, false, false, true);
        RiskDecision decision = new AuthRiskEngine(defaults()).evaluate(signals);
        assertEquals(0, decision.score());
        assertEquals(RiskLevel.LOW, decision.level());
    }

    @Test
    void scoreIsClampedToHundredWithAllSignals() {
        RiskSignals all = new RiskSignals(true, true, true, true, true, true, true, false);
        assertEquals(100, new AuthRiskEngine(defaults()).evaluate(all).score());
    }

    @Test
    void weightsAndThresholdsAreConfigurable() {
        AuthSecurityConfig config = new AuthSecurityConfig(name -> switch (name) {
            case "EVENTSPHERE_RISK_WEIGHT_IP_RATE" -> "10";
            case "EVENTSPHERE_RISK_MODERATE_THRESHOLD" -> "5";
            case "EVENTSPHERE_RISK_HIGH_THRESHOLD" -> "15";
            case "EVENTSPHERE_RISK_VERY_HIGH_THRESHOLD" -> "40";
            case "EVENTSPHERE_RISK_VERY_HIGH_ACTION" -> "DENY";
            default -> null;
        });
        RiskSignals signals = new RiskSignals(true, true, false, false, false, false, false, false);
        RiskDecision decision = new AuthRiskEngine(config).evaluate(signals);
        assertEquals(35, decision.score());
        assertEquals(RiskLevel.HIGH, decision.level());
        assertEquals(RiskAction.CHALLENGE, decision.action());

        RiskSignals strong = new RiskSignals(true, true, true, false, false, false, false, false);
        assertEquals(RiskAction.DENY, new AuthRiskEngine(config).evaluate(strong).action());
    }

    @Test
    void disabledEngineAlwaysReturnsLow() {
        AuthSecurityConfig config = config("EVENTSPHERE_AUTH_RISK_ENGINE_ENABLED", "false");
        RiskSignals all = new RiskSignals(true, true, true, true, true, true, true, false);
        assertEquals(RiskDecision.none(), new AuthRiskEngine(config).evaluate(all));
    }

    @Test
    void noSingleDefaultSignalReachesHigh() {
        AuthRiskEngine engine = new AuthRiskEngine(defaults());
        assertFalse(engine.evaluate(new RiskSignals(true, false, false, false, false, false, false, false)).isChallengeRequired());
        assertFalse(engine.evaluate(new RiskSignals(false, true, false, false, false, false, false, false)).isChallengeRequired());
        assertFalse(engine.evaluate(new RiskSignals(false, false, false, false, true, false, false, false)).isChallengeRequired());
    }
}
