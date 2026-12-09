package com.eventsphere.filter;

import com.eventsphere.security.CsrfTokenService;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;

/**
 * Synchronizer-token CSRF protection for authentication and account operations.
 * Safe methods only ensure a token exists so JSP forms can render it.
 */
public class CsrfFilter implements Filter {

    private static final Set<String> PROTECTED_PATHS = Set.of(
            "/login", "/register", "/forgot-password", "/reset-password",
            "/logout", "/admin/admins", "/admin/hosts",
            "/booking", "/bookings", "/bookings/edit",
            "/admin/bookings", "/admin/customers", "/admin/promos", "/admin/feedback",
            "/feedback/delete", "/notifications", "/contact",
            "/customer/favorites", "/venue-blackouts", "/venue-hotspots", "/waitlist", "/profile");

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;
        HttpSession session = httpRequest.getSession();
        CsrfTokenService.ensureToken(session);

        String method = httpRequest.getMethod() == null ? "" : httpRequest.getMethod().toUpperCase(Locale.ROOT);
        boolean safe = method.equals("GET") || method.equals("HEAD") || method.equals("OPTIONS");
        String path = httpRequest.getServletPath() == null ? "" : httpRequest.getServletPath();

        if (!safe && PROTECTED_PATHS.contains(path)) {
            String submitted = httpRequest.getParameter(CsrfTokenService.PARAMETER_NAME);
            if (submitted == null) {
                submitted = httpRequest.getHeader(CsrfTokenService.HEADER_NAME);
            }
            if (!CsrfTokenService.isValid(session, submitted)) {
                httpResponse.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid request.");
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
