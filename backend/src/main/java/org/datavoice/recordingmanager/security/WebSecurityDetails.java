package org.datavoice.recordingmanager.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;

/**
 * Carries the request JWT alongside Spring Security authentication details.
 *
 * @author Brandon N
 */
public class WebSecurityDetails extends WebAuthenticationDetailsSource {

    private final String token;

    /**
     * Creates request authentication details and retains the bearer token for later claim access.
     *
     * @param request HTTP request supplying the inherited authentication details
     * @param token bearer token associated with the authentication
     */
    public WebSecurityDetails(HttpServletRequest request, String token) {
        super();
        this.token = token;
    }

    /**
     * Returns the bearer token retained for this authentication.
     *
     * @return the bearer token
     */
    public String getToken() {
        return token;
    }
}
