package com.company.project.auth.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * FILE ROLE: Inbound DTO for POST /api/auth/login.
 * WHY IT EXISTS: Validates required email/password fields before hitting the DB
 * and masks the password in toString() so logs never leak credentials.
 *
 * DATA FLOW: frontend login-page.ts -> auth.service.ts -> api-gateway ->
 * AuthController.login() -> AuthService.login().
 * Mirrored by `LoginRequest` in frontend/src/app/core/auth/auth.models.ts.
 *
 * CRUD DATA FLOW (login input):
 * - PREVIOUS FILE: auth/AuthController.java (JSON from frontend auth.service.ts)
 * - NEXT FILE:     auth/AuthService.java (login())
 */
public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {

    // Override default record toString() so raw passwords never appear in logs or stack traces.
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + ", password=****]";
    }
}
