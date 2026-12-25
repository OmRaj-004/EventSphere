package com.eventsphere.filter;

import com.eventsphere.dao.LoginTokenDAO;
import com.eventsphere.model.User;
import com.eventsphere.security.AuthSecurityConfig;
import com.eventsphere.security.CredentialVersionService;
import com.eventsphere.security.IdentifierNormalizer;
import com.eventsphere.util.TokenUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDateTime;

// EventSphere project (TYBCA) - implements "remember me".
// If there is no logged-in session but the browser sent a valid
// remember_me cookie, the matching login_tokens row is rotated
// and the session is rebuilt, so the user stays logged in for
// 30 days. The static restore() helper is also called by the
// role filters, because filter execution order is not guaranteed.
@WebFilter(urlPatterns = "/*")
public class RememberMeFilter implements Filter {
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        restore((HttpServletRequest) request, (HttpServletResponse) response);
        chain.doFilter(request, response);
    }

    public static void restore(HttpServletRequest httpRequest) {
        restore(httpRequest, null);
    }

    public static void restore(HttpServletRequest httpRequest, HttpServletResponse httpResponse) {
        HttpSession session = httpRequest.getSession(false);
        if ((session == null || session.getAttribute("user") == null) && httpRequest.getCookies() != null) {
            for (Cookie cookie : httpRequest.getCookies()) {
                if ("remember_me".equals(cookie.getName()) && cookie.getValue() != null && cookie.getValue().contains(":")) {
                    String rawToken = cookie.getValue().substring(cookie.getValue().indexOf(':') + 1);
                    String oldHash = TokenUtil.sha256(rawToken);
                    LoginTokenDAO dao = new LoginTokenDAO();
                    String nextRawToken = null;
                    LoginTokenDAO.RememberedLogin login;
                    if (httpResponse != null) {
                        nextRawToken = TokenUtil.randomToken();
                        login = dao.rotateAndConsume(oldHash, TokenUtil.sha256(nextRawToken), LocalDateTime.now().plusDays(30));
                    } else {
                        login = dao.consume(oldHash);
                    }
                    if (login != null) {
                        HttpSession fresh = httpRequest.getSession(true);
                        httpRequest.changeSessionId();
                        User user = login.user;
                        fresh.setAttribute("user", user);
                        fresh.setAttribute("userId", user.getId());
                        fresh.setAttribute("userEmail", user.getEmail());
                        fresh.setAttribute("userName", user.getFullName());
                        fresh.setAttribute("userRole", user.getRole());
                        fresh.setAttribute(CredentialVersionService.SESSION_ATTRIBUTE,
                                CredentialVersionService.instance().current(
                                        new IdentifierNormalizer(AuthSecurityConfig.instance().hmacSecret())
                                                .accountKey(user.getEmail(), user.getRole())));
                        if (httpResponse != null && nextRawToken != null) {
                            Cookie rotated = new Cookie("remember_me", user.getRole() + ":" + nextRawToken);
                            rotated.setHttpOnly(true);
                            rotated.setSecure(AuthSecurityConfig.instance().profile() == AuthSecurityConfig.Profile.PROD
                                    || "https".equalsIgnoreCase(httpRequest.getScheme()));
                            rotated.setPath(httpRequest.getContextPath().isEmpty() ? "/" : httpRequest.getContextPath());
                            rotated.setMaxAge(30 * 24 * 60 * 60);
                            httpResponse.addCookie(rotated);
                        }
                    }
                    break;
                }
            }
        }
    }
}
