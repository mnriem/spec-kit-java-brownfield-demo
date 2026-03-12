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
import jakarta.servlet.http.Part;
import java.util.Collection;

/**
 * Validated request data for a WAR deployment operation.
 *
 * @param contextPath the desired context path (e.g. {@code /myapp})
 * @param warFile     the uploaded WAR file part
 */
public record DeployRequest(String contextPath, Part warFile) {

    /**
     * Validates this deploy request against the given set of currently
     * deployed applications.
     *
     * @param existing the currently deployed web applications
     * @return {@code null} when valid; otherwise a short error token
     *         ({@code "invalid-contextpath"}, {@code "notwar"}, or
     *         {@code "duplicate"})
     */
    public String validationError(Collection<WebApplication> existing) {
        if (contextPath == null || contextPath.isBlank()) {
            return "invalid-contextpath";
        }
        if (!contextPath.startsWith("/")) {
            return "invalid-contextpath";
        }
        for (int i = 0; i < contextPath.length(); i++) {
            if (Character.isWhitespace(contextPath.charAt(i))) {
                return "invalid-contextpath";
            }
        }
        if (warFile == null || warFile.getSize() == 0) {
            return "notwar";
        }
        String filename = warFile.getSubmittedFileName();
        if (filename == null || !filename.toLowerCase().endsWith(".war")) {
            return "notwar";
        }
        for (WebApplication wa : existing) {
            if (contextPath.equals(wa.getContextPath())) {
                return "duplicate";
            }
        }
        return null;
    }
}
