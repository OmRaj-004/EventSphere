package com.eventsphere.security;

/** Internal reason codes; never shown verbatim to visitors. */
public enum CaptchaFailure {
    NONE,
    MISSING_TOKEN,
    INVALID_TOKEN,
    WRONG_HOSTNAME,
    WRONG_ACTION,
    REUSED_TOKEN,
    UNAVAILABLE
}
