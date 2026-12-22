package com.company.project.auth.auth;

/**
 * FILE ROLE: Domain exception raised when signup attempts to reuse an email.
 * WHY IT EXISTS: Lets AuthService stay HTTP-agnostic while GlobalExceptionHandler
 * translates it into a 409 Conflict RFC 9457 problem response.
 *
 * DATA FLOW: AuthService.signup() -> GlobalExceptionHandler.handleEmailTaken()
 * -> HTTP 409 -> frontend core/http/problem.ts -> signup-page error alert.
 *
 * CRUD DATA FLOW (409 error branch):
 * - PREVIOUS FILE: auth/AuthService.java (signup duplicate check / unique index catch)
 * - NEXT FILE:     common/GlobalExceptionHandler.java (handleEmailTaken -> HTTP 409)
 */
public class EmailAlreadyRegisteredException extends RuntimeException {

    public EmailAlreadyRegisteredException(String email) {
        super("An account with email " + email + " already exists");
    }
}
