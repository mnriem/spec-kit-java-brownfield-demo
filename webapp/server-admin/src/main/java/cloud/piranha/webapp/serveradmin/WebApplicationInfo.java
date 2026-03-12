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

/**
 * A view model representing a single deployed web application as seen by the
 * management console dashboard.
 *
 * <p>
 * Assembled by {@link DashboardServlet} from the live
 * {@code HttpWebApplicationServer} and passed as a request attribute to
 * {@code dashboard.jsp}.
 * </p>
 *
 * @param contextPath        the context path, e.g. {@code /myapp}.
 * @param servletContextName the display name from {@code web.xml}, or
 *                           {@code null} if not set (view layer falls back to
 *                           {@code contextPath}).
 * @param status             the current lifecycle status.
 * @param isSelf             {@code true} when this entry represents the
 *                           management console itself ({@code /piranha-server-admin}).
 * @author Manfred Riem (mriem@manorrock.com)
 */
public record WebApplicationInfo(
        String contextPath,
        String servletContextName,
        WebApplication.Status status,
        boolean isSelf) {

    /**
     * Management console own context path constant.
     */
    private static final String SELF_CONTEXT_PATH = "/piranha-server-admin";

    /**
     * Factory method: create a {@code WebApplicationInfo} from a live
     * {@link WebApplication} instance.
     *
     * @param webApplication the web application to describe.
     * @return a populated {@code WebApplicationInfo}.
     */
    public static WebApplicationInfo of(WebApplication webApplication) {
        String contextPath = webApplication.getContextPath();
        String servletContextName = webApplication.getServletContextName();
        WebApplication.Status status = webApplication.getStatus();
        boolean isSelf = SELF_CONTEXT_PATH.equals(contextPath);
        return new WebApplicationInfo(contextPath, servletContextName, status, isSelf);
    }
}
