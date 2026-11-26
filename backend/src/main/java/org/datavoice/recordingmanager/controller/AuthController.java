package org.datavoice.recordingmanager.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.datavoice.recordingmanager.dto.LoginRequest;
import org.datavoice.recordingmanager.dto.LoginResponse;
import org.datavoice.recordingmanager.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * Exposes the REST endpoint used to authenticate application users.
 *
 * @author Brandon N
 */
@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    /**
     * Authenticates a user and returns the resulting token and identity details.
     *
     * @param request validated username and password
     * @return the authentication response
     */
    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        LoginResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }
}
