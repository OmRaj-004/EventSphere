package com.eventsphere.security;

/** Outcome of a server-side challenge verification. */
public record CaptchaResult(boolean success, CaptchaFailure failure) {

    public static CaptchaResult passed() {
        return new CaptchaResult(true, CaptchaFailure.NONE);
    }

    public static CaptchaResult failure(CaptchaFailure reason) {
        return new CaptchaResult(false, reason);
    }
}
