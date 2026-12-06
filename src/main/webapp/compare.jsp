<%@ page contentType="text/html; charset=UTF-8" language="java" %>
<%@ page import="java.util.List,com.eventsphere.model.Venue,com.eventsphere.dao.FeedbackDAO,com.eventsphere.util.EscapeUtil" %>
<%
    List<Venue> compareVenues = (List<Venue>) request.getAttribute("compareVenues");
    FeedbackDAO feedbackDAO = new FeedbackDAO();
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Compare Venues - EventSphere</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/images/eventsphere-icon.svg">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css?v=11">
</head>
<body>
    <nav class="navbar">
        <div class="navbar-container">
            <a href="${pageContext.request.contextPath}/" class="navbar-brand">
                <img src="${pageContext.request.contextPath}/images/eventsphere-logo.svg" alt="EventSphere" class="brand-logo">
            </a>
            <div class="auth-buttons">
                <a href="${pageContext.request.contextPath}/venues" class="btn btn-outline">Back to Venues</a>
            </div>
        </div>
    </nav>
    <main class="container" style="padding:2rem 1rem;">
        <h1>Side-by-Side Venue Comparison</h1>
        <% if (compareVenues == null || compareVenues.isEmpty()) { %>
            <div class="alert alert-info">Select up to 3 venues from the <a href="${pageContext.request.contextPath}/venues">Venues</a> page to compare them.</div>
        <% } else { %>
            <div class="cust-table-scroll" style="margin-top:1.5rem;">
                <table class="cust-table">
                    <thead>
                        <tr>
                            <th>Feature</th>
                            <% for (Venue v : compareVenues) { %>
                                <th><%= EscapeUtil.e(v.getName()) %></th>
                            <% } %>
                        </tr>
                    </thead>
                    <tbody>
                        <tr>
                            <td><strong>Location</strong></td>
                            <% for (Venue v : compareVenues) { %>
                                <td><%= EscapeUtil.e(v.getLocation()) %></td>
                            <% } %>
                        </tr>
                        <tr>
                            <td><strong>Event Type</strong></td>
                            <% for (Venue v : compareVenues) { %>
                                <td><%= EscapeUtil.e(v.getEventType()) %></td>
                            <% } %>
                        </tr>
                        <tr>
                            <td><strong>Hourly Rate</strong></td>
                            <% for (Venue v : compareVenues) { %>
                                <td>&#8377;<%= String.format("%.2f", v.getHourlyRate()) %></td>
                            <% } %>
                        </tr>
                        <tr>
                            <td><strong>Max Capacity</strong></td>
                            <% for (Venue v : compareVenues) { %>
                                <td><%= v.getMaxCapacity() %> guests</td>
                            <% } %>
                        </tr>
                        <tr>
                            <td><strong>Rating</strong></td>
                            <% for (Venue v : compareVenues) {
                                double avg = feedbackDAO.getAverageRatingByVenue(v.getId());
                                long cnt = feedbackDAO.countByVenue(v.getId());
                            %>
                                <td><%= cnt > 0 ? String.format("%.1f / 5 (%d)", avg, cnt) : "No reviews" %></td>
                            <% } %>
                        </tr>
                        <tr>
                            <td><strong>Amenities</strong></td>
                            <% for (Venue v : compareVenues) { %>
                                <td><%= v.getAmenities() != null ? EscapeUtil.e(v.getAmenities()) : "-" %></td>
                            <% } %>
                        </tr>
                        <tr>
                            <td><strong>Action</strong></td>
                            <% for (Venue v : compareVenues) { %>
                                <td><a class="btn btn-primary btn-sm" href="${pageContext.request.contextPath}/booking?venueId=<%= v.getId() %>">Book Now</a></td>
                            <% } %>
                        </tr>
                    </tbody>
                </table>
            </div>
        <% } %>
    </main>
</body>
</html>
