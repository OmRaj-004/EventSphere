package com.eventsphere.controller;

import com.eventsphere.dao.AuditDAO;
import com.eventsphere.dao.VenueBlackoutDAO;
import com.eventsphere.dao.VenueDAO;
import com.eventsphere.model.User;
import com.eventsphere.model.Venue;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Allows admins and venue-owning hosts to add/remove venue blackout dates.
 */
@WebServlet("/venue-blackouts")
public class BlackoutServlet extends HttpServlet {
    private final VenueDAO venueDAO = new VenueDAO();
    private final VenueBlackoutDAO blackoutDAO = new VenueBlackoutDAO();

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
                if (blackoutDAO.removeBlackout(id, venueId)) {
                    new AuditDAO().log(user.getId(), user.getRole(), "BLACKOUT_REMOVE", "venue", venueId, null);
                }
            } catch (NumberFormatException ignored) {
            }
        } else {
            try {
                LocalDate date = LocalDate.parse(request.getParameter("blackoutDate"));
                if (!date.isBefore(LocalDate.now())) {
                    String reason = request.getParameter("reason");
                    if (reason != null && reason.length() > 255) {
                        reason = reason.substring(0, 255);
                    }
                    if (blackoutDAO.addBlackout(venueId, date, reason, user.getRole(), user.getId())) {
                        new AuditDAO().log(user.getId(), user.getRole(), "BLACKOUT_ADD", "venue", venueId, date.toString());
                    }
                }
            } catch (DateTimeParseException | NullPointerException ignored) {
            }
        }

        String fallback = user.isAdmin() ? "/admin/venues?id=" + venueId : "/host/venues?id=" + venueId;
        response.sendRedirect(request.getContextPath() + fallback);
    }
}
