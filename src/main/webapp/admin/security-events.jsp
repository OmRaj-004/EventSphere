<%@ page contentType="text/html; charset=UTF-8" language="java" %>
<%@ page import="java.util.List,com.eventsphere.dao.AuthSecurityEventDAO,com.eventsphere.util.EscapeUtil" %>
<%
    if (!"ADMIN".equals(session.getAttribute("userRole"))) {
        response.sendError(403);
        return;
    }
    List<AuthSecurityEventDAO.EventRow> events = new AuthSecurityEventDAO().getRecentEvents(100);
%>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Security Events - EventSphere</title>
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
                <a href="${pageContext.request.contextPath}/admin/dashboard.jsp" class="btn btn-outline">Dashboard</a>
                <a href="${pageContext.request.contextPath}/admin/analytics.jsp" class="btn btn-outline">Analytics</a>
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
                <p class="an-eyebrow">Authentication monitoring</p>
                <h1>Security Events</h1>
                <p class="an-sub">Recent authentication risk and rate-limit events (hashed identifiers only).</p>
            </div>
        </div>
        <section class="card" style="margin-top:1.5rem;">
            <% if (events.isEmpty()) { %>
                <div class="alert alert-info">No security events recorded yet (or run <code>sql/migrations/V1__auth_security_events.sql</code>).</div>
            <% } else { %>
                <div class="cust-table-scroll">
                    <table class="cust-table">
                        <thead>
                            <tr>
                                <th>Time</th>
                                <th>Event Type</th>
                                <th>Risk Level</th>
                                <th>Score</th>
                                <th>Action Taken</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% for (AuthSecurityEventDAO.EventRow row : events) { %>
                                <tr>
                                    <td><%= EscapeUtil.e(row.createdAt) %></td>
                                    <td><strong><%= EscapeUtil.e(row.eventType) %></strong></td>
                                    <td><%= EscapeUtil.e(row.riskLevel) %></td>
                                    <td><%= row.riskScore %></td>
                                    <td><%= EscapeUtil.e(row.actionTaken) %></td>
                                </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
            <% } %>
        </section>
    </main>
</body>
</html>
