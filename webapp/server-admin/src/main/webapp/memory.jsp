<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ page import="cloud.piranha.webapp.serveradmin.MemoryStats, java.time.ZoneId, java.time.format.DateTimeFormatter, java.util.Map" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Piranha Server Admin — Memory</title>
    <style>
        body { font-family: sans-serif; margin: 0; background: #f4f4f4; color: #333; }
        header { background: #0078d4; color: #fff; padding: 0.8rem 1.5rem; display: flex; align-items: center; justify-content: space-between; }
        header h1 { margin: 0; font-size: 1.2rem; }
        nav a { color: #fff; text-decoration: none; margin-left: 1.2rem; font-size: 0.9rem; }
        nav a:hover { text-decoration: underline; }
        main { padding: 1.5rem; }
        h2 { font-size: 1.1rem; margin-top: 0; }
        table { width: 100%; border-collapse: collapse; background: #fff; border-radius: 6px; overflow: hidden; box-shadow: 0 1px 4px rgba(0,0,0,0.1); margin-bottom: 1.5rem; }
        th { background: #e8f0fe; text-align: left; padding: 0.6rem 1rem; font-size: 0.875rem; color: #444; }
        td { padding: 0.6rem 1rem; border-top: 1px solid #eee; font-size: 0.875rem; }
        .warn-row td { background: #fff3cd; }
        .collected { font-size: 0.8rem; color: #777; margin-top: 0.5rem; }
        a.refresh-link { display: inline-block; margin-top: 0.5rem; font-size: 0.875rem; color: #0078d4; }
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
    <h2>JVM Memory Statistics</h2>

    <%
        MemoryStats stats = (MemoryStats) request.getAttribute("memoryStats");
        long MB = 1_048_576L;
    %>

    <table>
        <thead>
        <tr>
            <th>Pool</th>
            <th>Used (MB)</th>
            <th>Committed (MB)</th>
            <th>Max (MB)</th>
        </tr>
        </thead>
        <tbody>
        <tr class="<%= stats.heapWarning() ? "warn-row" : "" %>">
            <td>Heap <%= stats.heapWarning() ? "&#x26A0; High" : "" %></td>
            <td><%= String.format("%.1f", (double) stats.heapUsed() / MB) %></td>
            <td><%= String.format("%.1f", (double) stats.heapCommitted() / MB) %></td>
            <td><%= stats.heapMax() > 0 ? String.format("%.1f", (double) stats.heapMax() / MB) : "N/A" %></td>
        </tr>
        <tr>
            <td>Non-Heap</td>
            <td><%= String.format("%.1f", (double) stats.nonHeapUsed() / MB) %></td>
            <td><%= String.format("%.1f", (double) stats.nonHeapCommitted() / MB) %></td>
            <td>N/A</td>
        </tr>
        </tbody>
    </table>

    <h2>Garbage Collectors</h2>
    <table>
        <thead>
        <tr>
            <th>Collector</th>
            <th>Collection Count</th>
        </tr>
        </thead>
        <tbody>
        <% if (stats.gcCounts().isEmpty()) { %>
        <tr><td colspan="2" style="color:#777; font-style:italic">No GC data available.</td></tr>
        <% } else {
            for (Map.Entry<String, Long> entry : stats.gcCounts().entrySet()) { %>
        <tr>
            <td><%= entry.getKey() %></td>
            <td><%= entry.getValue() %></td>
        </tr>
        <% } } %>
        </tbody>
    </table>

    <%
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z").withZone(ZoneId.systemDefault());
    %>
    <p class="collected">Collected at: <%= fmt.format(stats.collectedAt()) %></p>
    <a class="refresh-link" href="<%= request.getContextPath() %>/memory">&#x21BB; Refresh</a>
</main>
</body>
</html>
