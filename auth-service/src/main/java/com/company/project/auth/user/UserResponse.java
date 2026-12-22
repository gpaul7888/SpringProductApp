package com.company.project.auth.user;

import java.time.Instant;
import java.util.UUID;

/** Public view of a user - never exposes the password hash. */
/**
 * FILE ROLE: Safe outbound DTO representing a user profile.
 * WHY IT EXISTS: Prevents AppUser's `passwordHash` and internal fields from ever
 * leaving auth-service in JSON responses.
 *
 * DATA FLOW: AppUser -> UserResponse.from() -> used inside auth/AuthResponse.java
 * and returned by user/UserController.java (/api/users/me).
 * Mirrored by `User` in frontend auth.models.ts and `UserProfile` in product-service.
 *
 * CRUD DATA FLOW (return step):
 * - PREVIOUS FILE: user/UserService.java (or auth/TokenService.java) mapped from user/AppUser.java
 * - NEXT FILE:     user/UserController.java (-> product-service UserProfile.java)
 *                  or auth/dto/AuthResponse.java (-> frontend auth.service.ts)
 */
public record UserResponse(UUID id, String email, String fullName, Role role, Instant createdAt) {

    // Factory mapping only public fields from the AppUser JPA entity.
    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getFullName(), user.getRole(), user.getCreatedAt());
    }
}
