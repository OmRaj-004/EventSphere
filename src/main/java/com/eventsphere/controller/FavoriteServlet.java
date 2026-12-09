package com.eventsphere.controller;

import com.eventsphere.dao.FavoriteDAO;
import com.eventsphere.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Customer favorites/wishlist controller.
 */
@WebServlet("/customer/favorites")
public class FavoriteServlet extends HttpServlet {
    private final FavoriteDAO favoriteDAO = new FavoriteDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (session == null || user == null || !user.isCustomer()) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        request.setAttribute("favoriteVenues", favoriteDAO.getFavoriteVenues(user.getId()));
        request.getRequestDispatcher("/customer/favorites.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute("user");
        if (session == null || user == null || !user.isCustomer()) {
            response.sendRedirect(request.getContextPath() + "/login");
            return;
        }
        try {
            int venueId = Integer.parseInt(request.getParameter("venueId"));
            boolean added = favoriteDAO.toggle(user.getId(), venueId);
            session.setAttribute("bookingSuccess", added ? "Added to favorites." : "Removed from favorites.");
        } catch (NumberFormatException ignored) {
        }
        String returnTo = request.getParameter("returnTo");
        if (returnTo != null && returnTo.startsWith("/") && !returnTo.startsWith("//")) {
            response.sendRedirect(request.getContextPath() + returnTo);
            return;
        }
        response.sendRedirect(request.getContextPath() + "/customer/favorites");
    }
}
