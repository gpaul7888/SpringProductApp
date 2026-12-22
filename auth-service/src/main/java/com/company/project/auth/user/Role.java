package com.company.project.auth.user;

/**
 * FILE ROLE: Role enum for authorisation claims.
 * WHY IT EXISTS: Restricts stored roles to known values (USER, ADMIN) instead of
 * arbitrary strings. Self-signup always assigns USER (see auth/AuthService.java).
 *
 * DATA FLOW: Stored as VARCHAR in app_user.role -> written to JWT `roles` claim by
 * auth/TokenService.java -> checked for "ADMIN" in product-service CurrentUser.java.
 *
 * CRUD DATA FLOW (role claim):
 * - PREVIOUS FILE: auth/AuthService.java (assigns Role.USER) / user/AppUser.java
 * - NEXT FILE:     auth/TokenService.java -> JWT `roles` -> product-service CurrentUser.java
 */
public enum Role {
    USER,
    ADMIN
}
