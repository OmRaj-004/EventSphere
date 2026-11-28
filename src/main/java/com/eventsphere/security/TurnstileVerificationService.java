package com.eventsphere.security;

import java.io.IOException;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Verifies Cloudflare Turnstile tokens against the official Siteverify API.
 *
 * The secret key is read only from configuration, token replay is prevented by
 * a one-use HMAC-keyed counter, and transport failures fail closed. Siteverify
 * JSON is small and flat, so it is parsed with bounded regexes to avoid adding
 * a JSON provider dependency that the project does not currently ship.
 */
public final class TurnstileVerificationService implements CaptchaVerificationService {

    private static final int MAX_TOKEN_LENGTH = 4096;
    private static final Pattern STRING_FIELD = Pattern.compile(
            "\"%s\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"");
    private static final Pattern BOOL_FIELD = Pattern.compile(
            "\"%s\"\\s*:\\s*(true|false)");

    private final AuthSecurityConfig config;
    private final TurnstileClient client;
    private final RateLimitService counters;
    private final IdentifierNormalizer normalizer;

    public TurnstileVerificationService(AuthSecurityConfig config, TurnstileClient client,
                                        RateLimitService counters, IdentifierNormalizer normalizer) {
        this.config = config;
        this.client = client;
        this.counters = counters;
        this.normalizer = normalizer;
    }

    @Override
    public boolean isConfigured() {
        return config.isCaptchaConfigured();
    }

    @Override
    public CaptchaResult verify(String token, String expectedAction) {
        if (!isConfigured()) {
            return CaptchaResult.failure(CaptchaFailure.UNAVAILABLE);
        }
        if (token == null || token.isBlank()) {
            return CaptchaResult.failure(CaptchaFailure.MISSING_TOKEN);
        }
        if (token.length() > MAX_TOKEN_LENGTH) {
            return CaptchaResult.failure(CaptchaFailure.INVALID_TOKEN);
        }

        RateLimitPolicy oneUse = new RateLimitPolicy("turnstile-token", 1, config.turnstileTokenTtlSeconds());
        RateLimitResult firstUse = counters.check("captcha:token", "turnstile",
                normalizer.tokenKey(token), oneUse);
        if (!firstUse.allowed()) {
            return CaptchaResult.failure(CaptchaFailure.REUSED_TOKEN);
        }

        try {
            String json = client.verify(config.turnstileSecretKey(), token);
            if (!booleanField(json, "success")) {
                return CaptchaResult.failure(CaptchaFailure.INVALID_TOKEN);
            }
            if (!config.turnstileHostnames().isEmpty()) {
                String hostname = stringField(json, "hostname").toLowerCase(Locale.ROOT);
                if (!config.turnstileHostnames().contains(hostname)) {
                    return CaptchaResult.failure(CaptchaFailure.WRONG_HOSTNAME);
                }
            }
            if (expectedAction != null && !expectedAction.isBlank()
                    && !expectedAction.equals(stringField(json, "action"))) {
                return CaptchaResult.failure(CaptchaFailure.WRONG_ACTION);
            }
            return CaptchaResult.passed();
        } catch (IOException | RuntimeException failure) {
            // Timeouts, transport errors and malformed responses never bypass the challenge.
            return CaptchaResult.failure(CaptchaFailure.UNAVAILABLE);
        }
    }

    private static boolean booleanField(String json, String name) {
        Matcher matcher = Pattern.compile(String.format(BOOL_FIELD.pattern(), Pattern.quote(name)))
                .matcher(json == null ? "" : json);
        return matcher.find() && Boolean.parseBoolean(matcher.group(1));
    }

    private static String stringField(String json, String name) {
        Matcher matcher = Pattern.compile(String.format(STRING_FIELD.pattern(), Pattern.quote(name)))
                .matcher(json == null ? "" : json);
        if (!matcher.find()) {
            return "";
        }
        return matcher.group(1)
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\n", "\n");
    }
}
