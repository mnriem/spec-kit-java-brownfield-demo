/*
 * Copyright (c) 2002-2025 Manorrock.com. All Rights Reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 *   1. Redistributions of source code must retain the above copyright notice,
 *      this list of conditions and the following disclaimer.
 *   2. Redistributions in binary form must reproduce the above copyright
 *      notice, this list of conditions and the following disclaimer in the
 *      documentation and/or other materials provided with the distribution.
 *   3. Neither the name of the copyright holder nor the names of its
 *      contributors may be used to endorse or promote products derived from
 *      this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 */
package cloud.piranha.webapp.serveradmin;

import cloud.piranha.core.api.PiranhaConfiguration;
import cloud.piranha.multi.MultiPiranha;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.lang.System.Logger;
import static java.lang.System.Logger.Level.WARNING;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;

/**
 * Handles administrator login and logout for the management console.
 *
 * <p>
 * GET renders {@code login.jsp}. POST validates the submitted credentials
 * against the SHA-256 hash stored in {@code PiranhaConfiguration} under
 * {@code admin.username} / {@code admin.password.hash}. On success a
 * session is created with {@code admin.authenticated = true} and the client
 * is redirected to the dashboard. On failure a redirect is sent to
 * {@code /login?error=1}. A GET to {@code /logout} invalidates the current
 * session and redirects to the login page.
 * </p>
 *
 * @author Manfred Riem (mriem@manorrock.com)
 */
public class LoginServlet extends HttpServlet {

    /** Serial version UID. */
    private static final long serialVersionUID = 1L;

    /**
     * Stores the logger.
     */
    private static final Logger LOGGER = System.getLogger(LoginServlet.class.getName());

    /**
     * Default admin username used when no configuration key is present.
     */
    private static final String DEFAULT_USERNAME = "admin";

    /**
     * SHA-256 hex of the string {@code "password"} — used as the default
     * credential when {@code admin.password.hash} is not configured.
     */
    private static final String DEFAULT_PASSWORD_HASH =
            "5e884898da28047151d0e56f8dc6292773603d0d6aabbdd62a11ef721d1542d8";

    /**
     * Renders the login form ({@code login.jsp}) or handles logout on
     * GET {@code /logout}.
     *
     * @param request  the HTTP request.
     * @param response the HTTP response.
     * @throws ServletException if a servlet error occurs.
     * @throws IOException      if an I/O error occurs.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        if ("/logout".equals(request.getServletPath())) {
            handleLogout(request, response);
            return;
        }
        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }

    /**
     * Handles credential submission.
     *
     * <p>
     * Reads {@code username} and {@code password} form parameters, hashes the
     * password with SHA-256, and compares against the stored hash. On success
     * sets {@code admin.authenticated = true} in a new session and redirects
     * to the dashboard; on failure redirects to {@code /login?error=1}.
     * </p>
     *
     * @param request  the HTTP request.
     * @param response the HTTP response.
     * @throws ServletException if a servlet error occurs.
     * @throws IOException      if an I/O error occurs.
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        String username = request.getParameter("username");
        String password = request.getParameter("password");

        String configUsername = DEFAULT_USERNAME;
        String configPasswordHash = DEFAULT_PASSWORD_HASH;

        MultiPiranha server = MultiPiranha.getInstance();
        if (server != null) {
            PiranhaConfiguration config = server.getConfiguration();
            String cfgUser = config.getString("admin.username");
            String cfgHash = config.getString("admin.password.hash");
            if (cfgUser != null) {
                configUsername = cfgUser;
            }
            if (cfgHash != null) {
                configPasswordHash = cfgHash;
            }
        }

        String submittedHash = sha256Hex(password != null ? password : "");

        if (configUsername.equals(username) && configPasswordHash.equals(submittedHash)) {
            HttpSession session = request.getSession(true);
            session.setAttribute(LoginFilter.SESSION_ATTR_AUTHENTICATED, Boolean.TRUE);
            session.setAttribute("admin.username", username);
            LOGGER.log(System.Logger.Level.INFO,
                    "Admin login success: user={0} at={1}", username, Instant.now());
            response.sendRedirect(request.getContextPath() + "/");
        } else {
            LOGGER.log(WARNING, "Admin login failure: user={0} at={1}", username, Instant.now());
            response.sendRedirect(request.getContextPath() + "/login?error=1");
        }
    }

    /**
     * Invalidates the current session and redirects to the login page.
     *
     * @param request  the HTTP request.
     * @param response the HTTP response.
     * @throws IOException if an I/O error occurs.
     */
    private void handleLogout(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String adminUsername = null;
        HttpSession session = request.getSession(false);
        if (session != null) {
            adminUsername = (String) session.getAttribute("admin.username");
            session.invalidate();
        }
        LOGGER.log(System.Logger.Level.INFO,
                "Admin logout: user={0} at={1}", adminUsername, Instant.now());
        response.sendRedirect(request.getContextPath() + "/login");
    }

    /**
     * Returns the lowercase hex-encoded SHA-256 digest of the given string
     * encoded as UTF-8.
     *
     * @param input the input string.
     * @return lowercase hex SHA-256 digest.
     */
    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hashBytes.length * 2);
            for (byte b : hashBytes) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException nsae) {
            throw new IllegalStateException("SHA-256 not available", nsae);
        }
    }
}
