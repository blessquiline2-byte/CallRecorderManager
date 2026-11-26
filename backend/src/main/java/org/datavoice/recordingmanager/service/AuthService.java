package org.datavoice.recordingmanager.service;

import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.dto.LoginRequest;
import org.datavoice.recordingmanager.dto.LoginResponse;
import org.datavoice.recordingmanager.entity.User;
import org.datavoice.recordingmanager.repository.UserRepository;
import org.datavoice.recordingmanager.security.JwtTokenProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Authenticates users and issues role-aware JWT login responses.
 *
 * @author Brandon N
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    /**
     * Validates credentials and creates an authentication response with a signed token.
     *
     * @param request username and password to authenticate
     * @return the login response containing the token and user details
     * @throws BadCredentialsException if the username or password is invalid
     */
    public LoginResponse login(LoginRequest request) {
        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BadCredentialsException("Invalid username or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid username or password");
        }

        String token = jwtTokenProvider.generateToken(
                user.getUsername(),
                user.getRole().name(),
                user.getAgentId()
        );

        return LoginResponse.builder()
                .token(token)
                .username(user.getUsername())
                .role(user.getRole().name())
                .agentId(user.getAgentId())
                .build();
    }
}
