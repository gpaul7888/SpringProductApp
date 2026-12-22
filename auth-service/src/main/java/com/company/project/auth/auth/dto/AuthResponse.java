package com.company.project.auth.auth.dto;

import com.company.project.auth.user.UserResponse;

/**
 * @param accessToken signed JWT to send as {@code Authorization: Bearer <token>}
 * @param tokenType   always {@code Bearer}
 * @param expiresIn   token lifetime in seconds
 * @param user        the authenticated user
 */
/**
 * FILE ROLE: Outbound DTO returned by POST /api/auth/signup and /api/auth/login.
 * WHY IT EXISTS: Bundles the signed JWT with its expiry and safe user summary so
 * the frontend can persist the session in one round trip.
 *
 * DATA FLOW: TokenService.issueFor() -> AuthController -> JSON over HTTP ->
 * mirrored by `AuthResponse` in frontend/src/app/core/auth/auth.models.ts
 * -> stored by frontend/src/app/core/auth/auth.service.ts.
 *
 * CRUD DATA FLOW (auth return step):
 * - PREVIOUS FILE: auth/TokenService.java (with user/UserResponse.java)
 * - NEXT FILE:     auth/AuthController.java -> JSON -> api-gateway -> frontend auth.service.ts
 */
public record AuthResponse(String accessToken, String tokenType, long expiresIn, UserResponse user) {
}
