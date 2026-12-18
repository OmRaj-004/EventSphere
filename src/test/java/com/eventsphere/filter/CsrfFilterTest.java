package com.eventsphere.filter;

import com.eventsphere.security.CsrfTokenService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class CsrfFilterTest {

    @Test
    void blocksProtectedVenueAndFeedbackPostsWithoutValidToken() throws Exception {
        CsrfFilter filter = new CsrfFilter();
        for (String path : new String[]{"/admin/venues", "/host/venues", "/feedback", "/booking"}) {
            HttpSession session = sessionProxy();
            CsrfTokenService.ensureToken(session);
            AtomicInteger status = new AtomicInteger(200);
            AtomicBoolean chainCalled = new AtomicBoolean(false);

            HttpServletRequest req = requestProxy("POST", path, session, null, null);
            HttpServletResponse resp = responseProxy(status, new StringBuilder());
            FilterChain chain = (r, s) -> chainCalled.set(true);

            filter.doFilter(req, resp, chain);

            assertEquals(403, status.get(), "Expected 403 for POST " + path + " without token");
            assertFalse(chainCalled.get(), "Filter chain should not run on invalid CSRF for " + path);
        }
    }

    @Test
    void allowsProtectedPostWithValidToken() throws Exception {
        CsrfFilter filter = new CsrfFilter();
        HttpSession session = sessionProxy();
        String token = CsrfTokenService.ensureToken(session);
        AtomicInteger status = new AtomicInteger(200);
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpServletRequest req = requestProxy("POST", "/admin/venues", session, token, null);
        HttpServletResponse resp = responseProxy(status, new StringBuilder());

        filter.doFilter(req, resp, (r, s) -> chainCalled.set(true));

        assertEquals(200, status.get());
        assertTrue(chainCalled.get());
    }

    @Test
    void doesNotCreateSessionForStaticAssets() throws Exception {
        CsrfFilter filter = new CsrfFilter();
        AtomicBoolean sessionCreated = new AtomicBoolean(false);
        AtomicBoolean chainCalled = new AtomicBoolean(false);

        HttpServletRequest req = (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getServletPath" -> "/css/style.css";
                    case "getMethod" -> "GET";
                    case "getSession" -> {
                        sessionCreated.set(true);
                        yield null;
                    }
                    default -> null;
                });
        HttpServletResponse resp = responseProxy(new AtomicInteger(200), new StringBuilder());

        filter.doFilter(req, resp, (r, s) -> chainCalled.set(true));

        assertTrue(chainCalled.get());
        assertFalse(sessionCreated.get(), "Static assets must not trigger session creation");
    }

    private static HttpSession sessionProxy() {
        Map<String, Object> attrs = new HashMap<>();
        return (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getAttribute" -> attrs.get(args[0]);
                    case "setAttribute" -> {
                        attrs.put((String) args[0], args[1]);
                        yield null;
                    }
                    default -> null;
                });
    }

    private static HttpServletRequest requestProxy(String httpMethod, String path, HttpSession session,
                                                     String paramToken, String headerToken) {
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getMethod" -> httpMethod;
                    case "getServletPath" -> path;
                    case "getSession" -> session;
                    case "getParameter" -> CsrfTokenService.PARAMETER_NAME.equals(args[0]) ? paramToken : null;
                    case "getHeader" -> CsrfTokenService.HEADER_NAME.equals(args[0]) ? headerToken : null;
                    default -> null;
                });
    }

    private static HttpServletResponse responseProxy(AtomicInteger status, StringBuilder redirect) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "sendError" -> {
                        status.set((Integer) args[0]);
                        yield null;
                    }
                    case "sendRedirect" -> {
                        redirect.append((String) args[0]);
                        yield null;
                    }
                    default -> null;
                });
    }
}
