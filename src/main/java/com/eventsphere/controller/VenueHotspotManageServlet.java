package com.eventsphere.controller;

import com.eventsphere.dao.AuditDAO;
import com.eventsphere.dao.VenueDAO;
import com.eventsphere.dao.VenueHotspotDAO;
import com.eventsphere.model.User;
import com.eventsphere.model.Venue;
import com.eventsphere.model.VenueHotspot;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.math.BigDecimal;

/**
 * Allows admins and venue-owning hosts to map/unmap 3D mesh hotspots on a venue.
 */
@WebServlet("/venue-hotspots")
public class VenueHotspotManageServlet extends HttpServlet {
    private final VenueDAO venueDAO = new VenueDAO();
    private final VenueHotspotDAO hotspotDAO = new VenueHotspotDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (user == null || (!user.isAdmin() && !user.isHost())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        int venueId;
        try {
            venueId = Integer.parseInt(request.getParameter("venueId"));
        } catch (NumberFormatException | NullPointerException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        Venue venue = venueDAO.getVenueById(venueId);
        if (venue == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (user.isHost() && !Integer.valueOf(user.getId()).equals(venue.getHostId())) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String action = request.getParameter("action");
        if ("delete".equals(action)) {
            try {
                int id = Integer.parseInt(request.getParameter("id"));
                if (hotspotDAO.delete(id, venueId)) {
                    new AuditDAO().log(user.getId(), user.getRole(), "HOTSPOT_DELETE", "venue", venueId, "hotspotId=" + id);
                }
            } catch (NumberFormatException ignored) {
            }
        } else {
            String meshName = request.getParameter("meshName");
            String zoneTitle = request.getParameter("zoneTitle");
            if (meshName != null && !meshName.isBlank() && zoneTitle != null && !zoneTitle.isBlank()) {
                VenueHotspot hotspot = new VenueHotspot();
                hotspot.setVenueId(venueId);
                hotspot.setMeshName(trimTo(meshName.trim(), 100));
                hotspot.setZoneTitle(trimTo(zoneTitle.trim(), 150));
                String zoneType = request.getParameter("zoneType");
                hotspot.setZoneType(zoneType == null ? null : trimTo(zoneType.trim().toUpperCase(), 50));
                hotspot.setCapacity(parseNonNegativeInt(request.getParameter("capacity"), 0));
                hotspot.setExtraHourlyRate(parseNonNegativeDecimal(request.getParameter("extraHourlyRate")));
                hotspot.setDescription(request.getParameter("description"));

                if (hotspotDAO.upsert(hotspot)) {
                    new AuditDAO().log(user.getId(), user.getRole(), "HOTSPOT_UPSERT", "venue", venueId, hotspot.getMeshName());
                }
            }
        }

        String redirect = user.isAdmin() ? "/admin/venues?id=" + venueId : "/host/venues?id=" + venueId;
        response.sendRedirect(request.getContextPath() + redirect);
    }

    private static String trimTo(String value, int maxLen) {
        return value.length() > maxLen ? value.substring(0, maxLen) : value;
    }

    private static int parseNonNegativeInt(String raw, int fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        try {
            int val = Integer.parseInt(raw.trim());
            return Math.max(0, val);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static BigDecimal parseNonNegativeDecimal(String raw) {
        if (raw == null || raw.isBlank()) {
            return BigDecimal.ZERO;
        }
        try {
            BigDecimal val = new BigDecimal(raw.trim());
            return val.signum() < 0 ? BigDecimal.ZERO : val;
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
