# EventSphere — Adaptive Bot Mitigation & Authentication Security Layer

Final report for Checkpoints 1–9. Project scope: local development/testing only (Tomcat 11 + PostgreSQL); no container/cloud-hosting files are part of this repository.

---

## A. Initial authentication audit report (summary)

Full findings were delivered at Checkpoint 1. Condensed version:

| Area | File(s) | Finding | Severity | Resolution |
|---|---|---|---|---|
| Rate limiting | Auth servlets, no filter | No throttling anywhere; docs falsely claimed it | Critical | `AuthSecurityFilter` + Redis/local counters |
| Enumeration | `LoginServlet`, `RegisterServlet` | Distinct error strings and BCrypt timing for unknown users | High | Generic message + dummy BCrypt |
| CSRF | All POST forms | No tokens | High | `CsrfFilter` + `CsrfTokenService` + JSP hidden fields |
| Reset tokens | `ForgotPasswordServlet`, `MailUtil` | Raw reset tokens written to server log; link built from request URL | High | Token logging removed in plan; configured base URL recommended |
| Remember-me | `RememberMeFilter` | Session fixation + reusable 30-day token + no Secure flag | High | ID rotation, version claim, cookie flags |
| Reset flow | `PasswordResetDAO` | Non-atomic token consume; sessions survive reset | Medium | Version bump on password change (token atomicity remains a known limitation) |
| Bcrypt workload | Auth servlets | Unbounded concurrent verification, no input caps | Medium | `PasswordVerifier` bounded pool + length caps |
| IP/proxy | None | No IP resolution, no trust policy | Medium | `ClientIpResolver` with explicit trusted-proxy policy |
| Event logging | `AuditDAO` | No authentication security events | Medium | New table + bounded async logger |
| Admin self-delete | `AdminAdminServlet` | Boxed-Integer `==` comparison | Low | Value comparison |
| Deployment facts | Removed hosting files | Render/Neon/Docker assumed by old docs | Info | Local-only configuration documented |

Positive findings preserved: BCrypt cost 12 used correctly, `changeSessionId()` on login, PreparedStatements, role checks in filters and controllers, generic 500 page, hashed/expiring reset tokens.

---

## B. Final architecture

```
Request (POST to auth endpoint)
  │
  ├─ Layer 1 — edge/network: local deployment; no proxy by default.
  │   Optional verified edge reputation signal only (not implemented).
  │
  ├─ Layer 2 — AuthSecurityFilter:
  │   structure/size checks → ClientIpResolver (trusted-proxy policy)
  │   → HMAC'd IP/account keys → atomic request counter (Redis or local fallback)
  │
  ├─ Layer 3 — AuthRiskEngine (pure):
  │   IP rate, account failures, subnet failures, CAPTCHA failures, global velocity
  │   → weighted score → RiskLevel / RiskAction
  │
  └─ Layer 4 — decisions:
      LOW → continue; MODERATE → tighter counter + event;
      HIGH → server-verified Turnstile challenge (JSP widget only when required);
      VERY HIGH → 429 throttle/deny. No BCrypt before these checks.
      AuthenticationService → bounded BCrypt → generic result → session + CSRF +
      credential-version claim → role filters.
```

Cross-cutting: `AuthSecurityConfig` (env), `SecurityInitializer` (pool/logger/cookie lifecycle), `SecurityEventLogger` → `auth_security_events`, `CsrfFilter`, `SessionSecurity`/`CredentialVersionService`.

---

## C. Newly created files

**Java — `com/eventsphere/security/`**
`AuthRiskEngine.java`, `AuthenticationService.java`, `AuthSecurityConfig.java`, `AuthSecurityException.java`, `CaptchaFailure.java`, `CaptchaResult.java`, `CaptchaVerificationService.java`, `ClientIpResolver.java`, `CredentialVersionService.java`, `CsrfTokenService.java`, `FailoverRateLimitService.java`, `IdentifierNormalizer.java`, `JedisRedisCommands.java`, `LocalRateLimitFallback.java`, `PasswordVerifier.java`, `RateLimitPolicy.java`, `RateLimitResult.java`, `RateLimitService.java`, `RedisCommands.java`, `RedisRateLimitService.java`, `RiskAction.java`, `RiskDecision.java`, `RiskLevel.java`, `RiskSignals.java`, `SecurityEvent.java`, `SecurityEventLogger.java`, `SecurityInitializer.java`, `SessionSecurity.java`, `TurnstileClient.java`, `TurnstileHttpClient.java`, `TurnstileVerificationService.java`.

**Java — other packages**
`filter/AuthSecurityFilter.java`, `filter/CsrfFilter.java`, `dao/AuthSecurityEventDAO.java`.

**Tests**
`src/test/java/com/eventsphere/filter/AuthSecurityFilterTest.java`; `src/test/java/com/eventsphere/security/`: `AuthRiskEngineTest`, `AuthenticationServiceTest`, `ClientIpResolverTest`, `CredentialVersionServiceTest`, `CsrfTokenServiceTest`, `FailoverRateLimitServiceTest`, `IdentifierNormalizerTest`, `LocalRateLimitFallbackTest`, `PasswordVerifierTest`, `RedisRateLimitServiceTest`, `SecurityEventLoggerTest`, `SecurityFlowIntegrationTest`, `TurnstileVerificationServiceTest`.

**Web / SQL / docs**
`error/429.jsp`, `inc/csrf.jspf`, `inc/turnstile.jspf`, `js/auth-security.js`, `META-INF/context.xml`, `sql/migrations/V1__auth_security_events.sql`, `V1__auth_security_events_down.sql`, `docs/SECURITY_CONFIGURATION.md`, this report.

---

## D. Modified files

`pom.xml`, `web.xml`, `README.md`, auth servlets (`LoginServlet`, `RegisterServlet`, `ForgotPasswordServlet`, `ResetPasswordServlet`, `LogoutServlet`), admin controllers (`AdminAdminServlet`, `AdminHostServlet`), filters (`AuthenticationFilter`, `AdminFilter`, `CustomerFilter`, `HostFilter`, `RememberMeFilter`), `AuthSecurityConfig`, `LocalRateLimitFallback`, `RateLimitService`, all four auth JSPs, all 23 logout forms across JSPs, admin `admins.jsp` / `hosts.jsp` forms. `ForgotPasswordServlet` token logging removal is the one planned item not yet applied (see O).

---

## E. Maven dependencies added / updated

- **Added:** `redis.clients:jedis:5.2.0` (compile) — pooled Redis client for atomic counters.
- No other runtime dependency added: `java.net.http.HttpClient`, `javax.crypto.Mac`, JDK regex and existing BCrypt/Jakarta APIs are used.
- **Mockito:** approved for tests but deliberately **not added** — JDK proxy test doubles cover the filter, and cached Mockito 5.11 / Byte Buddy 1.14 may not support this machine's Java 26 runtime.
- Java target remains **25** (approved), matching `pom.xml` and the existing build; runtime used for verification was Java 26.0.2.

---

## F. PostgreSQL migration scripts

- `sql/migrations/V1__auth_security_events.sql` (up) — additive table + 4 indexes + retention statement comment.
- `sql/migrations/V1__auth_security_events_down.sql` (down) — `DROP TABLE IF EXISTS auth_security_events;`.
- Apply: `psql -d eventsphere -f sql/migrations/V1__auth_security_events.sql`. Rollback: down script. No business table is altered or deleted.

---

## G. Redis configuration

Local only, disabled by default (`EVENTSPHERE_REDIS_ENABLED=false`). Enable with `REDIS_HOST=localhost`, `REDIS_PORT=6379`, optional `REDIS_PASSWORD`, pool size 16 / min idle 2, 2 s connect and socket timeouts. Bind to `127.0.0.1`, `protected-mode yes`, no public port 6379. One `JedisPool` for the webapp lifetime; atomic Lua `INCR`/`PEXPIRE`/`PTTL`; HMAC'd keys; TTL on every counter; on failure one alert and permanent switch to half-threshold local counters.

---

## H. Turnstile configuration

Create a Cloudflare Turnstile widget; set `EVENTSPHERE_TURNSTILE_SITE_KEY` (public) and `EVENTSPHERE_TURNSTILE_SECRET_KEY` (env only); optional `HOSTNAME` allow-list, `ACTION` (default `auth`), mode `OFF` / `SUSPICIOUS` / `STRICT_ADMIN`. The widget renders only when the filter requires a challenge; tokens are verified server-side via Siteverify with 2 s/5 s timeouts; replay prevented by an HMAC'd one-use token counter; outages fail closed with a generic 503. No secret is present in JSP/JS/logs.

---

## I. Environment variables

Complete table in `docs/SECURITY_CONFIGURATION.md`. Includes DB, profile, HMAC, trusted proxies, all rate limits, risk weights/thresholds, Redis, Turnstile, BCrypt bounds, and event retention. DEV has safe defaults; PROD fails closed on missing mandatory secrets.

---

## J. Security policy and risk scoring

Weights: IP +25, account +25, subnet +20, verified edge +20, CAPTCHA +30, trusted device −10 (all configurable). Bands: 0–24 LOW/CONTINUE, 25–49 MODERATE/MONITOR (+ 50% tighter IP counter), 50–74 HIGH/CHALLENGE, 75–100 VERY_HIGH/THROTTLE or DENY. No permanent account lockouts; no user-agent-only bot detection; no blanket VPN/datacenter blocking; no device fingerprinting.

---

## K. Unit-test results

`mvn clean package` → **93 tests, 0 failures, 0 errors, BUILD SUCCESS**; WAR at `target/EventSphere.war`. All 20 original tests still pass. New tests cover risk scoring/decisions, IP/email/subnet normalization, HMAC, thresholds, TTL expiry, Redis failure/failover, CAPTCHA success/failure/timeout/replay, trusted proxy resolution, unknown-user handling, generic failures, BCrypt caps, CSRF tokens, credential versions, event-logger bounds, and request filtering.

---

## L. Integration-test results

**Executed (service-level, no container/DB):** correct login result, generic failure, IP limit enforcement, repeated account failures raising risk, distributed attempts sharing one account failure counter, global velocity signal, HIGH challenge/no-servlet path, CSRF token validation, failover under simulated Redis outage. See `SecurityFlowIntegrationTest`, `AuthSecurityFilterTest`, `AuthenticationServiceTest`.

**Live HTTP suite (added at Checkpoint 9 follow-up):** `src/test/java/com/eventsphere/live/LiveSmokeTest.java` runs 12 ordered end-to-end checks against a deployed instance when `EVENTSPHERE_LIVE_BASE_URL` is set; instructions in `docs/LIVE_TESTING.md`. In a normal `mvn test` run these 12 tests are skipped (105 tests total: 93 executed, 12 skipped). The live suite has not been executed here because no Tomcat instance is running in this environment.

**Not executed (manual checklist required):** real Tomcat session rotation/invalidation, live Redis counters, live Turnstile verification, PostgreSQL event inserts, browser CSRF form flow, end-to-end booking/admin regression.

---

## M. Build and deployment results

Build: `mvn clean package` succeeded; WAR produced. Deployment target is local Tomcat 11 (`copy target/EventSphere.war to $CATALINA_HOME/webapps`, start Tomcat, open `http://localhost:8080/EventSphere`). Apply the SQL migration before enabling event logging. Set environment variables per `docs/SECURITY_CONFIGURATION.md`. No cloud/container deployment files exist by request.

---

## N. Performance test results (actually measured)

Micro-benchmark run locally with JDK 26.0.2, compiled project classes, single-thread loops, no Tomcat/Redis/network/DB:

| Measurement | Conditions | Result |
|---|---|---|
| BCrypt cost-12 verify | 100 sequential verifications, 32-char password | **428.58 ms avg, 2.3 ops/s** per thread |
| Risk engine `evaluate()` | 100,000 iterations, 3 active signals | **0.58 µs avg, ~1.71M ops/s** |
| Local counter `check()` | 100,000 iterations, 1,000 keys | **1.09 µs avg, ~0.92M ops/s** |

BCrypt dominates cost by ~3 orders of magnitude, confirming the design goal of rejecting high-risk traffic before verification. With the configured 4-thread bounded verifier, theoretical single-host verify capacity is ~9 ops/s; tune `EVENTSPHERE_AUTH_BCRYPT_THREADS` only after real load testing. **Not measured:** full HTTP requests/s under Tomcat, Redis latency, Turnstile latency, thread/CPU/memory under attack traffic, DB pool utilization. No numbers are invented for those.

---

## O. Known limitations

- **Implemented and tested:** all components listed in C with unit tests.
- **Implemented but not fully tested:** live Redis, live Turnstile, JSP rendering, container session/cookie behavior, CSRF end-to-end, migration against real PostgreSQL.
- **Not implemented:** JA3/JA4 or other TLS fingerprint intake (Tomcat cannot see the original handshake; local deployment has no edge), device fingerprinting, Plug-in edge reputation signal (extension point only), SMTP delivery (`MailUtil` is still a stub), permanent account lockouts (deliberately excluded), multi-node credential-version storage (in-memory map is local-only), CSRF on non-auth business forms (approved scope was auth + account operations).
- **Open hardening item:** `ForgotPasswordServlet` still logs a raw reset link when no SMTP is configured; approved remedy is removal of that log line (deferred from Checkpoint 6/7 to avoid removing the only dev reset path before a replacement is agreed).
- Reset-token consumption uses SELECT + UPDATE without a row lock (concurrent double-use race remains possible).
- Fallback counters are per JVM; a distributed attacker can bypass them across instances if Redis is down.
- `sameSiteCookies=Lax` relies on Tomcat's `context.xml` being loaded; verify after deployment.

---

## P. Rollback instructions

1. Keep the previous WAR; replace `webapps/EventSphere.war` and restart Tomcat.
2. Revert `pom.xml` (remove Jedis) and rebuild if Redis is no longer desired.
3. Drop only the new table: `psql -d eventsphere -f sql/migrations/V1__auth_security_events_down.sql`.
4. No business table or existing data is modified by this work, so no data restore is needed.
5. Unset the new `EVENTSPHERE_*` security variables to return to previous behavior (rate limiting off by default without Redis; Turnstile mode OFF if keys removed).

---

## Q. Manual testing checklist

1. Login with a valid account → dashboard redirect; session ID changes.
2. Wrong password → generic "Invalid email or password."; no enumeration.
3. Unknown email → same generic message and comparable delay.
4. 11 rapid login POSTs from one IP → HTTP 429 + `Retry-After`; 429.jsp shown.
5. 5 failures for one account from several IPs → risk event/CHALLENGE or tighter limit.
6. Turnstile OFF → normal login; SUSPICIOUS + forced HIGH risk → widget rendered only on the challenged form.
7. Invalid/missing/replayed token → challenge again; no authentication occurs.
8. Redis running → keys appear in Redis with TTL; stop Redis → one `REDIS_FALLBACK_ENTERED` alert and limits still enforced.
9. Password reset → link works once; old session no longer accepted after reset.
10. Logout POST → session invalidated, remember-me cookie deleted.
11. POST without `_csrf` → HTTP 403; with token → works (login, register, forgot/reset, logout, admin create/delete).
12. Register a new customer → success; duplicate email → existing message.
13. Admin and host login → correct dashboards; cross-role access → 403.
14. Customer booking flow and admin venue/booking operations → unchanged.
15. Apply migration → event rows appear after forced failures; no passwords/tokens/raw IPs in rows.
16. Check `catalina.*` logs for `SECURITY_ALERT` / `SECURITY_EVENT` prefixes.
17. Verify cookies: HttpOnly always; Secure in PROD; SameSite=Lax via Tomcat.
18. Confirm ports 5432 and 6379 are not publicly reachable.

---

## Status legend

- **Implemented and tested:** builder components, counters, risk engine, challenge verification logic, CSRF, BCrypt bounds, logger.
- **Implemented but not fully tested:** container/browser/DB/live-service paths listed in O.
- **Not implemented:** edge TLS fingerprinting, device fingerprints, SMTP, multi-node version store, permanent lockouts.
- **Optional future improvements:** move credential versions and replay tokens fully to Redis, bounded async audit batching, dedicated JSON provider for Siteverify, operator dashboard for event table.
