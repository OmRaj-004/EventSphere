package com.eventsphere.security;

/** What the request filter should do with an authentication attempt. */
public enum RiskAction {
    CONTINUE,
    MONITOR,
    CHALLENGE,
    THROTTLE,
    DENY
}
