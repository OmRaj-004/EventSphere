package com.eventsphere.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;

/** Shared session validity checks used by the role filters. */
public final class SessionSecurity {

    private SessionSecurity() {
    }

    public static boolean credentialStillValid(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            return false;
        }
        Object expected = session.getAttribute(CredentialVersionService.SESSION_ATTRIBUTE);
        if (!(expected instanceof Number version)) {
            return false;
        }
        String email = String.valueOf(session.getAttribute("userEmail"));
        String role = String.valueOf(session.getAttribute("userRole"));
        String accountKey = new IdentifierNormalizer(AuthSecurityConfig.instance().hmacSecret())
                .accountKey(email, role);
        return version.longValue() == CredentialVersionService.instance().current(accountKey);
    }

    public static void reject(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        response.sendRedirect(request.getContextPath() + "/login");
    }
}
