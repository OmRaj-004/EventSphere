package com.eventsphere.security;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordVerifierTest {

    private static PasswordVerifier verifier;

    @BeforeAll
    static void setUp() {
        verifier = new PasswordVerifier(2, 4);
    }

    @Test
    void verifiesMatchingPassword() {
        String hash = verifier.hash("correct horse battery staple");
        assertNotNull(hash);
        assertTrue(verifier.verify("correct horse battery staple", hash));
        assertFalse(verifier.verify("wrong password", hash));
    }

    @Test
    void dummyVerificationIsSafeForUnknownAccounts() {
        assertFalse(verifier.verifyAgainstDummy("some-password"));
    }

    @Test
    void oversizedAndNullInputsFailClosed() {
        String hash = verifier.hash("short");
        assertFalse(verifier.verify("x".repeat(PasswordVerifier.MAX_PASSWORD_LENGTH + 1), hash));
        assertFalse(verifier.verify(null, hash));
        assertFalse(verifier.verify("short", null));
        assertNull(verifier.hash(null));
        assertNull(verifier.hash("x".repeat(PasswordVerifier.MAX_PASSWORD_LENGTH + 1)));
    }

    @Test
    void hashesUseExistingBcryptCostTwelveWithoutChangingCost() {
        String hash = verifier.hash("password123");
        assertNotNull(hash);
        assertTrue(hash.startsWith("$2a$12$") || hash.startsWith("$2b$12$"));
    }
}
