package com.eventsphere.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CredentialVersionServiceTest {

    @Test
    void versionsStartAtZeroAndIncreasePerAccount() {
        CredentialVersionService service = CredentialVersionService.instance();
        String account = "test-account-" + System.nanoTime();
        assertEquals(0L, service.current(account));
        assertEquals(1L, service.bump(account));
        assertEquals(1L, service.current(account));
        assertEquals(2L, service.bump(account));
        assertEquals(2L, service.current(account));
    }

    @Test
    void differentAccountsAreIndependent() {
        CredentialVersionService service = CredentialVersionService.instance();
        String a = "account-a-" + System.nanoTime();
        String b = "account-b-" + System.nanoTime();
        service.bump(a);
        assertEquals(1L, service.current(a));
        assertEquals(0L, service.current(b));
    }
}
