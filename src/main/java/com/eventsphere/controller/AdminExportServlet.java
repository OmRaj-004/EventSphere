package com.eventsphere.controller;

import com.eventsphere.dao.BillDAO;
import com.eventsphere.dao.BookingDAO;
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
        List<BookingDAO.BookingExportRow> bookings = bookingDAO.getAllBookingsForExport();
        for (BookingDAO.BookingExportRow b : bookings) {
            out.println(csv(b.bookingNumber()) + ","
                    + csv(String.valueOf(b.bookingDate())) + ","
                    + csv(b.venueName()) + ","
                    + csv(b.customerName()) + ","
                    + csv(b.status()) + ","
                    + csv(String.valueOf(b.totalAmount())) + ","
                    + csv(String.valueOf(b.discountAmount())));
        }
    }

    private void exportBills(HttpServletResponse response) throws IOException {
        response.setContentType("text/csv; charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"eventsphere-bills.csv\"");
        PrintWriter out = response.getWriter();
        out.println("BillNumber,BookingId,Customer,Subtotal,AdvancePaid,BalanceDue,Status");
        List<BillDAO.BillExportRow> bills = billDAO.getAllBillsForExport();
        for (BillDAO.BillExportRow bill : bills) {
            out.println(csv(bill.billNumber()) + ","
                    + bill.bookingId() + ","
                    + csv(bill.customerName()) + ","
                    + csv(String.valueOf(bill.subtotal())) + ","
                    + csv(String.valueOf(bill.advancePaid())) + ","
                    + csv(String.valueOf(bill.balanceDue())) + ","
                    + csv(bill.status()));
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
