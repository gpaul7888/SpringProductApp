package com.company.project.auth.user;

import java.util.UUID;

/**
 * FILE ROLE: Domain exception raised when a user ID from a token is absent in auth_db.
 * WHY IT EXISTS: Decouples UserService from HTTP status codes.
 *
 * DATA FLOW: UserService.getById() -> common/GlobalExceptionHandler.handleUserNotFound()
 * -> HTTP 404 RFC 9457 ProblemDetail.
 *
 * CRUD DATA FLOW (404 error branch):
 * - PREVIOUS FILE: user/UserService.java (getById)
 * - NEXT FILE:     common/GlobalExceptionHandler.java (handleUserNotFound -> HTTP 404)
 */
public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(UUID id) {
        super("User " + id + " was not found");
    }
}
