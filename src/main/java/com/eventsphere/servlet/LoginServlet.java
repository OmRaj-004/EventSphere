package com.eventsphere.servlet;

import com.eventsphere.dao.LoginTokenDAO;
import com.eventsphere.dao.UserDAO;
import com.eventsphere.model.User;
import com.eventsphere.security.AuthenticationService;
import com.eventsphere.security.AuthSecurityConfig;
import com.eventsphere.security.CredentialVersionService;
import com.eventsphere.security.IdentifierNormalizer;
import com.eventsphere.security.PasswordVerifier;
import com.eventsphere.security.RiskDecision;
import com.eventsphere.security.SecurityEvent;
import com.eventsphere.security.SecurityEventLogger;
import com.eventsphere.filter.AuthSecurityFilter;
import com.eventsphere.util.TokenUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDateTime;

// EventSphere project (TYBCA) - handles user login.
// doGet shows the login page (three forms: admin/customer/host).
// doPost checks email + BCrypt password in the selected role's
// table, creates the HttpSession, and redirects each role to its
// own dashboard. Optional "remember me" stores a login cookie.
@WebServlet("/login")
public class LoginServlet extends HttpServlet {
    private final AuthenticationService authenticationService =
            new AuthenticationService(new UserDAO(), PasswordVerifier.shared());
    private final IdentifierNormalizer identifierNormalizer =
            new IdentifierNormalizer(AuthSecurityConfig.instance().hmacSecret());
    
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }
    
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        
        String email = request.getParameter("email");
        String password = request.getParameter("password");
        String requestedRole = normalizeRole(request.getParameter("role"));
        
        if (email == null || email.isEmpty() || password == null || password.isEmpty()) {
            request.setAttribute("error", "Email and password are required.");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }
        
        // Risk and rate checks already ran in AuthSecurityFilter. Verification
        // happens through a bounded executor with a dummy hash for unknown users.
        AuthenticationService.Result result = authenticationService.authenticate(email, requestedRole, password);
        if (!result.success()) {
            logAuthEvent("LOGIN_FAILURE", request, "AUTHENTICATE");
            request.setAttribute("error", "Invalid email or password.");
            request.getRequestDispatcher("/login.jsp").forward(request, response);
            return;
        }
        User user = result.user();
        logAuthEvent("LOGIN_SUCCESS", request, "AUTHENTICATE");

        // Login OK - create the session and remember who/which role.
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.setAttribute("user", user);
        session.setAttribute("userId", user.getId());
        session.setAttribute("userEmail", user.getEmail());
        session.setAttribute("userName", user.getFullName());
        session.setAttribute("userRole", user.getRole());
        session.setAttribute(CredentialVersionService.SESSION_ATTRIBUTE,
                CredentialVersionService.instance().current(identifierNormalizer.accountKey(
                        user.getEmail(), user.getRole())));

        if (request.getParameter("rememberMe") != null) {
            issueRememberMeCookie(request, response, user);
        }

        if (user.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/admin/dashboard.jsp");
        } else if (user.isHost()) {
            response.sendRedirect(request.getContextPath() + "/host/dashboard.jsp");
        } else {
            response.sendRedirect(request.getContextPath() + "/customer/dashboard.jsp");
        }
    }

    public static void issueRememberMeCookie(HttpServletRequest request, HttpServletResponse response, User user) {
        String rawToken = TokenUtil.randomToken();
        LocalDateTime expires = LocalDateTime.now().plusDays(30);
        if (new LoginTokenDAO().create(user.getId(), user.getRole(), TokenUtil.sha256(rawToken), expires)) {
            Cookie cookie = new Cookie("remember_me", user.getRole() + ":" + rawToken);
            cookie.setHttpOnly(true);
            cookie.setSecure(AuthSecurityConfig.instance().profile() == AuthSecurityConfig.Profile.PROD
                    || "https".equalsIgnoreCase(request.getScheme()));
            cookie.setPath(request.getContextPath().isEmpty() ? "/" : request.getContextPath());
            cookie.setMaxAge(30 * 24 * 60 * 60);
            response.addCookie(cookie);
        }
    }

    private void logAuthEvent(String eventType, HttpServletRequest request, String action) {
        String ipHash = (String) request.getAttribute(AuthSecurityFilter.ATTR_IP_HASH);
        String accountKey = (String) request.getAttribute(AuthSecurityFilter.ATTR_ACCOUNT_KEY);
        int score = 0;
        String level = "LOW";
        Object raw = request.getAttribute(AuthSecurityFilter.ATTR_RISK_DECISION);
        if (raw instanceof RiskDecision decision) {
            score = decision.score();
            level = decision.level().name();
        }
        SecurityEventLogger.instance().log(new SecurityEvent(
                eventType, accountKey, ipHash, score, level, action));
    }

    private String normalizeRole(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }
        String normalized = role.trim().toUpperCase();
        if ("ADMIN".equals(normalized) || "CUSTOMER".equals(normalized) || "HOST".equals(normalized)) {
            return normalized;
        }
        return null;
    }
}
