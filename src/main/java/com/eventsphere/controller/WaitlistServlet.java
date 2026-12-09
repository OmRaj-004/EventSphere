package com.eventsphere.controller;

import com.eventsphere.dao.WaitlistDAO;
import com.eventsphere.model.User;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * Allows logged-in customers to join the waitlist for a booked/blocked venue date.
 */
@WebServlet("/waitlist")
public class WaitlistServlet extends HttpServlet {
    private final WaitlistDAO waitlistDAO = new WaitlistDAO();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (session == null || user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!user.isCustomer()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        int venueId;
        LocalDate desiredDate;
        try {
            venueId = Integer.parseInt(request.getParameter("venueId"));
            desiredDate = LocalDate.parse(request.getParameter("desiredDate"));
        } catch (NumberFormatException | DateTimeParseException | NullPointerException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        if (!desiredDate.isBefore(LocalDate.now()) && waitlistDAO.join(venueId, user.getId(), desiredDate)) {
            session.setAttribute("bookingSuccess", "Joined waitlist for " + desiredDate + ". You will be notified if a slot opens.");
        } else {
            session.setAttribute("bookingError", "Could not join waitlist for that date.");
        }
        response.sendRedirect(request.getContextPath() + "/venues?action=details&id=" + venueId);
    }
}
