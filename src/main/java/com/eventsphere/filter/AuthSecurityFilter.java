package com.eventsphere.filter;

import com.eventsphere.security.AuthRiskEngine;
import com.eventsphere.security.AuthSecurityConfig;
import com.eventsphere.security.CaptchaResult;
import com.eventsphere.security.CaptchaVerificationService;
import com.eventsphere.security.ClientIpResolver;
import com.eventsphere.security.IdentifierNormalizer;
import com.eventsphere.security.LocalRateLimitFallback;
import com.eventsphere.security.RateLimitPolicy;
import com.eventsphere.security.RateLimitResult;
import com.eventsphere.security.RateLimitService;
import com.eventsphere.security.RiskAction;
import com.eventsphere.security.RiskDecision;
import com.eventsphere.security.RiskSignals;
import com.eventsphere.security.SecurityEvent;
import com.eventsphere.security.SecurityEventLogger;
import com.eventsphere.security.SecurityInitializer;
import com.eventsphere.security.TurnstileHttpClient;
import com.eventsphere.security.TurnstileVerificationService;
import jakarta.servlet.Filter;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Layer 2 entry point for authentication endpoints.
 *
 * Checks request structure/size, resolves the client address through the
 * trusted-proxy policy, and counts each request before any database lookup or
 * BCrypt verification, then applies the adaptive risk decision. Turnstile and
 * CSRF are added in later checkpoints behind the request attributes set here.
 */
public class AuthSecurityFilter implements Filter {

    private static final int STATUS_TOO_MANY_REQUESTS = 429;

    public static final String ATTR_IP_HASH = "eventsphere.security.ipHash";
    public static final String ATTR_ACCOUNT_KEY = "eventsphere.security.accountKey";
    public static final String ATTR_ENDPOINT = "eventsphere.security.endpoint";
    public static final String ATTR_RATE_LIMIT = "eventsphere.security.rateLimit";
    public static final String ATTR_RISK_DECISION = "eventsphere.security.riskDecision";
    public static final String ATTR_CHALLENGE_REQUIRED = "eventsphere.security.challengeRequired";
    public static final String ATTR_CAPTCHA_PASSED = "eventsphere.security.captchaPassed";

    private AuthSecurityConfig config;
    private RateLimitService rateLimitService;
    private IdentifierNormalizer normalizer;
    private ClientIpResolver ipResolver;
    private AuthRiskEngine riskEngine;
    private CaptchaVerificationService captchaService;
    private ServletContext context;
    private final AtomicBoolean configurationAlertLogged = new AtomicBoolean(false);

    @Override
    public void init(FilterConfig filterConfig) {
        this.context = filterConfig.getServletContext();
        this.config = AuthSecurityConfig.instance();
        Object shared = context.getAttribute(SecurityInitializer.RATE_LIMITER_ATTRIBUTE);
        this.rateLimitService = shared instanceof RateLimitService service
                ? service : new LocalRateLimitFallback();
        this.normalizer = new IdentifierNormalizer(config.hmacSecret());
        this.ipResolver = new ClientIpResolver();
        this.riskEngine = new AuthRiskEngine(config);
        this.captchaService = new TurnstileVerificationService(config,
                new TurnstileHttpClient(config), rateLimitService, normalizer);
    }

    /** Visible for tests; production instances are created by init(). */
    public AuthSecurityFilter(AuthSecurityConfig config, RateLimitService rateLimitService,
                              IdentifierNormalizer normalizer, ClientIpResolver ipResolver) {
        this(config, rateLimitService, normalizer, ipResolver, new AuthRiskEngine(config),
                new TurnstileVerificationService(config, new TurnstileHttpClient(config),
                        rateLimitService, normalizer));
    }

    public AuthSecurityFilter(AuthSecurityConfig config, RateLimitService rateLimitService,
                              IdentifierNormalizer normalizer, ClientIpResolver ipResolver,
                              AuthRiskEngine riskEngine) {
        this(config, rateLimitService, normalizer, ipResolver, riskEngine,
                new TurnstileVerificationService(config, new TurnstileHttpClient(config),
                        rateLimitService, normalizer));
    }

    public AuthSecurityFilter(AuthSecurityConfig config, RateLimitService rateLimitService,
                              IdentifierNormalizer normalizer, ClientIpResolver ipResolver,
                              AuthRiskEngine riskEngine, CaptchaVerificationService captchaService) {
        this.config = config;
        this.rateLimitService = rateLimitService;
        this.normalizer = normalizer;
        this.ipResolver = ipResolver;
        this.riskEngine = riskEngine;
        this.captchaService = captchaService;
    }

    public AuthSecurityFilter() {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        if (!"POST".equalsIgnoreCase(httpRequest.getMethod())) {
            chain.doFilter(request, response);
            return;
        }

        if (!config.isProductionReady()) {
            logAlert("AUTH_CONFIG_INCOMPLETE missing=" + config.missingMandatorySettings());
            httpResponse.setHeader("Retry-After", "60");
            httpResponse.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Authentication is temporarily unavailable. Please try again later.");
            return;
        }

        if (!config.isRateLimitEnabled()) {
            chain.doFilter(request, response);
            return;
        }

        if (!hasValidStructure(httpRequest, httpResponse)) {
            return;
        }

        String endpoint = httpRequest.getServletPath() == null ? "" : httpRequest.getServletPath();
        if (("/admin/admins".equals(endpoint) || "/admin/hosts".equals(endpoint))
                && !"create".equalsIgnoreCase(httpRequest.getParameter("action"))) {
            chain.doFilter(request, response);
            return;
        }
        RateLimitPolicy policy = config.ipPolicy(endpoint);
        if (policy == null) {
            chain.doFilter(request, response);
            return;
        }

        String ip = ipResolver.resolve(httpRequest.getRemoteAddr(),
                httpRequest.getHeader("X-Forwarded-For"),
                httpRequest.getHeader("Forwarded"),
                config.trustedProxies());
        String ipHash = normalizer.ipKey(ip);
        RateLimitResult result;
        try {
            result = rateLimitService.check("ip", endpoint, ipHash, policy);
        } catch (RuntimeException failure) {
            logAlert("COUNTER_STORE_FAILURE reason=" + failure.getClass().getSimpleName());
            httpResponse.setHeader("Retry-After", "60");
            httpResponse.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Authentication is temporarily unavailable. Please try again later.");
            return;
        }

        String accountKey = normalizer.accountKey(
                httpRequest.getParameter("email"), httpRequest.getParameter("role"));
        httpRequest.setAttribute(ATTR_IP_HASH, ipHash);
        httpRequest.setAttribute(ATTR_ENDPOINT, endpoint);
        httpRequest.setAttribute(ATTR_ACCOUNT_KEY, accountKey);
        httpRequest.setAttribute(ATTR_RATE_LIMIT, result);

        if (!result.allowed()) {
            logEvent(rateLimitEventType(endpoint), endpoint, ipHash, accountKey, 0, "THROTTLE");
            httpResponse.setHeader("Retry-After", String.valueOf(result.retryAfterSeconds()));
            httpResponse.sendError(STATUS_TOO_MANY_REQUESTS,
                    "Too many authentication attempts. Please try again shortly.");
            return;
        }

        RiskDecision decision = evaluateRisk(endpoint, ipHash, accountKey,
                normalizer.subnetKey(ip), policy, result);
        httpRequest.setAttribute(ATTR_RISK_DECISION, decision);
        httpRequest.setAttribute(ATTR_CHALLENGE_REQUIRED, decision.isChallengeRequired());

        if (decision.isBlocked()) {
            logEvent("AUTHENTICATION_TEMPORARILY_RESTRICTED", endpoint, ipHash, accountKey,
                    decision.score(), decision.action().name());
            httpResponse.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
            httpResponse.sendError(STATUS_TOO_MANY_REQUESTS,
                    "Too many authentication attempts. Please try again shortly.");
            return;
        }

        if (!challengeSatisfied(httpRequest, httpResponse, endpoint, ipHash, accountKey, decision)) {
            return;
        }

        if (decision.action() == RiskAction.MONITOR) {
            RateLimitPolicy tightened = new RateLimitPolicy(policy.name() + ":tightened",
                    Math.max(1, (int) Math.ceil(policy.maxRequests() * config.moderateTightenFactor())),
                    policy.windowSeconds());
            RateLimitResult stricter = rateLimitService.check("ip:tightened", endpoint, ipHash, tightened);
            if (!stricter.allowed()) {
                logEvent(rateLimitEventType(endpoint), endpoint, ipHash, accountKey, decision.score(), "MONITOR");
                httpResponse.setHeader("Retry-After", String.valueOf(stricter.retryAfterSeconds()));
                httpResponse.sendError(STATUS_TOO_MANY_REQUESTS,
                        "Too many authentication attempts. Please try again shortly.");
                return;
            }
        }

        if (decision.score() >= config.moderateThreshold()) {
            logEvent("SUSPICIOUS_CLIENT", endpoint, ipHash, accountKey, decision.score(), decision.action().name());
        }
        chain.doFilter(request, response);
    }

    private RiskDecision evaluateRisk(String endpoint, String ipHash, String accountKey,
                                      String subnetKey, RateLimitPolicy policy, RateLimitResult ipResult) {
        RateLimitPolicy globalPolicy = new RateLimitPolicy("global",
                config.globalFailureThreshold(), config.globalWindowSeconds());
        long globalRequests;
        try {
            globalRequests = rateLimitService.check("global", endpoint, "all", globalPolicy).count();
        } catch (RuntimeException failure) {
            logAlert("COUNTER_STORE_FAILURE reason=" + failure.getClass().getSimpleName());
            globalRequests = Long.MAX_VALUE;
        }

        long accountFailures = safeCount("account:failure", endpoint, accountKey);
        long subnetFailures = safeCount("subnet:failure", endpoint, subnetKey);
        long captchaFailures = safeCount("captcha:failure", endpoint, ipHash);

        boolean ipAnomaly = ipResult.count() >= Math.ceil(policy.maxRequests() * config.ipAnomalyRatio());
        boolean accountAnomaly = accountFailures >= config.accountFailureLimit();
        boolean subnetAnomaly = subnetFailures >= config.subnetFailureLimit();
        boolean captchaAnomaly = captchaFailures >= config.captchaFailureLimit();
        boolean velocityAnomaly = globalRequests >= config.globalFailureThreshold();

        // Edge reputation and trusted-device signals stay inactive until a
        // verified edge or a securely established device claim exists.
        return riskEngine.evaluate(new RiskSignals(
                ipAnomaly, accountAnomaly, subnetAnomaly,
                false, captchaAnomaly, velocityAnomaly, false, false));
    }

    /** Returns true only when no challenge is needed or a server-verified token passed. */
    private boolean challengeSatisfied(HttpServletRequest request, HttpServletResponse response,
                                       String endpoint, String ipHash, String accountKey, RiskDecision decision)
            throws IOException, ServletException {
        boolean strictAdmin = config.isStrictAdminChallenge()
                && "/login".equals(endpoint)
                && "ADMIN".equalsIgnoreCase(request.getParameter("role"));
        if (!decision.isChallengeRequired() && !strictAdmin) {
            return true;
        }

        if (!captchaService.isConfigured()) {
            logAlert("CAPTCHA_UNAVAILABLE action=challenge_required");
            response.setHeader("Retry-After", "60");
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Verification is temporarily unavailable. Please try again later.");
            return false;
        }

        String token = request.getParameter("cf-turnstile-response");
        CaptchaResult result = token == null
                ? CaptchaResult.failure(com.eventsphere.security.CaptchaFailure.MISSING_TOKEN)
                : captchaService.verify(token, config.turnstileAction());

        if (result.success()) {
            request.setAttribute(ATTR_CAPTCHA_PASSED, true);
            return true;
        }

        RateLimitPolicy failures = new RateLimitPolicy("captcha-failures",
                config.captchaFailureLimit(), config.captchaFailureWindowSeconds());
        recordFailureSafely("captcha", endpoint, ipHash, failures);
        logEvent("LOGIN_CHALLENGE_FAILED", endpoint, ipHash, accountKey, decision.score(), result.failure().name());

        String page = jspFor(endpoint);
        if (page == null) {
            response.setHeader("Retry-After", "60");
            response.sendError(STATUS_TOO_MANY_REQUESTS,
                    "Additional verification is required. Please try again shortly.");
            return false;
        }

        logEvent("LOGIN_CHALLENGE_REQUIRED", endpoint, ipHash, accountKey, decision.score(), decision.action().name());
        request.setAttribute("captchaRequired", true);
        request.setAttribute("captchaSiteKey", config.turnstileSiteKey());
        request.setAttribute("captchaAction", config.turnstileAction());
        request.setAttribute("error", "Additional verification is required. Please complete the check and try again.");
        RequestDispatcher dispatcher = request.getRequestDispatcher(page);
        dispatcher.forward(request, response);
        return false;
    }

    private String jspFor(String endpoint) {
        return switch (endpoint) {
            case "/login" -> "/login.jsp";
            case "/register" -> "/register.jsp";
            case "/forgot-password" -> "/forgot-password.jsp";
            case "/reset-password" -> "/reset-password.jsp";
            default -> null;
        };
    }

    private void recordFailureSafely(String dimension, String endpoint, String keyHash, RateLimitPolicy policy) {
        try {
            rateLimitService.recordFailure(dimension, endpoint, keyHash, policy);
        } catch (RuntimeException failure) {
            logAlert("COUNTER_STORE_FAILURE reason=" + failure.getClass().getSimpleName());
        }
    }

    private long safeCount(String dimension, String endpoint, String keyHash) {
        try {
            return rateLimitService.count(dimension, endpoint, keyHash);
        } catch (RuntimeException failure) {
            logAlert("COUNTER_STORE_FAILURE reason=" + failure.getClass().getSimpleName());
            return Long.MAX_VALUE;
        }
    }

    private boolean hasValidStructure(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        long contentLength = request.getContentLengthLong();
        if (contentLength > config.maxBodyBytes()) {
            response.sendError(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, "Request is too large.");
            return false;
        }
        var names = request.getParameterNames();
        while (names.hasMoreElements()) {
            String name = names.nextElement();
            String[] values = request.getParameterValues(name);
            if (values != null) {
                for (String value : values) {
                    if (value != null && value.length() > config.maxParameterLength()) {
                        response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid request.");
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private void logEvent(String eventType, String endpoint, String ipHash,
                          String accountKey, int score, String action) {
        String level = score >= config.veryHighThreshold() ? "VERY_HIGH"
                : score >= config.highThreshold() ? "HIGH"
                : score >= config.moderateThreshold() ? "MODERATE" : "LOW";
        SecurityEventLogger.instance().log(new SecurityEvent(
                eventType, accountKey, ipHash, score, level, action));
    }

    private static String rateLimitEventType(String endpoint) {
        return switch (endpoint) {
            case "/register" -> "REGISTRATION_RATE_LIMITED";
            case "/forgot-password", "/reset-password" -> "PASSWORD_RESET_RATE_LIMITED";
            case "/login" -> "LOGIN_RATE_LIMITED";
            default -> "AUTHENTICATION_TEMPORARILY_RESTRICTED";
        };
    }

    private void logAlert(String message) {
        if (context != null && configurationAlertLogged.compareAndSet(false, true)) {
            context.log("SECURITY_ALERT " + message);
        }
    }

    @Override
    public void destroy() {
        // Resources are owned by SecurityInitializer in later checkpoints.
    }
}
