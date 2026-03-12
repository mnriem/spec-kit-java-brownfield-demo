<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Piranha Server Admin — Deploy</title>
    <style>
        body { font-family: sans-serif; margin: 0; background: #f4f4f4; color: #333; }
        header { background: #0078d4; color: #fff; padding: 0.8rem 1.5rem; display: flex; align-items: center; justify-content: space-between; }
        header h1 { margin: 0; font-size: 1.2rem; }
        nav a { color: #fff; text-decoration: none; margin-left: 1.2rem; font-size: 0.9rem; }
        nav a:hover { text-decoration: underline; }
        main { padding: 1.5rem; max-width: 640px; }
        h2 { font-size: 1.1rem; margin-top: 0; }
        .alert { padding: 0.6rem 1rem; border-radius: 4px; margin-bottom: 1rem; font-size: 0.875rem; }
        .alert-error { background: #fce4e4; border: 1px solid #f9a0a0; color: #a00; }
        .form-group { margin-bottom: 1rem; }
        label { display: block; font-size: 0.875rem; font-weight: bold; margin-bottom: 0.3rem; }
        input[type="text"], input[type="file"] { width: 100%; box-sizing: border-box; padding: 0.4rem 0.6rem; border: 1px solid #ccc; border-radius: 4px; font-size: 0.875rem; }
        .hint { font-size: 0.8rem; color: #777; margin-top: 0.2rem; }
        .btn-primary { background: #0078d4; color: #fff; border: none; padding: 0.5rem 1.2rem; border-radius: 4px; font-size: 0.875rem; cursor: pointer; }
        .btn-primary:hover { background: #005fa3; }
        .card { background: #fff; padding: 1.2rem; border-radius: 6px; box-shadow: 0 1px 4px rgba(0,0,0,0.1); }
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
    <h2>Deploy Web Application</h2>

    <% String error = request.getParameter("error"); %>
    <% if ("notwar".equals(error)) { %>
    <div class="alert alert-error">The uploaded file is not a valid WAR file. Please select a file with a <code>.war</code> extension.</div>
    <% } else if ("duplicate".equals(error)) { %>
    <div class="alert alert-error">A web application is already deployed at that context path. Please choose a different context path or undeploy the existing application first.</div>
    <% } else if ("invalid-contextpath".equals(error)) { %>
    <div class="alert alert-error">The context path is invalid. It must start with <code>/</code> and contain no whitespace.</div>
    <% } else if ("failed".equals(error)) { %>
    <div class="alert alert-error">Deployment failed. Check the server logs for more details.</div>
    <% } %>

    <div class="card">
        <form method="POST" action="<%= request.getContextPath() %>/deploy" enctype="multipart/form-data">
            <div class="form-group">
                <label for="contextPath">Context Path</label>
                <input type="text" id="contextPath" name="contextPath"
                       placeholder="/myapp" required
                       pattern="^/\S+$"
                       title="Must start with / and contain no whitespace">
                <div class="hint">Example: <code>/myapp</code></div>
            </div>
            <div class="form-group">
                <label for="warFile">WAR File</label>
                <input type="file" id="warFile" name="warFile" accept=".war" required>
                <div class="hint">Maximum upload size: 100 MB</div>
            </div>
            <button type="submit" class="btn-primary">Deploy</button>
        </form>
    </div>
</main>
</body>
</html>
