package org.datavoice.recordingmanager.security;

import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.domain.UserRole;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Provides helpers for reading the authenticated user's role and agent identity.
 *
 * @author Brandon N
 */
@Component
@RequiredArgsConstructor
public class SecurityContextHelper {

    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Retrieves the authenticated username from the current security context.
     *
     * @return the username, or {@code null} when no username is available
     */
    public String getCurrentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getName() == null) {
            return null;
        }
        return auth.getName();
    }

    /**
     * Retrieves the user's role from the current authentication authorities.
     *
     * @return the current role, or {@code null} when no authority is available
     */
    public UserRole getCurrentUserRole() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getAuthorities().isEmpty()) {
            return null;
        }
        String role = auth.getAuthorities().iterator().next().getAuthority();
        // Remove "ROLE_" prefix
        if (role.startsWith("ROLE_")) {
            role = role.substring(5);
        }
        return UserRole.valueOf(role);
    }

    /**
     * Retrieves the agent identifier claim from the current authenticated token.
     *
     * @return the agent identifier, or {@code null} when authentication details are unavailable
     */
    public String getCurrentAgentId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth.getDetails() == null) {
            return null;
        }
        Object details = auth.getDetails();
        if (details instanceof WebSecurityDetails webDetails) {
            String token = webDetails.getToken();
            return jwtTokenProvider.getAgentIdFromToken(token);
        }
        return null;
    }

    /**
     * Checks whether the current authenticated user has the administrator role.
     *
     * @return {@code true} when the current user is an administrator
     */
    public boolean isAdmin() {
        return getCurrentUserRole() == UserRole.ADMIN;
    }

    /**
     * Checks whether the current authenticated user has the agent role.
     *
     * @return {@code true} when the current user is an agent
     */
    public boolean isAgent() {
        return getCurrentUserRole() == UserRole.AGENT;
    }
}
