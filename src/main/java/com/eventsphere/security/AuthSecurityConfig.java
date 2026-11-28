package com.eventsphere.security;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;

/**
 * Central configuration for the authentication security layer.
 *
 * Values follow the project's existing convention: environment variables are
 * read from System.getenv() with the EVENTSPHERE_ prefix. Safe development
 * defaults are provided; in PROD, missing mandatory secrets are reported via
 * missingMandatorySettings() so the filter can fail closed instead of running
 * with an incomplete security configuration.
 */
public final class AuthSecurityConfig {

    public enum Profile { DEV, PROD }

    private static final AuthSecurityConfig INSTANCE = new AuthSecurityConfig(System::getenv);

    private final Profile profile;
    private final String hmacSecret;
    private final boolean rateLimitEnabled;
    private final List<String> trustedProxies;
    private final Map<String, RateLimitPolicy> ipPolicies;
    private final int accountFailureLimit;
    private final int accountFailureWindowSeconds;
    private final int globalFailureThreshold;
    private final int globalWindowSeconds;
    private final int maxParameterLength;
    private final long maxBodyBytes;
    private final boolean redisEnabled;
    private final String redisHost;
    private final int redisPort;
    private final String redisPassword;
    private final String redisKeyPrefix;
    private final int redisPoolMaxTotal;
    private final int redisPoolMinIdle;
    private final int redisConnectTimeoutMillis;
    private final int redisSocketTimeoutMillis;
    private final boolean riskEngineEnabled;
    private final int weightIpRate;
    private final int weightAccountFailure;
    private final int weightSubnetFailure;
    private final int weightEdgeSignal;
    private final int weightCaptchaFailure;
    private final int weightTrustedDevice;
    private final int moderateThreshold;
    private final int highThreshold;
    private final int veryHighThreshold;
    private final String veryHighAction;
    private final double moderateTightenFactor;
    private final double ipAnomalyRatio;
    private final int subnetFailureLimit;
    private final int subnetFailureWindowSeconds;
    private final int captchaFailureLimit;
    private final int captchaFailureWindowSeconds;
    private final String turnstileMode;
    private final String turnstileSiteKey;
    private final String turnstileSecretKey;
    private final List<String> turnstileHostnames;
    private final String turnstileAction;
    private final String turnstileVerifyUrl;
    private final int turnstileConnectTimeoutMillis;
    private final int turnstileRequestTimeoutMillis;
    private final int turnstileTokenTtlSeconds;
    private final boolean securityEventsEnabled;
    private final int securityEventQueueSize;
    private final int securityEventRetentionDays;
    private final List<String> missingMandatorySettings;

    public static AuthSecurityConfig instance() {
        return INSTANCE;
    }

    /** Visible for tests so environment values can be injected deterministically. */
    public AuthSecurityConfig(Function<String, String> env) {
        this.profile = "PROD".equalsIgnoreCase(value(env, "EVENTSPHERE_APP_PROFILE", "DEV"))
                ? Profile.PROD : Profile.DEV;

        List<String> missing = new ArrayList<>();
        String secret = value(env, "EVENTSPHERE_HMAC_SECRET", "");
        if (secret.isBlank()) {
            if (this.profile == Profile.PROD) {
                missing.add("EVENTSPHERE_HMAC_SECRET");
                // Ephemeral value only: PROD requests are rejected while config is incomplete.
                this.hmacSecret = UUID.randomUUID().toString();
            } else {
                this.hmacSecret = "eventsphere-dev-only-hmac-secret-change-me";
            }
        } else {
            this.hmacSecret = secret;
        }

        this.rateLimitEnabled = !"false".equalsIgnoreCase(
                value(env, "EVENTSPHERE_AUTH_RATE_LIMIT_ENABLED", "true"));

        String proxyList = value(env, "EVENTSPHERE_TRUSTED_PROXIES", "");
        List<String> proxies = new ArrayList<>();
        for (String entry : proxyList.split(",")) {
            if (!entry.isBlank()) {
                proxies.add(entry.trim());
            }
        }
        this.trustedProxies = List.copyOf(proxies);

        Map<String, RateLimitPolicy> policies = new LinkedHashMap<>();
        policies.put("/login", new RateLimitPolicy("login-ip",
                intValue(env, "EVENTSPHERE_AUTH_IP_LIMIT", 10, 1),
                intValue(env, "EVENTSPHERE_AUTH_IP_LIMIT_WINDOW_SECONDS", 300, 1)));
        policies.put("/register", new RateLimitPolicy("register-ip",
                intValue(env, "EVENTSPHERE_AUTH_REGISTER_IP_LIMIT", 5, 1),
                intValue(env, "EVENTSPHERE_AUTH_REGISTER_WINDOW_SECONDS", 3600, 1)));
        policies.put("/forgot-password", new RateLimitPolicy("forgot-password-ip",
                intValue(env, "EVENTSPHERE_AUTH_FORGOT_IP_LIMIT", 5, 1),
                intValue(env, "EVENTSPHERE_AUTH_FORGOT_WINDOW_SECONDS", 3600, 1)));
        policies.put("/reset-password", new RateLimitPolicy("reset-password-ip",
                intValue(env, "EVENTSPHERE_AUTH_RESET_IP_LIMIT", 5, 1),
                intValue(env, "EVENTSPHERE_AUTH_RESET_WINDOW_SECONDS", 3600, 1)));
        RateLimitPolicy adminCreation = new RateLimitPolicy("admin-account-creation-ip",
                intValue(env, "EVENTSPHERE_AUTH_ADMIN_CREATE_IP_LIMIT", 5, 1),
                intValue(env, "EVENTSPHERE_AUTH_ADMIN_CREATE_WINDOW_SECONDS", 3600, 1));
        policies.put("/admin/admins", adminCreation);
        policies.put("/admin/hosts", adminCreation);
        this.ipPolicies = Map.copyOf(policies);

        this.accountFailureLimit = intValue(env, "EVENTSPHERE_AUTH_ACCOUNT_FAILURE_LIMIT", 5, 1);
        this.accountFailureWindowSeconds = intValue(env, "EVENTSPHERE_AUTH_ACCOUNT_FAILURE_WINDOW_SECONDS", 600, 1);
        this.globalFailureThreshold = intValue(env, "EVENTSPHERE_AUTH_GLOBAL_FAILURE_THRESHOLD", 100, 1);
        this.globalWindowSeconds = intValue(env, "EVENTSPHERE_AUTH_GLOBAL_WINDOW_SECONDS", 600, 1);
        this.maxParameterLength = intValue(env, "EVENTSPHERE_AUTH_MAX_PARAMETER_LENGTH", 4096, 1);
        this.maxBodyBytes = longValue(env, "EVENTSPHERE_AUTH_MAX_BODY_BYTES", 16384L, 1L);

        this.redisEnabled = "true".equalsIgnoreCase(value(env, "EVENTSPHERE_REDIS_ENABLED", "false"));
        String redisHostSetting = env.apply("EVENTSPHERE_REDIS_HOST");
        this.redisHost = redisHostSetting == null || redisHostSetting.isBlank()
                ? "localhost" : redisHostSetting.trim();
        if (this.redisEnabled && this.profile == Profile.PROD
                && (redisHostSetting == null || redisHostSetting.isBlank())) {
            missing.add("EVENTSPHERE_REDIS_HOST");
        }
        this.redisPort = intValue(env, "EVENTSPHERE_REDIS_PORT", 6379, 1);
        this.redisPassword = value(env, "EVENTSPHERE_REDIS_PASSWORD", "");
        this.redisKeyPrefix = value(env, "EVENTSPHERE_REDIS_KEY_PREFIX", "eventsphere:auth");
        this.redisPoolMaxTotal = intValue(env, "EVENTSPHERE_REDIS_POOL_MAX_TOTAL", 16, 1);
        this.redisPoolMinIdle = intValue(env, "EVENTSPHERE_REDIS_POOL_MIN_IDLE", 2, 0);
        this.redisConnectTimeoutMillis = intValue(env, "EVENTSPHERE_REDIS_CONNECT_TIMEOUT_MS", 2000, 1);
        this.redisSocketTimeoutMillis = intValue(env, "EVENTSPHERE_REDIS_SOCKET_TIMEOUT_MS", 2000, 1);

        this.riskEngineEnabled = !"false".equalsIgnoreCase(
                value(env, "EVENTSPHERE_AUTH_RISK_ENGINE_ENABLED", "true"));
        this.weightIpRate = intValue(env, "EVENTSPHERE_RISK_WEIGHT_IP_RATE", 25, -100);
        this.weightAccountFailure = intValue(env, "EVENTSPHERE_RISK_WEIGHT_ACCOUNT_FAILURE", 25, -100);
        this.weightSubnetFailure = intValue(env, "EVENTSPHERE_RISK_WEIGHT_SUBNET_FAILURE", 20, -100);
        this.weightEdgeSignal = intValue(env, "EVENTSPHERE_RISK_WEIGHT_EDGE_SIGNAL", 20, -100);
        this.weightCaptchaFailure = intValue(env, "EVENTSPHERE_RISK_WEIGHT_CAPTCHA_FAILURE", 30, -100);
        this.weightTrustedDevice = intValue(env, "EVENTSPHERE_RISK_WEIGHT_TRUSTED_DEVICE", -10, -100);
        this.moderateThreshold = intValue(env, "EVENTSPHERE_RISK_MODERATE_THRESHOLD", 25, 1);
        this.highThreshold = intValue(env, "EVENTSPHERE_RISK_HIGH_THRESHOLD", 50, 1);
        this.veryHighThreshold = intValue(env, "EVENTSPHERE_RISK_VERY_HIGH_THRESHOLD", 75, 1);
        this.veryHighAction = value(env, "EVENTSPHERE_RISK_VERY_HIGH_ACTION", "THROTTLE")
                .trim().toUpperCase(Locale.ROOT);
        this.moderateTightenFactor = boundedDouble(env, "EVENTSPHERE_RISK_MODERATE_TIGHTEN_FACTOR", 0.5, 0.1, 1.0);
        this.ipAnomalyRatio = boundedDouble(env, "EVENTSPHERE_RISK_IP_ANOMALY_RATIO", 0.8, 0.1, 1.0);
        this.subnetFailureLimit = intValue(env, "EVENTSPHERE_RISK_SUBNET_FAILURE_LIMIT", 20, 1);
        this.subnetFailureWindowSeconds = intValue(env, "EVENTSPHERE_RISK_SUBNET_WINDOW_SECONDS", 600, 1);
        this.captchaFailureLimit = intValue(env, "EVENTSPHERE_RISK_CAPTCHA_FAILURE_LIMIT", 3, 1);
        this.captchaFailureWindowSeconds = intValue(env, "EVENTSPHERE_RISK_CAPTCHA_WINDOW_SECONDS", 600, 1);

        boolean captchaAllowed = !"false".equalsIgnoreCase(
                value(env, "EVENTSPHERE_AUTH_CAPTCHA_ENABLED", "true"));
        this.turnstileMode = captchaAllowed
                ? value(env, "EVENTSPHERE_TURNSTILE_MODE", "SUSPICIOUS").trim().toUpperCase(Locale.ROOT)
                : "OFF";
        this.turnstileSiteKey = value(env, "EVENTSPHERE_TURNSTILE_SITE_KEY", "");
        this.turnstileSecretKey = value(env, "EVENTSPHERE_TURNSTILE_SECRET_KEY", "");
        List<String> hostnames = new ArrayList<>();
        for (String entry : value(env, "EVENTSPHERE_TURNSTILE_HOSTNAME", "").split(",")) {
            if (!entry.isBlank()) {
                hostnames.add(entry.trim().toLowerCase(Locale.ROOT));
            }
        }
        this.turnstileHostnames = List.copyOf(hostnames);
        this.turnstileAction = value(env, "EVENTSPHERE_TURNSTILE_ACTION", "auth");
        this.turnstileVerifyUrl = value(env, "EVENTSPHERE_TURNSTILE_VERIFY_URL",
                "https://challenges.cloudflare.com/turnstile/v0/siteverify");
        this.turnstileConnectTimeoutMillis = intValue(env, "EVENTSPHERE_TURNSTILE_CONNECT_TIMEOUT_MS", 2000, 1);
        this.turnstileRequestTimeoutMillis = intValue(env, "EVENTSPHERE_TURNSTILE_REQUEST_TIMEOUT_MS", 5000, 1);
        this.turnstileTokenTtlSeconds = intValue(env, "EVENTSPHERE_TURNSTILE_TOKEN_TTL_SECONDS", 300, 1);
        this.securityEventsEnabled = !"false".equalsIgnoreCase(
                value(env, "EVENTSPHERE_SECURITY_EVENTS_ENABLED", "true"));
        this.securityEventQueueSize = intValue(env, "EVENTSPHERE_SECURITY_EVENT_QUEUE_SIZE", 1000, 1);
        this.securityEventRetentionDays = intValue(env, "EVENTSPHERE_SECURITY_EVENT_RETENTION_DAYS", 90, 1);
        if (this.profile == Profile.PROD && !"OFF".equals(this.turnstileMode)
                && (this.turnstileSecretKey.isBlank() || this.turnstileSiteKey.isBlank())) {
            missing.add("EVENTSPHERE_TURNSTILE_SECRET_KEY/EVENTSPHERE_TURNSTILE_SITE_KEY");
        }
        this.missingMandatorySettings = List.copyOf(missing);
    }

    public Profile profile() {
        return profile;
    }

    public String hmacSecret() {
        return hmacSecret;
    }

    public boolean isRateLimitEnabled() {
        return rateLimitEnabled;
    }

    public List<String> trustedProxies() {
        return trustedProxies;
    }

    public RateLimitPolicy ipPolicy(String servletPath) {
        return ipPolicies.get(normalizePath(servletPath));
    }

    public Map<String, RateLimitPolicy> ipPolicies() {
        return ipPolicies;
    }

    public int accountFailureLimit() {
        return accountFailureLimit;
    }

    public int accountFailureWindowSeconds() {
        return accountFailureWindowSeconds;
    }

    public int globalFailureThreshold() {
        return globalFailureThreshold;
    }

    public int globalWindowSeconds() {
        return globalWindowSeconds;
    }

    public int maxParameterLength() {
        return maxParameterLength;
    }

    public long maxBodyBytes() {
        return maxBodyBytes;
    }

    public List<String> missingMandatorySettings() {
        return missingMandatorySettings;
    }

    public boolean isProductionReady() {
        return missingMandatorySettings.isEmpty();
    }

    public boolean isRedisEnabled() {
        return redisEnabled;
    }

    public String redisHost() {
        return redisHost;
    }

    public int redisPort() {
        return redisPort;
    }

    public String redisPassword() {
        return redisPassword;
    }

    public String redisKeyPrefix() {
        return redisKeyPrefix;
    }

    public int redisPoolMaxTotal() {
        return redisPoolMaxTotal;
    }

    public int redisPoolMinIdle() {
        return redisPoolMinIdle;
    }

    public int redisConnectTimeoutMillis() {
        return redisConnectTimeoutMillis;
    }

    public int redisSocketTimeoutMillis() {
        return redisSocketTimeoutMillis;
    }

    public boolean isRiskEngineEnabled() {
        return riskEngineEnabled;
    }

    public int weightIpRate() { return weightIpRate; }
    public int weightAccountFailure() { return weightAccountFailure; }
    public int weightSubnetFailure() { return weightSubnetFailure; }
    public int weightEdgeSignal() { return weightEdgeSignal; }
    public int weightCaptchaFailure() { return weightCaptchaFailure; }
    public int weightTrustedDevice() { return weightTrustedDevice; }
    public int moderateThreshold() { return moderateThreshold; }
    public int highThreshold() { return highThreshold; }
    public int veryHighThreshold() { return veryHighThreshold; }
    public String veryHighAction() { return veryHighAction; }
    public double moderateTightenFactor() { return moderateTightenFactor; }
    public double ipAnomalyRatio() { return ipAnomalyRatio; }
    public int subnetFailureLimit() { return subnetFailureLimit; }
    public int subnetFailureWindowSeconds() { return subnetFailureWindowSeconds; }
    public int captchaFailureLimit() { return captchaFailureLimit; }
    public int captchaFailureWindowSeconds() { return captchaFailureWindowSeconds; }
    public String turnstileMode() { return turnstileMode; }
    public String turnstileSiteKey() { return turnstileSiteKey; }
    public String turnstileSecretKey() { return turnstileSecretKey; }
    public List<String> turnstileHostnames() { return turnstileHostnames; }
    public String turnstileAction() { return turnstileAction; }
    public String turnstileVerifyUrl() { return turnstileVerifyUrl; }
    public int turnstileConnectTimeoutMillis() { return turnstileConnectTimeoutMillis; }
    public int turnstileRequestTimeoutMillis() { return turnstileRequestTimeoutMillis; }
    public int turnstileTokenTtlSeconds() { return turnstileTokenTtlSeconds; }
    public boolean isSecurityEventsEnabled() { return securityEventsEnabled; }
    public int securityEventQueueSize() { return securityEventQueueSize; }
    public int securityEventRetentionDays() { return securityEventRetentionDays; }

    public boolean isCaptchaConfigured() {
        return !"OFF".equals(turnstileMode) && !turnstileSiteKey.isBlank() && !turnstileSecretKey.isBlank();
    }

    public boolean isStrictAdminChallenge() {
        return "STRICT_ADMIN".equals(turnstileMode) || "STRICT".equals(turnstileMode);
    }

    private static String normalizePath(String path) {
        if (path == null || path.isBlank()) {
            return "";
        }
        String normalized = path.trim().toLowerCase(Locale.ROOT);
        int index = normalized.indexOf(';');
        return index < 0 ? normalized : normalized.substring(0, index);
    }

    private static String value(Function<String, String> env, String key, String fallback) {
        String raw = env.apply(key);
        return raw == null || raw.isBlank() ? fallback : raw;
    }

    private static int intValue(Function<String, String> env, String key, int fallback, int minimum) {
        try {
            int parsed = Integer.parseInt(value(env, key, String.valueOf(fallback)));
            return Math.max(minimum, parsed);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static long longValue(Function<String, String> env, String key, long fallback, long minimum) {
        try {
            long parsed = Long.parseLong(value(env, key, String.valueOf(fallback)));
            return Math.max(minimum, parsed);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static double boundedDouble(Function<String, String> env, String key,
                                        double fallback, double minimum, double maximum) {
        try {
            double parsed = Double.parseDouble(value(env, key, String.valueOf(fallback)));
            return Math.max(minimum, Math.min(maximum, parsed));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
