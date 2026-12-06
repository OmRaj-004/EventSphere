<%@ page contentType="text/html; charset=UTF-8" language="java" %>
<%@ page import="com.eventsphere.model.User,com.eventsphere.util.EscapeUtil" %>
<%
    User user = (User) session.getAttribute("user");
    if (user == null) {
        response.sendRedirect(request.getContextPath() + "/login");
        return;
    }
    String dashboardPath = user.isAdmin() ? "/admin/dashboard.jsp"
            : (user.isHost() ? "/host/dashboard.jsp" : "/customer/dashboard.jsp");
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>My Profile - EventSphere</title>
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
                <a href="${pageContext.request.contextPath}<%= dashboardPath %>" class="btn btn-outline">Dashboard</a>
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
                <p class="cust-eyebrow">Account settings</p>
                <h1><%= EscapeUtil.e(user.getFullName()) %></h1>
                <p class="cust-sub"><%= EscapeUtil.e(user.getEmail()) %> &middot; <%= EscapeUtil.e(user.getRole()) %></p>
            </div>
        </section>

        <% if (request.getAttribute("success") != null) { %>
            <div class="alert alert-success"><%= EscapeUtil.e(request.getAttribute("success")) %></div>
        <% } %>
        <% if (request.getAttribute("error") != null) { %>
            <div class="alert alert-error"><%= EscapeUtil.e(request.getAttribute("error")) %></div>
        <% } %>

        <div class="grid grid-2" style="margin-top:1.5rem;">
            <div class="card">
                <h2>Update Profile</h2>
                <form method="post" action="${pageContext.request.contextPath}/profile"><input type="hidden" name="_csrf" value="<%= com.eventsphere.util.EscapeUtil.e(session.getAttribute("eventsphere.csrf.token")) %>">
                    <%@ include file="/inc/csrf.jspf" %>
                    <input type="hidden" name="action" value="profile">
                    <div class="form-group">
                        <label for="fullName">Full Name</label>
                        <input type="text" id="fullName" name="fullName" required minlength="2" maxlength="100" value="<%= EscapeUtil.e(user.getFullName()) %>">
                    </div>
                    <div class="form-group">
                        <label>Email</label>
                        <input type="email" value="<%= EscapeUtil.e(user.getEmail()) %>" disabled>
                    </div>
                    <button type="submit" class="btn btn-primary">Save Profile</button>
                </form>
            </div>

            <div class="card">
                <h2>Change Password</h2>
                <form method="post" action="${pageContext.request.contextPath}/profile"><input type="hidden" name="_csrf" value="<%= com.eventsphere.util.EscapeUtil.e(session.getAttribute("eventsphere.csrf.token")) %>">
                    <%@ include file="/inc/csrf.jspf" %>
                    <input type="hidden" name="action" value="password">
                    <div class="form-group">
                        <label for="currentPassword">Current Password</label>
                        <input type="password" id="currentPassword" name="currentPassword" required>
                    </div>
                    <div class="form-group">
                        <label for="newPassword">New Password</label>
                        <input type="password" id="newPassword" name="newPassword" required minlength="6">
                    </div>
                    <div class="form-group">
                        <label for="confirmPassword">Confirm New Password</label>
                        <input type="password" id="confirmPassword" name="confirmPassword" required minlength="6">
                    </div>
                    <button type="submit" class="btn btn-primary">Update Password</button>
                </form>
            </div>
        </div>
    </main>
</body>
</html>
