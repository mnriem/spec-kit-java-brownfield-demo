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

import cloud.piranha.multi.MultiPiranha;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.lang.System.Logger;
import static java.lang.System.Logger.Level.INFO;
import static java.lang.System.Logger.Level.WARNING;

/**
 * Handles undeployment of web applications.
 *
 * <p>
 * Accepts POST requests with a {@code contextPath} parameter and a
 * {@code confirm=yes} guard parameter. Refuses to undeploy the management
 * console itself ({@code /piranha-server-admin}). On success the client is
 * redirected to the dashboard; on error a query parameter encodes the
 * failure reason.
 * </p>
 */
public class UndeployServlet extends HttpServlet {

    /** Serial version UID. */
    private static final long serialVersionUID = 1L;

    /** Context path of this management console — cannot be undeployed. */
    private static final String SELF_CONTEXT_PATH = "/piranha-server-admin";

    /** Logger. */
    private static final Logger LOGGER = System.getLogger(UndeployServlet.class.getName());

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        MultiPiranha server = MultiPiranha.getInstance();
        if (server == null) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE,
                    "Piranha server is not running");
            return;
        }

        String contextPath = request.getParameter("contextPath");
        String confirm = request.getParameter("confirm");

        if (SELF_CONTEXT_PATH.equals(contextPath)) {
            response.sendRedirect(request.getContextPath() + "/?error=self");
            return;
        }

        if (!"yes".equals(confirm)) {
            response.sendRedirect(request.getContextPath() + "/");
            return;
        }

        String adminUser = (String) request.getSession().getAttribute("admin.username");
        LOGGER.log(INFO, "Undeploy requested by [{0}] for context path: {1}",
                adminUser != null ? adminUser : "unknown", contextPath);

        try {
            server.undeployWebApplication(contextPath);
        } catch (Exception e) {
            LOGGER.log(WARNING, "Failed to undeploy web application at " + contextPath, e);
            response.sendRedirect(request.getContextPath() + "/?error=undeploy");
            return;
        }

        LOGGER.log(INFO, "Successfully undeployed web application at [{0}]", contextPath);
        response.sendRedirect(request.getContextPath() + "/");
    }
}
