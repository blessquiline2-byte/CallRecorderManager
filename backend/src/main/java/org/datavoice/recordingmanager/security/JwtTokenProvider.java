package org.datavoice.recordingmanager.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Creates and validates JWTs used for stateless application authentication.
 *
 * @author Brandon N
 */
@Component
public class JwtTokenProvider {

    private final SecretKey key;
    private final long expirationMs;

    /**
     * Creates a token provider using the configured signing secret and token lifetime.
     *
     * @param secret secret key material used to sign tokens
     * @param expirationMs token lifetime in milliseconds
     */
    public JwtTokenProvider(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-ms}") long expirationMs) {
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationMs = expirationMs;
    }

    /**
     * Creates a signed token containing the user's identity and authorization claims.
     *
     * @param username authenticated username
     * @param role user's role
     * @param agentId user's agent identifier, if applicable
     * @return the compact signed JWT
     */
    public String generateToken(String username, String role, String agentId) {
        Date now = new Date();
        Date expiryDate = new Date(now.getTime() + expirationMs);

        return Jwts.builder()
                .subject(username)
                .claim("role", role)
                .claim("agentId", agentId)
                .issuedAt(now)
                .expiration(expiryDate)
                .signWith(key)
                .compact();
    }

    /**
     * Extracts the subject username from a signed token.
     *
     * @param token compact signed JWT
     * @return the username stored as the token subject
     */
    public String getUsernameFromToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    /**
     * Extracts the role claim from a signed token.
     *
     * @param token compact signed JWT
     * @return the role claim
     */
    public String getRoleFromToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .get("role", String.class);
    }

    /**
     * Extracts the agent identifier claim from a signed token.
     *
     * @param token compact signed JWT
     * @return the agent identifier claim, or {@code null} if it is absent
     */
    public String getAgentIdFromToken(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .get("agentId", String.class);
    }

    /**
     * Checks whether a token is correctly signed and can be parsed.
     *
     * @param token compact JWT to validate
     * @return {@code true} when the token is valid; otherwise {@code false}
     */
    public boolean validateToken(String token) {
        try {
            Jwts.parser()
                    .verifyWith(key)
                    .build()
                    .parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
