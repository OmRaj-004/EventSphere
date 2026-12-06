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
 * Database access for customer venue-date waitlist entries.
 */
public class WaitlistDAO {

    public boolean join(int venueId, int customerId, LocalDate desiredDate) {
        String sql = "INSERT INTO waitlist (venue_id, customer_id, desired_date, status) VALUES (?, ?, ?, 'WAITING') "
                + "ON CONFLICT (venue_id, customer_id, desired_date) DO UPDATE SET status = 'WAITING'";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, venueId);
            pstmt.setInt(2, customerId);
            pstmt.setDate(3, Date.valueOf(desiredDate));
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public int notifyWaitingCustomers(int venueId, LocalDate desiredDate, String venueName) {
        if (desiredDate == null) {
            return 0;
        }
        List<Integer> customerIds = new ArrayList<>();
        String selectSql = "SELECT customer_id FROM waitlist WHERE venue_id = ? AND desired_date = ? AND status = 'WAITING'";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(selectSql)) {
            pstmt.setInt(1, venueId);
            pstmt.setDate(2, Date.valueOf(desiredDate));
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    customerIds.add(rs.getInt("customer_id"));
                }
            }
            if (customerIds.isEmpty()) {
                return 0;
            }
            NotificationDAO notificationDAO = new NotificationDAO();
            String label = venueName == null ? "Venue" : venueName;
            for (Integer cid : customerIds) {
                notificationDAO.create(cid, "CUSTOMER",
                        "Waitlist opening: " + label,
                        "A slot opened up on " + desiredDate + " for " + label + ". Book now before it fills!",
                        "/venues?action=details&id=" + venueId);
            }
            String updateSql = "UPDATE waitlist SET status = 'NOTIFIED' WHERE venue_id = ? AND desired_date = ? AND status = 'WAITING'";
            try (PreparedStatement upd = conn.prepareStatement(updateSql)) {
                upd.setInt(1, venueId);
                upd.setDate(2, Date.valueOf(desiredDate));
                upd.executeUpdate();
            }
            return customerIds.size();
        } catch (SQLException e) {
            return 0;
        }
    }
}
