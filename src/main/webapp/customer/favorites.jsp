<%@ page contentType="text/html; charset=UTF-8" language="java" %>
<%@ page import="java.util.List,com.eventsphere.model.Venue,com.eventsphere.model.User,com.eventsphere.util.EscapeUtil" %>
<%
    User user = (User) session.getAttribute("user");
    if (user == null || !user.isCustomer()) {
        response.sendRedirect(request.getContextPath() + "/login");
        return;
    }
    List<Venue> favorites = (List<Venue>) request.getAttribute("favoriteVenues");
    if (favorites == null) {
        favorites = new com.eventsphere.dao.FavoriteDAO().getFavoriteVenues(user.getId());
    }
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Favorites - EventSphere</title>
    <link rel="icon" type="image/svg+xml" href="${pageContext.request.contextPath}/images/eventsphere-icon.svg">
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css?v=11">
</head>
<body class="cust-page">
    <nav class="navbar">
        <div class="navbar-container">
            <a href="${pageContext.request.contextPath}/" class="navbar-brand">
                <img src="${pageContext.request.contextPath}/images/eventsphere-logo.svg" alt="EventSphere" class="brand-logo">
            </a>
            <div class="auth-buttons">
                <a href="${pageContext.request.contextPath}/customer/dashboard.jsp" class="btn btn-outline">My Bookings</a>
                <a href="${pageContext.request.contextPath}/venues" class="btn btn-outline">Browse Venues</a>
                <a href="${pageContext.request.contextPath}/profile" class="btn btn-outline">Profile</a>
                <form action="${pageContext.request.contextPath}/logout" method="post" class="nav-logout-form"><input type="hidden" name="_csrf" value="<%= com.eventsphere.util.EscapeUtil.e(session.getAttribute("eventsphere.csrf.token")) %>">
                    <%@ include file="/inc/csrf.jspf" %>
                    <button type="submit" class="btn btn-primary">Logout</button>
                </form>
            </div>
        </div>
    </nav>
    <main class="container cust-wrap">
        <section class="cust-banner">
            <div>
                <p class="cust-eyebrow">Saved wishlist</p>
                <h1>Favorite Venues</h1>
                <p class="cust-sub"><%= favorites.size() %> saved venue<%= favorites.size() == 1 ? "" : "s" %></p>
            </div>
            <div class="cust-banner-actions">
                <a href="${pageContext.request.contextPath}/venues" class="btn btn-primary">Browse Venues</a>
            </div>
        </section>

        <% if (favorites.isEmpty()) { %>
            <div class="alert alert-info">You have not saved any favorite venues yet. <a href="${pageContext.request.contextPath}/venues">Explore venues</a>.</div>
        <% } else { %>
            <div class="grid grid-3">
                <% for (Venue v : favorites) { %>
                    <div class="card venue-card">
                        <img src="<%= request.getContextPath() + EscapeUtil.e(v.getImageUrl() != null ? v.getImageUrl() : "/images/homepage-banner.jpg") %>" alt="<%= EscapeUtil.e(v.getName()) %>" class="venue-image">
                        <div class="venue-details">
                            <div class="venue-name"><%= EscapeUtil.e(v.getName()) %></div>
                            <div class="venue-location"><%= EscapeUtil.e(v.getLocation()) %></div>
                            <div class="venue-rate">&#8377;<%= String.format("%.2f", v.getHourlyRate()) %>/hour</div>
                            <div class="venue-capacity">Capacity: <%= v.getMaxCapacity() %> guests</div>
                            <div style="display:flex;gap:.5rem;margin-top:.75rem;">
                                <a href="${pageContext.request.contextPath}/venues?action=details&id=<%= v.getId() %>" class="btn btn-primary btn-sm">Details</a>
                                <form method="post" action="${pageContext.request.contextPath}/customer/favorites" style="margin:0;"><input type="hidden" name="_csrf" value="<%= com.eventsphere.util.EscapeUtil.e(session.getAttribute("eventsphere.csrf.token")) %>">
                                    <%@ include file="/inc/csrf.jspf" %>
                                    <input type="hidden" name="venueId" value="<%= v.getId() %>">
                                    <input type="hidden" name="returnTo" value="/customer/favorites">
                                    <button type="submit" class="btn btn-outline btn-sm">Remove</button>
                                </form>
                            </div>
                        </div>
                    </div>
                <% } %>
            </div>
        <% } %>
    </main>
</body>
</html>
