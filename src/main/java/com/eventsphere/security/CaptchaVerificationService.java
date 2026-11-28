package com.eventsphere.security;

/** Server-side challenge verification. No client-provided success flag is accepted. */
public interface CaptchaVerificationService {

    boolean isConfigured();

    /** @param expectedAction expected Turnstile action, or blank to skip the action check */
    CaptchaResult verify(String token, String expectedAction);
}
