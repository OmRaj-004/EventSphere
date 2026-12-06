package com.eventsphere.dao;

import com.eventsphere.security.SecurityEvent;
import com.eventsphere.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Persistence for authentication security events. Uses PreparedStatement only. */
public class AuthSecurityEventDAO {

    public static class EventRow {
        public final String eventType;
        public final String riskLevel;
        public final int riskScore;
        public final String actionTaken;
        public final String createdAt;

        public EventRow(String eventType, String riskLevel, int riskScore, String actionTaken, String createdAt) {
            this.eventType = eventType;
            this.riskLevel = riskLevel;
            this.riskScore = riskScore;
            this.actionTaken = actionTaken;
            this.createdAt = createdAt;
        }
    }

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

    public List<EventRow> getRecentEvents(int limit) {
        List<EventRow> rows = new ArrayList<>();
        String sql = "SELECT event_type, risk_level, risk_score, action_taken, created_at FROM auth_security_events ORDER BY created_at DESC LIMIT ?";
        try (Connection connection = DBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, Math.max(1, Math.min(limit, 500)));
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    rows.add(new EventRow(
                            rs.getString("event_type"),
                            rs.getString("risk_level"),
                            rs.getInt("risk_score"),
                            rs.getString("action_taken"),
                            String.valueOf(rs.getTimestamp("created_at"))));
                }
            }
        } catch (SQLException ignored) {
        }
        return rows;
    }

    private static void setHash(PreparedStatement statement, int index, String value) throws SQLException {
        if (value == null || value.isBlank()) {
            statement.setNull(index, Types.VARCHAR);
        } else {
            statement.setString(index, value);
        }
    }
}
