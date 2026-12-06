package com.eventsphere.controller;

import com.eventsphere.dao.BillDAO;
import com.eventsphere.dao.BookingDAO;
import com.eventsphere.dao.UserDAO;
import com.eventsphere.dao.VenueDAO;
import com.eventsphere.model.Bill;
import com.eventsphere.model.Booking;
import com.eventsphere.model.User;
import com.eventsphere.model.Venue;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.List;

/**
 * Admin-only CSV export for bookings and bills.
 */
@WebServlet("/admin/export")
public class AdminExportServlet extends HttpServlet {
    private final BookingDAO bookingDAO = new BookingDAO();
    private final BillDAO billDAO = new BillDAO();
    private final VenueDAO venueDAO = new VenueDAO();
    private final UserDAO userDAO = new UserDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (request.getSession(false) == null || !"ADMIN".equals(request.getSession(false).getAttribute("userRole"))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String type = request.getParameter("type");
        if ("bills".equalsIgnoreCase(type)) {
            exportBills(response);
            return;
        }
        exportBookings(response);
    }

    private void exportBookings(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"eventsphere-bookings.csv\"");
        PrintWriter out = response.getWriter();
        out.println("BookingNumber,Date,Venue,Customer,Status,TotalAmount,DiscountAmount");
        List<Booking> bookings = bookingDAO.getAllBookings();
        for (Booking b : bookings) {
            Venue v = venueDAO.getVenueById(b.getVenueId());
            User c = userDAO.getCustomerById(b.getCustomerId());
            out.println(csv(b.getBookingNumber()) + ","
                    + csv(String.valueOf(b.getBookingDate())) + ","
                    + csv(v == null ? "" : v.getName()) + ","
                    + csv(c == null ? "" : c.getFullName()) + ","
                    + csv(b.getStatus()) + ","
                    + csv(String.valueOf(b.getTotalAmount())) + ","
                    + csv(String.valueOf(b.getDiscountAmount())));
        }
    }

    private void exportBills(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"eventsphere-bills.csv\"");
        PrintWriter out = response.getWriter();
        out.println("BillNumber,BookingId,Customer,Subtotal,AdvancePaid,BalanceDue,Status");
        List<Bill> bills = billDAO.getAllBills();
        for (Bill bill : bills) {
            User c = userDAO.getCustomerById(bill.getCustomerId());
            out.println(csv(bill.getBillNumber()) + ","
                    + bill.getBookingId() + ","
                    + csv(c == null ? "" : c.getFullName()) + ","
                    + csv(String.valueOf(bill.getSubtotal())) + ","
                    + csv(String.valueOf(bill.getAdvancePaid())) + ","
                    + csv(String.valueOf(bill.getBalanceDue())) + ","
                    + csv(bill.getStatus()));
        }
    }

    private static String csv(String value) {
        if (value == null) {
            return "\"\"";
        }
        String safe = value;
        if (!safe.isEmpty() && ("=+-@".indexOf(safe.charAt(0)) >= 0)) {
            safe = "'" + safe;
        }
        return "\"" + safe.replace("\"", "\"\"") + "\"";
    }
}
