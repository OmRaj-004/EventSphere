<%@ page contentType="text/html; charset=UTF-8" language="java" %>
<%@ page import="java.util.*,java.math.BigDecimal,com.eventsphere.model.*,com.eventsphere.dao.*,com.eventsphere.util.EscapeUtil" %>
<%
    User host = (User) session.getAttribute("user");
    if (host == null || !host.isHost()) {
        response.sendError(403);
        return;
    }
    VenueDAO venueDAO = new VenueDAO();
    BookingDAO bookingDAO = new BookingDAO();
    List<Venue> myVenues = venueDAO.getVenuesByHost(host.getId());
    Map<String, BigDecimal> revenueByVenue = new LinkedHashMap<String, BigDecimal>();
    BigDecimal totalRevenue = BigDecimal.ZERO;
    long approved = 0, pending = 0, rejected = 0, cancelled = 0;
    for (Venue v : myVenues) {
        BigDecimal vRev = BigDecimal.ZERO;
        for (Booking b : bookingDAO.getBookingsByVenue(v.getId())) {
            if ("APPROVED".equals(b.getStatus())) {
                approved++;
                if (b.getTotalAmount() != null) {
                    vRev = vRev.add(b.getTotalAmount());
                    totalRevenue = totalRevenue.add(b.getTotalAmount());
                }
            } else if ("PENDING".equals(b.getStatus())) pending++;
            else if ("REJECTED".equals(b.getStatus())) rejected++;
            else if ("CANCELLED".equals(b.getStatus())) cancelled++;
        }
        revenueByVenue.put(v.getName(), vRev);
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Host Analytics - EventSphere</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/images/eventsphere-icon.svg">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css?v=11">
</head>
<body class="an-page">
    <nav class="navbar">
        <div class="navbar-container">
            <a href="${pageContext.request.contextPath}/" class="navbar-brand">
                <img src="${pageContext.request.contextPath}/images/eventsphere-logo.svg" alt="EventSphere" class="brand-logo">
            </a>
            <div class="auth-buttons">
                <a href="${pageContext.request.contextPath}/host/dashboard.jsp" class="btn btn-outline">Host Dashboard</a>
                <a href="${pageContext.request.contextPath}/profile" class="btn btn-outline">Profile</a>
                <form action="${pageContext.request.contextPath}/logout" method="post" class="nav-logout-form"><input type="hidden" name="_csrf" value="<%= com.eventsphere.util.EscapeUtil.e(session.getAttribute("eventsphere.csrf.token")) %>">
                    <%@ include file="/inc/csrf.jspf" %>
                    <button type="submit" class="btn btn-primary">Logout</button>
                </form>
            </div>
        </div>
    </nav>
    <main class="container an-wrap">
        <div class="an-head">
            <div>
                <p class="an-eyebrow">Host insights</p>
                <h1>My Venue Analytics</h1>
                <p class="an-sub">Earnings and booking breakdown for <%= EscapeUtil.e(host.getFullName()) %>.</p>
            </div>
            <div class="an-head-actions">
                <a class="btn btn-outline" href="${pageContext.request.contextPath}/host/dashboard.jsp">Dashboard</a>
                <button class="btn btn-outline" type="button" onclick="window.print()">Print Report</button>
            </div>
        </div>

        <section class="an-kpis">
            <div class="an-kpi"><span>Total Venues</span><strong><%= myVenues.size() %></strong></div>
            <div class="an-kpi"><span>Approved Revenue</span><strong>&#8377;<%= totalRevenue %></strong></div>
            <div class="an-kpi"><span>Approved Bookings</span><strong><%= approved %></strong></div>
            <div class="an-kpi"><span>Pending / Other</span><strong><%= pending %> / <%= rejected + cancelled %></strong></div>
        </section>

        <section class="card" style="margin-top:1.5rem;">
            <h2>Revenue by Venue</h2>
            <div class="cust-table-scroll">
                <table class="cust-table">
                    <thead>
                        <tr><th>Venue</th><th>Approved Revenue</th></tr>
                    </thead>
                    <tbody>
                        <% for (Map.Entry<String, BigDecimal> entry : revenueByVenue.entrySet()) { %>
                            <tr>
                                <td><%= EscapeUtil.e(entry.getKey()) %></td>
                                <td>&#8377;<%= entry.getValue() %></td>
                            </tr>
                        <% } %>
                    </tbody>
                </table>
            </div>
        </section>
    </main>
</body>
</html>
