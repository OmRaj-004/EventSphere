# EventSphere — Authentication Security Configuration

This project is configured for **local development/testing only**: Tomcat 11 + PostgreSQL on the local machine. All settings are environment variables with the `EVENTSPHERE_` prefix, read via `System.getenv` (see `DBUtil`, `AuthSecurityConfig`, `PasswordVerifier`, `MailUtil`).

## 1. Profiles and safe defaults

| Variable | Default | Meaning |
|---|---|---|
| `EVENTSPHERE_APP_PROFILE` | `DEV` | `PROD` enables Secure session cookies and fails closed when mandatory secrets are missing. |
| `EVENTSPHERE_DB_URL` | `jdbc:postgresql://localhost:5432/eventsphere` | PostgreSQL JDBC URL. |
| `EVENTSPHERE_DB_USER` | `postgres` | Database user. |
| `EVENTSPHERE_DB_PASSWORD` | `root` | **Change in PROD.** |

In DEV, missing HMAC/CAPTCHA secrets fall back to documented development values. In PROD, missing mandatory secrets cause authentication endpoints to answer with a generic 503; unprotected authentication never proceeds.

## 2. Rate limiting and risk engine

| Variable | Default | Purpose |
|---|---|---|
| `EVENTSPHERE_AUTH_RATE_LIMIT_ENABLED` | `true` | Master switch for rate counting. |
| `EVENTSPHERE_AUTH_IP_LIMIT` | `10` | Login requests per IP (window below). |
| `EVENTSPHERE_AUTH_IP_LIMIT_WINDOW_SECONDS` | `300` | Login IP window. |
| `EVENTSPHERE_AUTH_REGISTER_IP_LIMIT` | `5` | Registration requests/IP. |
| `EVENTSPHERE_AUTH_FORGOT_IP_LIMIT` | `5` | Forgot-password requests/IP. |
| `EVENTSPHERE_AUTH_RESET_IP_LIMIT` | `5` | Reset requests/IP. |
| `EVENTSPHERE_AUTH_ADMIN_CREATE_IP_LIMIT` | `5` | Admin account-creation requests/IP. |
| `EVENTSPHERE_AUTH_ACCOUNT_FAILURE_LIMIT` | `5` | Failed logins per account identifier. |
| `EVENTSPHERE_AUTH_GLOBAL_FAILURE_THRESHOLD` | `100` | Global authentication requests per window (velocity signal). |
| `EVENTSPHERE_AUTH_RISK_ENGINE_ENABLED` | `true` | Master switch for scoring. |
| `EVENTSPHERE_RISK_WEIGHT_IP_RATE` | `25` | IP anomaly weight. |
| `EVENTSPHERE_RISK_WEIGHT_ACCOUNT_FAILURE` | `25` | Repeated account failures. |
| `EVENTSPHERE_RISK_WEIGHT_SUBNET_FAILURE` | `20` | Subnet failure volume. |
| `EVENTSPHERE_RISK_WEIGHT_EDGE_SIGNAL` | `20` | Verified edge reputation only (extension point). |
| `EVENTSPHERE_RISK_WEIGHT_CAPTCHA_FAILURE` | `30` | Repeated CAPTCHA failures. |
| `EVENTSPHERE_RISK_WEIGHT_TRUSTED_DEVICE` | `-10` | Securely established trusted device only (extension point). |
| `EVENTSPHERE_RISK_MODERATE_THRESHOLD` | `25` | Score → MODERATE. |
| `EVENTSPHERE_RISK_HIGH_THRESHOLD` | `50` | Score → HIGH (challenge). |
| `EVENTSPHERE_RISK_VERY_HIGH_THRESHOLD` | `75` | Score → VERY HIGH. |
| `EVENTSPHERE_RISK_VERY_HIGH_ACTION` | `THROTTLE` | `THROTTLE` or `DENY`. |
| `EVENTSPHERE_RISK_MODERATE_TIGHTEN_FACTOR` | `0.5` | Extra IP limit factor for MODERATE. |
| `EVENTSPHERE_RISK_IP_ANOMALY_RATIO` | `0.8` | Fraction of IP limit that activates the signal. |
| `EVENTSPHERE_TRUSTED_PROXIES` | *(empty)* | Comma-separated trusted proxy IPs/CIDRs. Leave empty for direct access. |
| `EVENTSPHERE_HMAC_SECRET` | DEV constant | Server-side secret for IP/account/token hashing in Redis keys and logs. **Set in PROD.** |

Decision bands: 0–24 LOW (continue), 25–49 MODERATE (monitor + tighter limit), 50–74 HIGH (Turnstile challenge), 75–100 VERY HIGH (throttle/deny, no BCrypt). No permanent account lockouts are created from failed attempts.

## 3. Redis (optional, local only)

| Variable | Default |
|---|---|
| `EVENTSPHERE_REDIS_ENABLED` | `false` |
| `EVENTSPHERE_REDIS_HOST` | `localhost` |
| `EVENTSPHERE_REDIS_PORT` | `6379` |
| `EVENTSPHERE_REDIS_PASSWORD` | *(empty)* |
| `EVENTSPHERE_REDIS_KEY_PREFIX` | `eventsphere:auth` |
| `EVENTSPHERE_REDIS_POOL_MAX_TOTAL` | `16` |
| `EVENTSPHERE_REDIS_POOL_MIN_IDLE` | `2` |
| `EVENTSPHERE_REDIS_CONNECT_TIMEOUT_MS` | `2000` |
| `EVENTSPHERE_REDIS_SOCKET_TIMEOUT_MS` | `2000` |

Bind Redis to `127.0.0.1`, enable `protected-mode`, set a password when reachable by other local users, and **never expose port 6379 publicly**. Counters use atomic Lua INCR + PEXPIRE with TTL. If Redis is unavailable, the app switches once to conservative local limits (half the configured thresholds) and logs `SECURITY_ALERT REDIS_FALLBACK_ENTERED`; Redis is never required for unrelated EventSphere functions.

## 4. Cloudflare Turnstile

| Variable | Default | Notes |
|---|---|---|
| `EVENTSPHERE_TURNSTILE_MODE` | `SUSPICIOUS` | `OFF` (fully offline), `SUSPICIOUS` (challenge on HIGH risk), `STRICT_ADMIN` (also challenges every admin login). |
| `EVENTSPHERE_TURNSTILE_SITE_KEY` | *(empty)* | Public site key, rendered in the JSP. |
| `EVENTSPHERE_TURNSTILE_SECRET_KEY` | *(empty)* | Secret, env only; never in source/JSP/JS/logs. |
| `EVENTSPHERE_TURNSTILE_HOSTNAME` | *(empty)* | Optional comma-separated hostname allow-list. |
| `EVENTSPHERE_TURNSTILE_ACTION` | `auth` | Expected action. |
| `EVENTSPHERE_TURNSTILE_VERIFY_URL` | official Siteverify URL | Override only for local testing. |
| `EVENTSPHERE_TURNSTILE_CONNECT_TIMEOUT_MS` | `2000` | |
| `EVENTSPHERE_TURNSTILE_REQUEST_TIMEOUT_MS` | `5000` | |
| `EVENTSPHERE_TURNSTILE_TOKEN_TTL_SECONDS` | `300` | Replay-protection window. |
| `EVENTSPHERE_AUTH_CAPTCHA_ENABLED` | `true` | Set `false` to force offline mode. |

Create a Turnstile widget at Cloudflare, copy the site key and secret into the environment, and set the hostname allow-list. Tokens are verified server-side; the widget is rendered only when the filter requires it. Verification outages return a generic 503 and never bypass the challenge.

## 5. BCrypt concurrency

| Variable | Default |
|---|---|
| `EVENTSPHERE_AUTH_BCRYPT_THREADS` | `4` |
| `EVENTSPHERE_AUTH_BCRYPT_QUEUE` | `100` |

Cost stays at 12. Excess work is rejected with generic failures rather than consuming Tomcat threads. Passwords longer than 128 characters are rejected before hashing.

## 6. Security event logging

| Variable | Default |
|---|---|
| `EVENTSPHERE_SECURITY_EVENTS_ENABLED` | `true` |
| `EVENTSPHERE_SECURITY_EVENT_QUEUE_SIZE` | `1000` |
| `EVENTSPHERE_SECURITY_EVENT_RETENTION_DAYS` | `90` |

Apply the additive migration once:

```powershell
psql -d eventsphere -f sql/migrations/V1__auth_security_events.sql
```

Rollback: `psql -d eventsphere -f sql/migrations/V1__auth_security_events_down.sql`. The table stores HMAC'd identifier/IP hashes only — never passwords, raw tokens, session IDs, or raw IPs. Writes are asynchronous and bounded; overflow/failures are counted, not silently dropped. Startup purges rows older than the retention window; operators should schedule the same `DELETE` from the migration file periodically.

## 7. Operational logs

Application operational/security events are written through Tomcat logging (`ServletContext.log`, typically `$CATALINA_HOME/logs/catalina.*` on Windows/Linux). Look for `SECURITY_ALERT` and `SECURITY_EVENT` prefixes. Never expose Tomcat Manager or administrative endpoints publicly; keep PostgreSQL port 5432 local.
