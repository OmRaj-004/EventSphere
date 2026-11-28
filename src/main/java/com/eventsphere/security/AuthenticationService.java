package com.eventsphere.security;

import com.eventsphere.dao.UserDAO;
import com.eventsphere.model.User;

import java.util.Locale;

/**
 * Small seam between servlets and authentication primitives.
 *
 * Looks up the account, verifies BCrypt only after risk checks have passed in
 * the filter, and always returns a generic failure for unknown users, bad
 * passwords, invalid input or verifier overload.
 */
public final class AuthenticationService {

    public static final int MAX_EMAIL_LENGTH = 254;

    public record Result(boolean success, User user) {
        public static Result failure() {
            return new Result(false, null);
        }

        public static Result success(User user) {
            return new Result(true, user);
        }
    }

    private final UserDAO userDAO;
    private final PasswordVerifier verifier;

    public AuthenticationService(UserDAO userDAO, PasswordVerifier verifier) {
        this.userDAO = userDAO;
        this.verifier = verifier;
    }

    public Result authenticate(String email, String role, String password) {
        if (email == null || email.isBlank() || email.length() > MAX_EMAIL_LENGTH
                || role == null || role.isBlank()
                || password == null || password.isEmpty()
                || password.length() > PasswordVerifier.MAX_PASSWORD_LENGTH) {
            return Result.failure();
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String normalizedRole = role.trim().toUpperCase(Locale.ROOT);
        User user = userDAO.getUserByEmailAndRole(normalizedEmail, normalizedRole);

        boolean verified = user == null
                ? verifier.verifyAgainstDummy(password)
                : verifier.verify(password, user.getPasswordHash());

        return verified ? Result.success(user) : Result.failure();
    }
}
