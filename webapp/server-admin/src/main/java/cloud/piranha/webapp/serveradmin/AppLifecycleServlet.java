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

import cloud.piranha.core.api.WebApplication;
import cloud.piranha.multi.MultiPiranha;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.System.Logger;
import static java.lang.System.Logger.Level.INFO;
import java.time.Instant;

/**
 * Handles start and stop lifecycle actions for deployed web applications.
 *
 * <p>
 * POST {@code /apps/start} and POST {@code /apps/stop} read the
 * {@code contextPath} form parameter, locate the matching
 * {@link WebApplication}, and call {@code start()} or {@code stop()}
 * respectively. If the application is already in the target state the
 * operation is a no-op. On success the client is redirected to the dashboard;
 * on failure to {@code /?error=start} or {@code /?error=stop}.
 * </p>
 *
 * @author Manfred Riem (mriem@manorrock.com)
 */
public class AppLifecycleServlet extends HttpServlet {

    /** Serial version UID. */
    private static final long serialVersionUID = 1L;

    /**
     * Stores the logger.
     */
    private static final Logger LOGGER = System.getLogger(AppLifecycleServlet.class.getName());

    /**
     * Dispatches start or stop based on request path.
     *
     * @param request  the HTTP request.
     * @param response the HTTP response.
     * @throws ServletException if a servlet error occurs.
     * @throws IOException      if an I/O error occurs.
     */
    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        MultiPiranha server = MultiPiranha.getInstance();
        if (server == null) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Server not initialized");
            return;
        }

        String contextPath = request.getParameter("contextPath");
        WebApplication webApplication = findWebApplication(server, contextPath);

        if (webApplication == null) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String servletPath = request.getServletPath();
        String adminUsername = (String) request.getSession(false).getAttribute("admin.username");

        if ("/apps/start".equals(servletPath)) {
            handleStart(request, response, webApplication, contextPath, adminUsername);
        } else {
            handleStop(request, response, webApplication, contextPath, adminUsername);
        }
    }

    /**
     * Starts the given web application if it is not already servicing requests.
     *
     * @param request       the HTTP request.
     * @param response      the HTTP response.
     * @param webApplication the target web application.
     * @param contextPath   context path for logging.
     * @param adminUsername username of the acting administrator.
     * @throws IOException if an I/O error occurs.
     */
    private void handleStart(HttpServletRequest request, HttpServletResponse response,
            WebApplication webApplication, String contextPath, String adminUsername)
            throws IOException {

        try {
            if (webApplication.getStatus() != WebApplication.Status.SERVICING) {
                webApplication.start();
                LOGGER.log(INFO, "Admin start: user={0} target={1} at={2}", adminUsername, contextPath, Instant.now());
            } else {
                LOGGER.log(INFO, "Admin start (no-op, already SERVICING): user={0} target={1}", adminUsername, contextPath);
            }
            response.sendRedirect(request.getContextPath() + "/");
        } catch (Exception e) {
            LOGGER.log(System.Logger.Level.WARNING,
                    "Admin start failed: user={0} target={1} at={2}", adminUsername, contextPath, Instant.now());
            response.sendRedirect(request.getContextPath() + "/?error=start");
        }
    }

    /**
     * Stops the given web application if it is currently servicing requests.
     *
     * @param request       the HTTP request.
     * @param response      the HTTP response.
     * @param webApplication the target web application.
     * @param contextPath   context path for logging.
     * @param adminUsername username of the acting administrator.
     * @throws IOException if an I/O error occurs.
     */
    private void handleStop(HttpServletRequest request, HttpServletResponse response,
            WebApplication webApplication, String contextPath, String adminUsername)
            throws IOException {

        try {
            if (webApplication.getStatus() == WebApplication.Status.SERVICING) {
                webApplication.stop();
                LOGGER.log(INFO, "Admin stop: user={0} target={1} at={2}", adminUsername, contextPath, Instant.now());
            } else {
                LOGGER.log(INFO, "Admin stop (no-op, not SERVICING): user={0} target={1}", adminUsername, contextPath);
            }
            response.sendRedirect(request.getContextPath() + "/");
        } catch (Exception e) {
            LOGGER.log(System.Logger.Level.WARNING,
                    "Admin stop failed: user={0} target={1} at={2}", adminUsername, contextPath, Instant.now());
            response.sendRedirect(request.getContextPath() + "/?error=stop");
        }
    }

    /**
     * Looks up the web application registered under the given context path.
     *
     * @param server      the Piranha server to search.
     * @param contextPath the context path to look up.
     * @return the matching {@link WebApplication}, or {@code null} if not found.
     */
    private static WebApplication findWebApplication(MultiPiranha server, String contextPath) {
        if (contextPath == null) {
            return null;
        }
        return server.getWebApplications()
                .stream()
                .filter(app -> contextPath.equals(app.getContextPath()))
                .findFirst()
                .orElse(null);
    }
}
