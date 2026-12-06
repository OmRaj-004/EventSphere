package com.eventsphere.controller;

import com.eventsphere.dao.BookingDAO;
import com.eventsphere.dao.EventDAO;
import com.eventsphere.dao.VenueDAO;
import com.eventsphere.model.Booking;
import com.eventsphere.model.Event;
import com.eventsphere.model.User;
import com.eventsphere.model.Venue;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Exports an approved/pending customer booking as an iCalendar (.ics) file.
 */
@WebServlet("/bookings/ics")
public class BookingCalendarServlet extends HttpServlet {
    private static final DateTimeFormatter ICS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss");
    private final BookingDAO bookingDAO = new BookingDAO();
    private final EventDAO eventDAO = new EventDAO();
    private final VenueDAO venueDAO = new VenueDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        if (!user.isCustomer()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        int bookingId;
        try {
            bookingId = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException | NullPointerException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        Booking booking = bookingDAO.getBookingById(bookingId);
        if (booking == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        if (booking.getCustomerId() != user.getId()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        Event event = eventDAO.getEventById(booking.getEventId());
        Venue venue = venueDAO.getVenueById(booking.getVenueId());
        if (event == null || event.getEventDate() == null || event.getStartTime() == null || event.getEndTime() == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        LocalDateTime start = LocalDateTime.of(event.getEventDate(), event.getStartTime());
        LocalDateTime end = LocalDateTime.of(event.getEventDate(), event.getEndTime());
        String summary = escapeIcs(event.getName() + " (" + booking.getBookingNumber() + ")");
        String location = venue == null ? "" : escapeIcs(venue.getName() + ", " + venue.getLocation());
        String description = escapeIcs("Booking: " + booking.getBookingNumber() + " | Status: " + booking.getStatus());

        String ics = "BEGIN:VCALENDAR\r\n"
                + "VERSION:2.0\r\n"
                + "PRODID:-//EventSphere//Booking Calendar//EN\r\n"
                + "BEGIN:VEVENT\r\n"
                + "UID:" + booking.getBookingNumber() + "@eventsphere.local\r\n"
                + "DTSTAMP:" + LocalDateTime.now().format(ICS_FORMAT) + "\r\n"
                + "DTSTART:" + start.format(ICS_FORMAT) + "\r\n"
                + "DTEND:" + end.format(ICS_FORMAT) + "\r\n"
                + "SUMMARY:" + summary + "\r\n"
                + "LOCATION:" + location + "\r\n"
                + "DESCRIPTION:" + description + "\r\n"
                + "END:VEVENT\r\n"
                + "END:VCALENDAR\r\n";

        response.setContentType("text/calendar; charset=UTF-8");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"" + booking.getBookingNumber().replaceAll("[^A-Za-z0-9_-]", "") + ".ics\"");
        response.getOutputStream().write(ics.getBytes(StandardCharsets.UTF_8));
    }

    private static String escapeIcs(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\")
                .replace("\r", "")
                .replace("\n", "\\n")
                .replace(",", "\\,")
                .replace(";", "\\;");
    }
}
