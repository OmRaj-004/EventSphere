package com.eventsphere.security;

import com.eventsphere.dao.UserDAO;
import com.eventsphere.model.User;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationServiceTest {

    private static PasswordVerifier verifier;
    private static String hash;

    @BeforeAll
    static void setUp() {
        verifier = new PasswordVerifier(2, 4);
        hash = verifier.hash("Correct@123");
    }

    @Test
    void knownUserWithCorrectPasswordSucceedsAndEmailIsNormalized() {
        CapturingUserDAO dao = new CapturingUserDAO();
        AuthenticationService service = new AuthenticationService(dao, verifier);

        AuthenticationService.Result result = service.authenticate("  User@Example.COM ", "customer", "Correct@123");
        assertTrue(result.success());
        assertNotNull(result.user());
        assertEquals("user@example.com", dao.lastEmail);
        assertEquals("CUSTOMER", dao.lastRole);
    }

    @Test
    void wrongPasswordAndUnknownUserReturnGenericFailure() {
        CapturingUserDAO dao = new CapturingUserDAO();
        AuthenticationService service = new AuthenticationService(dao, verifier);
        assertFalse(service.authenticate("user@example.com", "CUSTOMER", "WrongPassword").success());
        assertFalse(service.authenticate("nobody@example.com", "CUSTOMER", "Correct@123").success());
        assertEquals(2, dao.calls);
    }

    @Test
    void invalidInputNeverReachesTheDatabase() {
        CapturingUserDAO dao = new CapturingUserDAO();
        AuthenticationService service = new AuthenticationService(dao, verifier);
        assertFalse(service.authenticate(null, "CUSTOMER", "Correct@123").success());
        assertFalse(service.authenticate("a".repeat(500), "CUSTOMER", "Correct@123").success());
        assertFalse(service.authenticate("user@example.com", "CUSTOMER", null).success());
        assertEquals(0, dao.calls);
    }

    private static final class CapturingUserDAO extends UserDAO {
        private String lastEmail;
        private String lastRole;
        private int calls;

        @Override
        public User getUserByEmailAndRole(String email, String role) {
            calls++;
            lastEmail = email;
            lastRole = role;
            if (!"user@example.com".equals(email)) {
                return null;
            }
            User user = new User();
            user.setEmail(email);
            user.setRole(role);
            user.setPasswordHash(hash);
            return user;
        }
    }
}
