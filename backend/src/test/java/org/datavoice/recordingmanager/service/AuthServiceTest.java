package org.datavoice.recordingmanager.service;

import org.datavoice.recordingmanager.domain.UserRole;
import org.datavoice.recordingmanager.dto.LoginRequest;
import org.datavoice.recordingmanager.entity.User;
import org.datavoice.recordingmanager.repository.UserRepository;
import org.datavoice.recordingmanager.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

/**
 * Verifies login behavior and authentication failures in the auth service.
 *
 * @author Brandon N
 */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private final JwtTokenProvider jwtTokenProvider = new JwtTokenProvider(
            "test-secret-key-for-jwt-signing-123456", 3_600_000);
    private AuthService authService;

    /**
     * Creates the authentication service with the test dependencies.
     */
    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtTokenProvider);
    }

    /**
     * Verifies that a valid administrator login returns a token with the administrator role.
     */
    @Test
    void validAdminLoginReturnsJwtAndRole() {
        User user = User.builder()
                .username("admin")
                .password("encoded-password")
                .role(UserRole.ADMIN)
                .build();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encoded-password")).thenReturn(true);
        var response = authService.login(LoginRequest.builder().username("admin").password("password").build());

        assertEquals("ADMIN", jwtTokenProvider.getRoleFromToken(response.getToken()));
        assertEquals("ADMIN", response.getRole());
    }

    /**
     * Verifies that an agent login token includes the agent ownership claim.
     */
    @Test
    void agentLoginTokenCarriesAgentOwnershipClaim() {
        User user = User.builder()
                .username("agent1")
                .password("encoded-password")
                .role(UserRole.AGENT)
                .agentId("a-42")
                .build();
        when(userRepository.findByUsername("agent1")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password", "encoded-password")).thenReturn(true);
        var response = authService.login(LoginRequest.builder().username("agent1").password("password").build());

        assertEquals("AGENT", jwtTokenProvider.getRoleFromToken(response.getToken()));
        assertEquals("a-42", jwtTokenProvider.getAgentIdFromToken(response.getToken()));
        assertEquals("AGENT", response.getRole());
        assertEquals("a-42", response.getAgentId());
    }

    /**
     * Verifies that a username with no matching account is rejected.
     */
    @Test
    void invalidCredentialsAreRejected() {
        when(userRepository.findByUsername("admin")).thenReturn(Optional.empty());

        assertThrows(BadCredentialsException.class,
                () -> authService.login(LoginRequest.builder().username("admin").password("wrong").build()));
    }

    /**
     * Verifies that an incorrect password for an existing account is rejected.
     */
    @Test
    void incorrectPasswordIsRejectedForExistingUser() {
        User user = User.builder().username("admin").password("encoded-password").role(UserRole.ADMIN).build();
        when(userRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded-password")).thenReturn(false);

        assertThrows(BadCredentialsException.class,
                () -> authService.login(LoginRequest.builder().username("admin").password("wrong").build()));
    }
}