package com.company.project.auth.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * FILE ROLE: Protected HTTP endpoint returning the caller's profile (GET /api/users/me).
 * WHY IT EXISTS: Exposes live user profile data from auth_db (beyond cached JWT claims).
 *
 * DATA FLOW:
 * - Caller: direct frontend/API clients via api-gateway, OR service-to-service
 *   from product-service client/UserClient.java (relayed Bearer token).
 * - SecurityConfig verifies JWT -> passes @AuthenticationPrincipal Jwt here ->
 *   reads UUID `sub` -> UserService.getById() -> UserRepository -> auth_db.app_user
 *   -> returns UserResponse (read as UserProfile by product-service).
 *
 * CRUD DATA FLOW (read-profile branch):
 * - PREVIOUS FILE: config/SecurityConfig.java (called by product-service UserClient.java or gateway)
 * - NEXT FILE:     user/UserService.java (getById())
 * - RETURN FLOW:   user/UserResponse.java -> product-service/.../client/UserProfile.java
 */
@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
class UserController {

    private final UserService userService;

    UserController(UserService userService) {
        this.userService = userService;
    }

    /** Also called service-to-service by product-service (with the caller's token relayed). */
    @GetMapping("/me")
    @Operation(summary = "Profile of the authenticated user")
    // @AuthenticationPrincipal injects the verified JWT decoded by SecurityConfig.
    UserResponse me(@AuthenticationPrincipal Jwt jwt) {
        // Parse the UUID `sub` claim and look up the latest profile from auth_db.
        return userService.getById(UUID.fromString(jwt.getSubject()));
    }
}
