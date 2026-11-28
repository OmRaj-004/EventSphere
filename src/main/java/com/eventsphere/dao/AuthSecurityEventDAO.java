package com.eventsphere.dao;

import com.eventsphere.security.SecurityEvent;
import com.eventsphere.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;

/** Persistence for authentication security events. Uses PreparedStatement only. */
public class AuthSecurityEventDAO {

    private static final String INSERT =
            "INSERT INTO auth_security_events "
            + "(event_type, identifier_hash, ip_hash, risk_score, risk_level, action_taken) "
            + "VALUES (?, ?, ?, ?, ?, ?)";

    public boolean insert(SecurityEvent event) {
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(INSERT)) {
            statement.setString(1, event.eventType());
            setHash(statement, 2, event.identifierHash());
            setHash(statement, 3, event.ipHash());
            statement.setInt(4, event.riskScore());
            statement.setString(5, event.riskLevel());
            statement.setString(6, event.actionTaken());
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    /** Returns false when the migration has not been applied; never creates tables implicitly. */
    public boolean isAvailable() {
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT 1 FROM auth_security_events LIMIT 1");
             var result = statement.executeQuery()) {
            return result.next();
        } catch (SQLException e) {
            return false;
        }
    }

    public int deleteOlderThanDays(int days) {
        String sql = "DELETE FROM auth_security_events WHERE created_at < ?";
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now().minusDays(days)));
            return statement.executeUpdate();
        } catch (SQLException e) {
            return 0;
        }
    }

    private static void setHash(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }
}
