<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Piranha Server Admin — Login</title>
    <style>
        body { font-family: sans-serif; background: #f4f4f4; display: flex; justify-content: center; align-items: center; height: 100vh; margin: 0; }
        .login-box { background: #fff; padding: 2rem; border-radius: 6px; box-shadow: 0 2px 8px rgba(0,0,0,0.15); width: 100%; max-width: 360px; }
        h1 { font-size: 1.4rem; margin: 0 0 1.5rem; color: #333; }
        label { display: block; font-size: 0.875rem; color: #555; margin-bottom: 0.25rem; }
        input[type="text"], input[type="password"] { width: 100%; box-sizing: border-box; padding: 0.5rem; border: 1px solid #ccc; border-radius: 4px; font-size: 1rem; margin-bottom: 1rem; }
        button { width: 100%; padding: 0.6rem; background: #0078d4; color: #fff; border: none; border-radius: 4px; font-size: 1rem; cursor: pointer; }
        button:hover { background: #005fa3; }
        .alert { background: #fce4e4; border: 1px solid #f9a0a0; color: #a00; padding: 0.6rem 0.9rem; border-radius: 4px; margin-bottom: 1rem; font-size: 0.875rem; }
        .alert.warn { background: #fff3cd; border-color: #ffc107; color: #856404; }
    </style>
</head>
<body>
<div class="login-box">
    <h1>Piranha Server Admin</h1>

    <% if ("1".equals(request.getParameter("error"))) { %>
    <div class="alert">Invalid username or password. Please try again.</div>
    <% } %>

    <% if ("1".equals(request.getParameter("expired"))) { %>
    <div class="alert warn">Your session has expired. Please log in again.</div>
    <% } %>

    <form method="POST" action="<%= request.getContextPath() %>/login">
        <label for="username">Username</label>
        <input type="text" id="username" name="username" autocomplete="username" required>

        <label for="password">Password</label>
        <input type="password" id="password" name="password" autocomplete="current-password" required>

        <button type="submit">Log In</button>
    </form>
</div>
</body>
</html>
