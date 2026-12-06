package com.eventsphere.servlet;

import com.eventsphere.dao.VenueDAO;
import com.eventsphere.model.Venue;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Side-by-side comparison of up to 3 venues.
 */
@WebServlet("/venues/compare")
public class CompareServlet extends HttpServlet {
    private final VenueDAO venueDAO = new VenueDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String idsParam = request.getParameter("ids");
        List<Venue> venues = new ArrayList<>();
        if (idsParam != null && !idsParam.isBlank()) {
            for (String part : idsParam.split(",")) {
                if (venues.size() >= 3) {
                    break;
                }
                try {
                    int id = Integer.parseInt(part.trim());
                    Venue venue = venueDAO.getVenueById(id);
                    if (venue != null && venues.stream().noneMatch(v -> v.getId() == venue.getId())) {
                        venues.add(venue);
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }
        request.setAttribute("compareVenues", venues);
        request.getRequestDispatcher("/compare.jsp").forward(request, response);
    }
}
