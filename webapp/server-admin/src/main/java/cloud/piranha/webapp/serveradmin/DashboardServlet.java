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
import java.util.Comparator;
import java.util.List;

/**
 * Renders the application dashboard.
 *
 * <p>
 * GET handler that retrieves all deployed web applications from
 * {@link MultiPiranha#getInstance()}, converts them to
 * {@link WebApplicationInfo} view model objects, sorts them by context path,
 * and forwards to {@code dashboard.jsp}.
 * </p>
 *
 * <p>
 * Returns HTTP 503 if the server is not yet initialised.
 * </p>
 *
 * @author Manfred Riem (mriem@manorrock.com)
 */
public class DashboardServlet extends HttpServlet {

    /** Serial version UID. */
    private static final long serialVersionUID = 1L;

    /**
     * Builds the application list and forwards to {@code dashboard.jsp}.
     *
     * @param request  the HTTP request.
     * @param response the HTTP response.
     * @throws ServletException if a servlet error occurs.
     * @throws IOException      if an I/O error occurs.
     */
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        MultiPiranha server = MultiPiranha.getInstance();
        if (server == null) {
            response.sendError(HttpServletResponse.SC_SERVICE_UNAVAILABLE, "Server not initialized");
            return;
        }

        List<WebApplicationInfo> webApplications = server.getWebApplications()
                .stream()
                .map(WebApplicationInfo::of)
                .sorted(Comparator.comparing(WebApplicationInfo::contextPath))
                .toList();

        request.setAttribute("webApplications", webApplications);
        request.getRequestDispatcher("/dashboard.jsp").forward(request, response);
    }
}
