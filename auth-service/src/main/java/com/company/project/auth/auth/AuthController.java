package com.company.project.auth.auth;

import com.company.project.auth.auth.dto.AuthResponse;
import com.company.project.auth.auth.dto.LoginRequest;
import com.company.project.auth.auth.dto.SignupRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * FILE ROLE: HTTP entry point for authentication (/api/auth/signup, /api/auth/login).
 * WHY IT EXISTS: Keeps HTTP concerns (routes, status codes, @Valid input checking)
 * separate from business rules in AuthService.
 *
 * DATA FLOW:
 *   frontend auth.service.ts -> proxy.conf.json -> api-gateway (:8090)
 *   -> SecurityConfig (permitAll) -> AuthController -> AuthService
 *   -> returns AuthResponse (JWT + UserResponse) back to frontend.
 *
 * CONNECTIONS:
 * - Uses dto/SignupRequest.java, dto/LoginRequest.java, and dto/AuthResponse.java.
 * - Validation failures and domain errors are converted to RFC 9457 JSON by
 *   common/GlobalExceptionHandler.java.
 *
 * CRUD DATA FLOW (auth step 6):
 * - PREVIOUS FILE: config/SecurityConfig.java (permitAll for signup/login)
 * - NEXT FILE:     dto/SignupRequest.java / dto/LoginRequest.java -> auth/AuthService.java
 * - RETURN FLOW:   dto/AuthResponse.java -> api-gateway -> frontend auth.service.ts
 * - ERROR FLOW:    common/GlobalExceptionHandler.java
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentication")
class AuthController {

    private final AuthService authService;

    AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Create an account and receive an access token")
    // @Valid validates SignupRequest constraints before entering AuthService.
    AuthResponse signup(@Valid @RequestBody SignupRequest request) {
        return authService.signup(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Exchange email and password for an access token")
    // @Valid validates LoginRequest before delegating password verification.
    AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }
}
