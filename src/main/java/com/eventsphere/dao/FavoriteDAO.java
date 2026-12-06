package com.eventsphere.dao;

import com.eventsphere.model.Venue;
import com.eventsphere.util.DBUtil;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Database access for customer favorite venues (wishlist).
 */
public class FavoriteDAO {

    public boolean toggle(int customerId, int venueId) {
        if (isFavorite(customerId, venueId)) {
            remove(customerId, venueId);
            return false;
        }
        add(customerId, venueId);
        return true;
    }

    public boolean isFavorite(int customerId, int venueId) {
        String sql = "SELECT 1 FROM favorites WHERE customer_id = ? AND venue_id = ?";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, customerId);
            pstmt.setInt(2, venueId);
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean add(int customerId, int venueId) {
        String sql = "INSERT INTO favorites (customer_id, venue_id) VALUES (?, ?) ON CONFLICT (customer_id, venue_id) DO NOTHING";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, customerId);
            pstmt.setInt(2, venueId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean remove(int customerId, int venueId) {
        String sql = "DELETE FROM favorites WHERE customer_id = ? AND venue_id = ?";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, customerId);
            pstmt.setInt(2, venueId);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public Set<Integer> getFavoriteVenueIds(int customerId) {
        Set<Integer> ids = new HashSet<>();
        String sql = "SELECT venue_id FROM favorites WHERE customer_id = ?";
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, customerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("venue_id"));
                }
            }
        } catch (SQLException ignored) {
        }
        return ids;
    }

    public List<Venue> getFavoriteVenues(int customerId) {
        List<Venue> venues = new ArrayList<>();
        String sql = "SELECT v.id FROM favorites f JOIN venues v ON v.id = f.venue_id WHERE f.customer_id = ? ORDER BY f.created_at DESC";
        VenueDAO venueDAO = new VenueDAO();
        try (Connection conn = DBUtil.getConnection(); PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, customerId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    Venue v = venueDAO.getVenueById(rs.getInt("id"));
                    if (v != null) {
                        venues.add(v);
                    }
                }
            }
        } catch (SQLException ignored) {
        }
        return venues;
    }
}
