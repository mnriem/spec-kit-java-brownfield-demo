<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="java.util.List, cloud.piranha.webapp.serveradmin.WebApplicationInfo, cloud.piranha.core.api.WebApplication" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Piranha Server Admin — Dashboard</title>
    <style>
        body { font-family: sans-serif; margin: 0; background: #f4f4f4; color: #333; }
        header { background: #0078d4; color: #fff; padding: 0.8rem 1.5rem; display: flex; align-items: center; justify-content: space-between; }
        header h1 { margin: 0; font-size: 1.2rem; }
        nav a { color: #fff; text-decoration: none; margin-left: 1.2rem; font-size: 0.9rem; }
        nav a:hover { text-decoration: underline; }
        main { padding: 1.5rem; }
        h2 { font-size: 1.1rem; margin-top: 0; }
        .alert { padding: 0.6rem 1rem; border-radius: 4px; margin-bottom: 1rem; font-size: 0.875rem; }
        .alert-error { background: #fce4e4; border: 1px solid #f9a0a0; color: #a00; }
        table { width: 100%; border-collapse: collapse; background: #fff; border-radius: 6px; overflow: hidden; box-shadow: 0 1px 4px rgba(0,0,0,0.1); }
        th { background: #e8f0fe; text-align: left; padding: 0.6rem 1rem; font-size: 0.875rem; color: #444; }
        td { padding: 0.6rem 1rem; border-top: 1px solid #eee; font-size: 0.875rem; vertical-align: middle; }
        .status-running { color: #1a7f37; font-weight: bold; }
        .status-stopped { color: #777; }
        .status-error { color: #c63; font-weight: bold; }
        .btn { display: inline-block; padding: 0.3rem 0.8rem; border: none; border-radius: 3px; font-size: 0.8rem; cursor: pointer; }
        .btn-start { background: #1a7f37; color: #fff; }
        .btn-start:hover { background: #145d28; }
        .btn-stop { background: #d73a49; color: #fff; }
        .btn-stop:hover { background: #a8262e; }
        .btn-danger { background: #6f42c1; color: #fff; }
        .btn-danger:hover { background: #5a31a1; }
        .btn:disabled, button:disabled { opacity: 0.45; cursor: not-allowed; }
        .empty-msg { color: #777; font-style: italic; padding: 1rem 0; }
    </style>
</head>
<body>
<header>
    <h1>Piranha Server Admin</h1>
    <nav>
        <a href="<%= request.getContextPath() %>/">Dashboard</a>
        <a href="<%= request.getContextPath() %>/memory">Memory</a>
        <a href="<%= request.getContextPath() %>/deploy">Deploy</a>
        <a href="<%= request.getContextPath() %>/logout">Logout</a>
    </nav>
</header>
<main>
    <h2>Deployed Applications</h2>

    <% if ("start".equals(request.getParameter("error"))) { %>
    <div class="alert alert-error">Failed to start the application. Check the server logs for details.</div>
    <% } %>
    <% if ("stop".equals(request.getParameter("error"))) { %>
    <div class="alert alert-error">Failed to stop the application. Check the server logs for details.</div>
    <% } %>
    <% if ("undeploy".equals(request.getParameter("error"))) { %>
    <div class="alert alert-error">Failed to undeploy the application. Check the server logs for details.</div>
    <% } %>
    <% if ("self".equals(request.getParameter("error"))) { %>
    <div class="alert alert-error">The management console cannot undeploy itself.</div>
    <% } %>

    <%
        @SuppressWarnings("unchecked")
        List<WebApplicationInfo> webApplications = (List<WebApplicationInfo>) request.getAttribute("webApplications");
    %>

    <% if (webApplications == null || webApplications.isEmpty()) { %>
    <p class="empty-msg">No web applications are deployed on this server.</p>
    <% } else { %>
    <table>
        <thead>
        <tr>
            <th>Context Path</th>
            <th>Name</th>
            <th>Status</th>
            <th>Actions</th>
        </tr>
        </thead>
        <tbody>
        <% for (WebApplicationInfo app : webApplications) {
            String statusClass = "status-stopped";
            String statusLabel = "Stopped";
            if (app.status() == WebApplication.Status.SERVICING) {
                statusClass = "status-running";
                statusLabel = "Running";
            } else if (app.status() == WebApplication.Status.ERROR) {
                statusClass = "status-error";
                statusLabel = "ERROR";
            }
            String displayName = (app.servletContextName() != null && !app.servletContextName().isBlank())
                ? app.servletContextName() : app.contextPath();
            boolean isRunning = app.status() == WebApplication.Status.SERVICING;
        %>
        <tr>
            <td><code><%= app.contextPath() %></code></td>
            <td><%= displayName %></td>
            <td class="<%= statusClass %>"><%= statusLabel %></td>
            <td>
                <form method="POST" action="<%= request.getContextPath() %>/apps/start" style="display:inline">
                    <input type="hidden" name="contextPath" value="<%= app.contextPath() %>">
                    <button class="btn btn-start" <%= isRunning ? "disabled" : "" %>>Start</button>
                </form>
                <form method="POST" action="<%= request.getContextPath() %>/apps/stop" style="display:inline">
                    <input type="hidden" name="contextPath" value="<%= app.contextPath() %>">
                    <button class="btn btn-stop" <%= !isRunning ? "disabled" : "" %>>Stop</button>
                </form>
                <% if (!app.isSelf()) { %>
                <form method="POST" action="<%= request.getContextPath() %>/undeploy" style="display:inline"
                      onsubmit="return confirm('Undeploy <%= app.contextPath() %>? This will delete the WAR file and all expanded files.');">
                    <input type="hidden" name="contextPath" value="<%= app.contextPath() %>">
                    <input type="hidden" name="confirm" value="yes">
                    <button class="btn btn-danger">Undeploy</button>
                </form>
                <% } else { %>
                <button class="btn btn-danger" disabled title="The management console cannot undeploy itself">Undeploy</button>
                <% } %>
            </td>
        </tr>
        <% } %>
        </tbody>
    </table>
    <% } %>
</main>
</body>
</html>
