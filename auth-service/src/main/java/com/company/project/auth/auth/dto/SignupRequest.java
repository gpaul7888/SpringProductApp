package com.company.project.auth.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * FILE ROLE: Inbound DTO for POST /api/auth/signup.
 * WHY IT EXISTS: Enforces field limits matching V1__create_app_user.sql and
 * BCrypt's 72-byte limit (note: @Size counts characters, not UTF-8 bytes) so bad
 * input returns 400 ProblemDetail rather than a database error.
 *
 * DATA FLOW: frontend signup-page.ts -> auth.service.ts -> api-gateway ->
 * AuthController.signup() -> AuthService.signup().
 * Mirrored by `SignupRequest` in frontend/src/app/core/auth/auth.models.ts.
 *
 * CRUD DATA FLOW (signup input):
 * - PREVIOUS FILE: auth/AuthController.java (JSON from frontend auth.service.ts)
 * - NEXT FILE:     auth/AuthService.java (signup())
 */
public record SignupRequest(
        // Required display name, bounded to match app_user.full_name VARCHAR(100).
        @NotBlank @Size(max = 100) String fullName,
        // Required valid email, bounded to match app_user.email VARCHAR(255).
        @NotBlank @Email @Size(max = 255) String email,
        // BCrypt only uses the first 72 UTF-8 bytes of a password.
        @NotBlank @Size(min = 8) @MaxUtf8Bytes(72) String password) {

    /** Never log passwords - records print every component by default. */
    @Override
    public String toString() {
        return "SignupRequest[fullName=" + fullName + ", email=" + email + ", password=****]";
    }
}
