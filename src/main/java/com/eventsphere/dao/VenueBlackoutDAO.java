package com.eventsphere.dao;

import com.eventsphere.util.DBUtil;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Database access for host/admin venue blackout dates.
 */
public class VenueBlackoutDAO {

    public static class Blackout {
        public final int id;
        public final int venueId;
        public final LocalDate date;
        public final String reason;

        public Blackout(int id, int venueId, LocalDate date, String reason) {
            this.id = id;
            this.venueId = venueId;
            this.date = date;
            this.reason = reason;
        }
    }

    public boolean addBlackout(int venueId, LocalDate date, String reason, String role, int actorId) {
        String sql = "INSERT INTO venue_blackouts (venue_id, blackout_date, reason, created_by_role, created_by_id) VALUES (?, ?, ?, ?, ?) ON CONFLICT (venue_id, blackout_date) DO UPDATE SET reason = EXCLUDED.reason";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, venueId);
            pstmt.setDate(2, Date.valueOf(date));
            pstmt.setString(3, reason);
            pstmt.setString(4, role);
            pstmt.setInt(5, actorId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean removeBlackout(int id, int venueId) {
        String sql = "DELETE FROM venue_blackouts WHERE id = ? AND venue_id = ?";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.setInt(2, venueId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean isBlackedOut(int venueId, LocalDate date) {
        if (date == null) {
            return false;
        }
        String sql = "SELECT 1 FROM venue_blackouts WHERE venue_id = ? AND blackout_date = ?";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, venueId);
            pstmt.setDate(2, Date.valueOf(date));
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    public List<Blackout> getUpcomingByVenue(int venueId) {
        List<Blackout> list = new ArrayList<>();
        String sql = "SELECT id, venue_id, blackout_date, reason FROM venue_blackouts WHERE venue_id = ? AND blackout_date >= CURRENT_DATE ORDER BY blackout_date ASC";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, venueId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    list.add(new Blackout(
                            rs.getInt("id"),
                            rs.getInt("venue_id"),
                            rs.getDate("blackout_date").toLocalDate(),
                            rs.getString("reason")));
                }
            }
        } catch (SQLException ignored) {
        }
        return list;
    }
}
