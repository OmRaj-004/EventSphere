package com.eventsphere.security;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class TurnstileVerificationServiceTest {

    private final AuthSecurityConfig config = new AuthSecurityConfig(name -> switch (name) {
        case "EVENTSPHERE_TURNSTILE_SITE_KEY" -> "public-site-key";
        case "EVENTSPHERE_TURNSTILE_SECRET_KEY" -> "server-secret-key";
        case "EVENTSPHERE_TURNSTILE_HOSTNAME" -> "eventsphere.example";
        case "EVENTSPHERE_TURNSTILE_ACTION" -> "auth";
        default -> null;
    });
    private final IdentifierNormalizer normalizer = new IdentifierNormalizer("hmac-secret");

    private TurnstileVerificationService service(TurnstileClient client, RateLimitService counters) {
        return new TurnstileVerificationService(config, client, counters, normalizer);
    }

    @Test
    void validTokenWithExpectedHostnameAndActionIsAccepted() {
        TurnstileVerificationService service = service(
                fakeClient("{\"success\":true,\"hostname\":\"eventsphere.example\",\"action\":\"auth\"}"),
                new LocalRateLimitFallback());
        assertTrue(service.isConfigured());
        assertEquals(CaptchaResult.passed(), service.verify("token-1", "auth"));
    }

    @Test
    void failedSiteverifyIsRejected() {
        TurnstileVerificationService service = service(
                fakeClient("{\"success\":false,\"error-codes\":[\"invalid-input-response\"]}"),
                new LocalRateLimitFallback());
        assertEquals(CaptchaFailure.INVALID_TOKEN, service.verify("token-1", "auth").failure());
    }

    @Test
    void unexpectedHostnameAndActionAreRejected() {
        assertEquals(CaptchaFailure.WRONG_HOSTNAME, service(
                fakeClient("{\"success\":true,\"hostname\":\"attacker.example\",\"action\":\"auth\"}"),
                new LocalRateLimitFallback()).verify("t1", "auth").failure());
        assertEquals(CaptchaFailure.WRONG_ACTION, service(
                fakeClient("{\"success\":true,\"hostname\":\"eventsphere.example\",\"action\":\"other\"}"),
                new LocalRateLimitFallback()).verify("t2", "auth").failure());
    }

    @Test
    void timeoutAndTransportFailureFailClosed() {
        TurnstileVerificationService service = service(new TurnstileClient() {
            @Override
            public String verify(String secret, String token) throws IOException {
                throw new IOException("simulated timeout");
            }
        }, new LocalRateLimitFallback());
        assertEquals(CaptchaFailure.UNAVAILABLE, service.verify("token-1", "auth").failure());
    }

    @Test
    void missingTokenAndUnconfiguredServiceAreRejected() {
        assertEquals(CaptchaFailure.MISSING_TOKEN, service(
                fakeClient("{\"success\":true}"), new LocalRateLimitFallback())
                .verify(null, "auth").failure());
        AuthSecurityConfig disabled = new AuthSecurityConfig(name -> null);
        TurnstileVerificationService unconfigured = new TurnstileVerificationService(
                disabled, fakeClient("{\"success\":true}"), new LocalRateLimitFallback(), normalizer);
        assertFalse(unconfigured.isConfigured());
        assertEquals(CaptchaFailure.UNAVAILABLE, unconfigured.verify("token", "auth").failure());
    }

    @Test
    void tokensCannotBeReused() {
        TurnstileClient client = fakeClient(
                "{\"success\":true,\"hostname\":\"eventsphere.example\",\"action\":\"auth\"}");
        TurnstileVerificationService service = service(client, new LocalRateLimitFallback());
        assertTrue(service.verify("token-replay", "auth").success());
        assertEquals(CaptchaFailure.REUSED_TOKEN, service.verify("token-replay", "auth").failure());
    }

    @Test
    void rawTokenNeverReachesTheCounterKey() {
        RecordingCounters counters = new RecordingCounters(new LocalRateLimitFallback());
        TurnstileVerificationService service = service(fakeClient("{\"success\":true}"), counters);
        service.verify("super-secret-token", "auth");
        assertNotNull(counters.keyHash);
        assertFalse(counters.keyHash.contains("super-secret-token"));
        assertEquals(64, counters.keyHash.length());
    }

    private static TurnstileClient fakeClient(String response) {
        return (secret, token) -> response;
    }

    private static final class RecordingCounters implements RateLimitService {
        private final RateLimitService delegate;
        private String keyHash;

        private RecordingCounters(RateLimitService delegate) {
            this.delegate = delegate;
        }

        @Override
        public RateLimitResult check(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
            this.keyHash = keyHash;
            return delegate.check(dimension, endpoint, keyHash, policy);
        }

        @Override
        public long count(String dimension, String endpoint, String keyHash) {
            return delegate.count(dimension, endpoint, keyHash);
        }

        @Override
        public void recordFailure(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
            delegate.recordFailure(dimension, endpoint, keyHash, policy);
        }

        @Override
        public void reset(String dimension, String endpoint, String keyHash) {
            delegate.reset(dimension, endpoint, keyHash);
        }
    }
}
