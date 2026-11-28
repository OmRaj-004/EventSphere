package com.eventsphere.security;

import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CsrfTokenServiceTest {

    @Test
    void tokenIsGeneratedOnceAndReused() {
        HttpSession session = session();
        String first = CsrfTokenService.ensureToken(session);
        assertNotNull(first);
        assertEquals(64, first.length());
        assertEquals(first, CsrfTokenService.ensureToken(session));
    }

    @Test
    void validTokenIsAcceptedAndInvalidTokensAreRejected() {
        HttpSession session = session();
        String token = CsrfTokenService.ensureToken(session);
        assertTrue(CsrfTokenService.isValid(session, token));
        assertFalse(CsrfTokenService.isValid(session, "wrong-token"));
        assertFalse(CsrfTokenService.isValid(session, null));
        assertFalse(CsrfTokenService.isValid(session, ""));
        assertFalse(CsrfTokenService.isValid(null, token));
    }

    @Test
    void missingSessionTokenIsRejected() {
        assertFalse(CsrfTokenService.isValid(session(), "anything"));
    }

    private static HttpSession session() {
        Map<String, Object> attributes = new HashMap<>();
        return (HttpSession) Proxy.newProxyInstance(CsrfTokenServiceTest.class.getClassLoader(),
                new Class<?>[]{HttpSession.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "getAttribute" -> attributes.get((String) args[0]);
                    case "setAttribute" -> {
                        attributes.put((String) args[0], args[1]);
                        yield null;
                    }
                    default -> method.getReturnType() == boolean.class ? false : null;
                });
    }
}
