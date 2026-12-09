package com.eventsphere.servlet;

import com.eventsphere.dao.VenueHotspotDAO;
import com.eventsphere.model.VenueHotspot;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Optional;

/**
 * Public JSON API returning zone metadata for a clicked 3D mesh in a venue's .glb model.
 */
@WebServlet("/api/venue-hotspot")
public class VenueHotspotServlet extends HttpServlet {

    private final VenueHotspotDAO hotspotDAO = new VenueHotspotDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");

        String venueIdParam = req.getParameter("venueId");
        String meshName = req.getParameter("mesh");

        if (venueIdParam == null || meshName == null || meshName.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Missing venueId or mesh parameter\"}");
            return;
        }

        try {
            int venueId = Integer.parseInt(venueIdParam.trim());
            Optional<VenueHotspot> hotspot = hotspotDAO.findByVenueAndMesh(venueId, meshName.trim());

            if (hotspot.isPresent()) {
                resp.getWriter().write(toJson(hotspot.get()));
            } else {
                resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                resp.getWriter().write("{\"error\":\"No zone details mapped for this mesh\"}");
            }
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Invalid venueId\"}");
        } catch (Exception e) {
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().write("{\"error\":\"Failed to load zone details\"}");
        }
    }

    private static String toJson(VenueHotspot h) {
        BigDecimal rate = h.getExtraHourlyRate() != null ? h.getExtraHourlyRate() : BigDecimal.ZERO;
        return "{"
                + "\"id\":" + h.getId() + ","
                + "\"venueId\":" + h.getVenueId() + ","
                + "\"meshName\":" + jsonString(h.getMeshName()) + ","
                + "\"zoneTitle\":" + jsonString(h.getZoneTitle()) + ","
                + "\"zoneType\":" + jsonString(h.getZoneType()) + ","
                + "\"capacity\":" + h.getCapacity() + ","
                + "\"extraHourlyRate\":" + rate.toPlainString() + ","
                + "\"description\":" + jsonString(h.getDescription())
                + "}";
    }

    private static String jsonString(String s) {
        if (s == null) {
            return "null";
        }
        StringBuilder sb = new StringBuilder(s.length() + 2);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }
}
