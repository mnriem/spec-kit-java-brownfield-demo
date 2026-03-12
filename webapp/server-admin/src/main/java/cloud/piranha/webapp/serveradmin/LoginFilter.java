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

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Servlet filter that gates every request to the management console behind an
 * authenticated HTTP session.
 *
 * <p>
 * Requests to {@code /login} and {@code /logout} pass through unconditionally.
 * All other requests are checked for the session attribute
 * {@code admin.authenticated}; if absent (or the session has expired), the
 * client is redirected to the login page.
 * </p>
 *
 * @author Manfred Riem (mriem@manorrock.com)
 */
public class LoginFilter implements Filter {

    /**
     * Session attribute key that indicates a successfully authenticated admin.
     */
    static final String SESSION_ATTR_AUTHENTICATED = "admin.authenticated";

    /**
     * No-op initializer.
     *
     * @param filterConfig the filter configuration object.
     * @throws ServletException if a servlet error occurs.
     */
    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // no-op
    }

    /**
     * Inspects the session for the authenticated flag and either allows the
     * request to proceed or redirects to the login page.
     *
     * @param request  the servlet request.
     * @param response the servlet response.
     * @param chain    the filter chain.
     * @throws IOException      if an I/O error occurs.
     * @throws ServletException if a servlet error occurs.
     */
    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest httpRequest = (HttpServletRequest) request;
        HttpServletResponse httpResponse = (HttpServletResponse) response;

        String servletPath = httpRequest.getServletPath();

        if ("/login".equals(servletPath) || "/logout".equals(servletPath)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = httpRequest.getSession(false);
        if (session != null && Boolean.TRUE.equals(session.getAttribute(SESSION_ATTR_AUTHENTICATED))) {
            chain.doFilter(request, response);
            return;
        }

        String loginUrl = httpRequest.getContextPath() + "/login";
        if (session != null) {
            // session exists but not authenticated — treat as expired
            httpResponse.sendRedirect(loginUrl + "?expired=1");
        } else {
            httpResponse.sendRedirect(loginUrl);
        }
    }

    /**
     * No-op destroy.
     */
    @Override
    public void destroy() {
        // no-op
    }
}
