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
import jakarta.servlet.http.Part;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.lang.System.Logger;
import static java.lang.System.Logger.Level.INFO;
import static java.lang.System.Logger.Level.WARNING;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Handles WAR file deployment.
 *
 * <p>
 * GET requests render the deploy form ({@code deploy.jsp}). POST requests
 * (multipart) accept a {@code contextPath} parameter and a {@code warFile}
 * file part, validate the upload, persist the WAR to the webApps directory,
 * and trigger a live deployment via
 * {@link MultiPiranha#deployWebApplication(File, String)}.
 * </p>
 */
public class DeployServlet extends HttpServlet {

    /** Serial version UID. */
    private static final long serialVersionUID = 1L;

    /** Logger. */
    private static final Logger LOGGER = System.getLogger(DeployServlet.class.getName());

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/deploy.jsp").forward(request, response);
    }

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
        Part warPart;
        try {
            warPart = request.getPart("warFile");
        } catch (Exception e) {
            LOGGER.log(WARNING, "Failed to read multipart upload", e);
            response.sendRedirect(request.getContextPath() + "/deploy?error=failed");
            return;
        }

        DeployRequest deployRequest = new DeployRequest(contextPath, warPart);
        String validationError = deployRequest.validationError(
                server.getWebApplications());

        if ("invalid-contextpath".equals(validationError)) {
            response.sendRedirect(request.getContextPath() + "/deploy?error=invalid-contextpath");
            return;
        }
        if ("notwar".equals(validationError)) {
            response.sendRedirect(request.getContextPath() + "/deploy?error=notwar");
            return;
        }
        if ("duplicate".equals(validationError)) {
            response.sendRedirect(request.getContextPath() + "/deploy?error=duplicate");
            return;
        }

        String stripped = contextPath.startsWith("/") ? contextPath.substring(1) : contextPath;
        File webAppsDir = server.getWebAppsDirectory();
        File warDest = new File(webAppsDir, stripped + ".war");

        try (InputStream in = warPart.getInputStream()) {
            Files.copy(in, warDest.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            LOGGER.log(WARNING, "Failed to save WAR file for context path: " + contextPath, e);
            response.sendRedirect(request.getContextPath() + "/deploy?error=failed");
            return;
        }

        String adminUser = (String) request.getSession().getAttribute("admin.username");
        LOGGER.log(INFO, "Deploy requested by [{0}] for context path: {1}",
                adminUser != null ? adminUser : "unknown", contextPath);

        Throwable deployError = server.deployWebApplication(warDest, contextPath);
        if (deployError != null) {
            LOGGER.log(WARNING, "Deployment failed for context path: " + contextPath, deployError);
            response.sendRedirect(request.getContextPath() + "/deploy?error=failed");
            return;
        }

        LOGGER.log(INFO, "Successfully deployed [{0}] at [{1}]",
                warPart.getSubmittedFileName(), contextPath);
        response.sendRedirect(request.getContextPath() + "/");
    }
}
