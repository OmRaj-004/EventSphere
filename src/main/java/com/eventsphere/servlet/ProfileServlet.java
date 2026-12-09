package com.eventsphere.servlet;

import com.eventsphere.dao.UserDAO;
import com.eventsphere.model.User;
import com.eventsphere.security.AuthSecurityConfig;
import com.eventsphere.security.CredentialVersionService;
import com.eventsphere.security.IdentifierNormalizer;
import com.eventsphere.security.PasswordVerifier;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Self-service profile update and password change for all authenticated roles.
 */
@WebServlet("/profile")
public class ProfileServlet extends HttpServlet {
    private final UserDAO userDAO = new UserDAO();
    private final IdentifierNormalizer normalizer =
            new IdentifierNormalizer(AuthSecurityConfig.instance().hmacSecret());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session == null || session.getAttribute("user") == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.getRequestDispatcher("/profile.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (session == null || user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }

        String action = request.getParameter("action");
        if ("password".equals(action)) {
            String current = request.getParameter("currentPassword");
            String next = request.getParameter("newPassword");
            String confirm = request.getParameter("confirmPassword");
            User fresh = userDAO.getUserByEmailAndRole(user.getEmail(), user.getRole());
            if (fresh == null || current == null || !PasswordVerifier.shared().verify(current, fresh.getPasswordHash())) {
                request.setAttribute("error", "Current password is incorrect.");
            } else if (next == null || next.length() < 6 || next.length() > PasswordVerifier.MAX_PASSWORD_LENGTH || !next.equals(confirm)) {
                request.setAttribute("error", "New password must be at least 6 characters and match confirmation.");
            } else {
                String hash = PasswordVerifier.shared().hash(next);
                if (hash != null && userDAO.updatePasswordForRole(user.getEmail(), user.getRole(), hash)) {
                    String key = normalizer.accountKey(user.getEmail(), user.getRole());
                    long version = CredentialVersionService.instance().bump(key);
                    session.setAttribute(CredentialVersionService.SESSION_ATTRIBUTE, version);
                    request.setAttribute("success", "Password changed successfully.");
                } else {
                    request.setAttribute("error", "Could not update password.");
                }
            }
        } else {
            String fullName = request.getParameter("fullName");
            if (fullName == null || fullName.trim().length() < 2 || fullName.trim().length() > 100) {
                request.setAttribute("error", "Full name must be between 2 and 100 characters.");
            } else if (userDAO.updateFullNameForRole(user.getId(), user.getRole(), fullName.trim())) {
                user.setFullName(fullName.trim());
                session.setAttribute("user", user);
                session.setAttribute("userName", user.getFullName());
                request.setAttribute("success", "Profile updated.");
            } else {
                request.setAttribute("error", "Could not update profile.");
            }
        }
        request.getRequestDispatcher("/profile.jsp").forward(request, response);
    }
}
