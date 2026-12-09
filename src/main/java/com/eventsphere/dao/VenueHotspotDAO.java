package com.eventsphere.dao;

import com.eventsphere.model.VenueHotspot;
import com.eventsphere.util.DBUtil;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Database access for 3D venue hotspot mappings (venue_hotspots).
 */
public class VenueHotspotDAO {

    public Optional<VenueHotspot> findByVenueAndMesh(int venueId, String meshName) throws SQLException {
        String sql = "SELECT id, venue_id, mesh_name, zone_title, zone_type, capacity, extra_hourly_rate, description "
                + "FROM venue_hotspots WHERE venue_id = ? AND mesh_name = ?";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            ps.setString(2, meshName);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public List<VenueHotspot> findByVenueId(int venueId) {
        String sql = "SELECT id, venue_id, mesh_name, zone_title, zone_type, capacity, extra_hourly_rate, description "
                + "FROM venue_hotspots WHERE venue_id = ? ORDER BY id ASC";
        List<VenueHotspot> list = new ArrayList<>();
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException ignored) {
            return list;
        }
        return list;
    }

    public boolean upsert(VenueHotspot hotspot) {
        String sql = "INSERT INTO venue_hotspots (venue_id, mesh_name, zone_title, zone_type, capacity, extra_hourly_rate, description) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?) "
                + "ON CONFLICT (venue_id, mesh_name) DO UPDATE SET "
                + "zone_title = EXCLUDED.zone_title, "
                + "zone_type = EXCLUDED.zone_type, "
                + "capacity = EXCLUDED.capacity, "
                + "extra_hourly_rate = EXCLUDED.extra_hourly_rate, "
                + "description = EXCLUDED.description";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, hotspot.getVenueId());
            ps.setString(2, hotspot.getMeshName());
            ps.setString(3, hotspot.getZoneTitle());
            if (hotspot.getZoneType() == null || hotspot.getZoneType().isBlank()) {
                ps.setNull(4, Types.VARCHAR);
            } else {
                ps.setString(4, hotspot.getZoneType().trim().toUpperCase());
            }
            ps.setInt(5, hotspot.getCapacity());
            ps.setBigDecimal(6, hotspot.getExtraHourlyRate() != null ? hotspot.getExtraHourlyRate() : BigDecimal.ZERO);
            ps.setString(7, hotspot.getDescription());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean delete(int id, int venueId) {
        String sql = "DELETE FROM venue_hotspots WHERE id = ? AND venue_id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.setInt(2, venueId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    private VenueHotspot mapRow(ResultSet rs) throws SQLException {
        VenueHotspot h = new VenueHotspot();
        h.setId(rs.getInt("id"));
        h.setVenueId(rs.getInt("venue_id"));
        h.setMeshName(rs.getString("mesh_name"));
        h.setZoneTitle(rs.getString("zone_title"));
        h.setZoneType(rs.getString("zone_type"));
        h.setCapacity(rs.getInt("capacity"));
        h.setExtraHourlyRate(rs.getBigDecimal("extra_hourly_rate"));
        h.setDescription(rs.getString("description"));
        return h;
    }
}
