package com.eventsphere.controller;

import com.eventsphere.dao.BillDAO;
import com.eventsphere.dao.BookingDAO;
import com.eventsphere.dao.EventDAO;
import com.eventsphere.dao.VenueDAO;
import com.eventsphere.model.Booking;
import com.eventsphere.model.User;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BillOwnershipTest {

    @Test
    void billServletRejectsOtherCustomerWith403() throws Exception {
        BookingDAO bookingDAO = new BookingDAO() {
            @Override
            public Booking getBookingById(int id) {
                Booking b = new Booking();
                b.setId(id);
                b.setCustomerId(99);
                return b;
            }
        };
        BillServlet servlet = new BillServlet(bookingDAO, new EventDAO(), new VenueDAO(), new BillDAO());

        User loggedInCustomer = new User();
        loggedInCustomer.setId(12);
        loggedInCustomer.setRole("CUSTOMER");

        AtomicInteger status = new AtomicInteger(200);
        servlet.doGet(requestWithUser(loggedInCustomer, "55"), responseCapturingStatus(status, new StringBuilder()));

        assertEquals(403, status.get());
    }

    @Test
    void pdfBillServletRejectsOtherCustomerWith403() throws Exception {
        BookingDAO bookingDAO = new BookingDAO() {
            @Override
            public Booking getBookingById(int id) {
                Booking b = new Booking();
                b.setId(id);
                b.setCustomerId(99);
                return b;
            }
        };
        PdfBillServlet servlet = new PdfBillServlet(bookingDAO, new EventDAO(), new VenueDAO(), new BillDAO());

        User loggedInCustomer = new User();
        loggedInCustomer.setId(12);
        loggedInCustomer.setRole("CUSTOMER");

        AtomicInteger status = new AtomicInteger(200);
        servlet.doGet(requestWithUser(loggedInCustomer, "55"), responseCapturingStatus(status, new StringBuilder()));

        assertEquals(403, status.get());
    }

    @Test
    void billServletsRedirectUnauthenticatedUserToLogin() throws Exception {
        BillServlet billServlet = new BillServlet(new BookingDAO(), new EventDAO(), new VenueDAO(), new BillDAO());
        PdfBillServlet pdfServlet = new PdfBillServlet(new BookingDAO(), new EventDAO(), new VenueDAO(), new BillDAO());

        StringBuilder redirect1 = new StringBuilder();
        billServlet.doGet(requestWithUser(null, "55"), responseCapturingStatus(new AtomicInteger(200), redirect1));
        assertEquals("/EventSphere/login", redirect1.toString());

        StringBuilder redirect2 = new StringBuilder();
        pdfServlet.doGet(requestWithUser(null, "55"), responseCapturingStatus(new AtomicInteger(200), redirect2));
        assertEquals("/EventSphere/login", redirect2.toString());
    }

    private static HttpServletRequest requestWithUser(User user, String idParam) {
        HttpSession session = user == null ? null : (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[]{HttpSession.class},
                (proxy, method, args) -> "getAttribute".equals(method.getName()) && "user".equals(args[0]) ? user : null);

        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[]{HttpServletRequest.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "getSession" -> session;
                    case "getParameter" -> "id".equals(args[0]) ? idParam : null;
                    case "getContextPath" -> "/EventSphere";
                    default -> null;
                });
    }

    private static HttpServletResponse responseCapturingStatus(AtomicInteger status, StringBuilder redirect) {
        return (HttpServletResponse) Proxy.newProxyInstance(
                HttpServletResponse.class.getClassLoader(),
                new Class<?>[]{HttpServletResponse.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "sendError" -> {
                        status.set((Integer) args[0]);
                        yield null;
                    }
                    case "sendRedirect" -> {
                        redirect.append((String) args[0]);
                        yield null;
                    }
                    default -> null;
                });
    }
}
