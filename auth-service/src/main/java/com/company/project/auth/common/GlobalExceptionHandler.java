package com.company.project.auth.common;

import com.company.project.auth.auth.EmailAlreadyRegisteredException;
import com.company.project.auth.user.UserNotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Every error leaves the service as an RFC 9457 {@code application/problem+json} body,
 * so clients can handle errors from all services the same way.
 */
/**
 * FILE ROLE: Centralised HTTP error mapper for auth-service controllers.
 * WHY IT EXISTS: Converts validation failures and domain exceptions into RFC 9457
 * `application/problem+json` bodies so controllers stay clean and errors match product-service.
 *
 * DATA FLOW:
 * - Exceptions thrown by AuthController/AuthService/UserController -> caught here
 *   -> serialized as ProblemDetail JSON (status, title, detail, optional `errors` map)
 *   -> parsed by frontend/src/app/core/http/problem.ts.
 * - Note: 401/403 errors from Spring Security's filter chain (missing/invalid JWT)
 *   happen before reaching controllers and bypass this handler.
 *
 * CRUD DATA FLOW (error branch):
 * - PREVIOUS FILE: auth/AuthController.java, auth/AuthService.java, or user/UserService.java
 * - NEXT FILE:     HTTP application/problem+json -> api-gateway -> frontend/.../core/http/problem.ts
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        // Preserve insertion order when collecting field -> validation-message pairs.
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        // Walk every Bean Validation error; keep the first message reported per field.
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        // Reuse Spring's pre-built RFC 9457 ProblemDetail payload.
        ProblemDetail problem = ex.getBody();
        // Set concise machine/UI-friendly heading.
        problem.setTitle("Validation failed");
        // Provide a general explanation alongside the per-field `errors` map.
        problem.setDetail("One or more fields are invalid.");
        // Attach the field-error map as a custom ProblemDetail extension property.
        problem.setProperty("errors", fieldErrors);
        // Delegate final ResponseEntity construction and headers to the base handler.
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    // Maps duplicate-email signups to HTTP 409 Conflict.
    @ExceptionHandler(EmailAlreadyRegisteredException.class)
    ProblemDetail handleEmailTaken(EmailAlreadyRegisteredException ex) {
        return problem(HttpStatus.CONFLICT, "Email already registered", ex.getMessage());
    }

    // Maps login failures to HTTP 401 with a uniform message (prevents email enumeration).
    @ExceptionHandler(AuthenticationException.class)
    ProblemDetail handleAuthentication(AuthenticationException ex) {
        return problem(HttpStatus.UNAUTHORIZED, "Authentication failed", "Invalid email or password");
    }

    // Maps missing user lookups on /api/users/me to HTTP 404 Not Found.
    @ExceptionHandler(UserNotFoundException.class)
    ProblemDetail handleUserNotFound(UserNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "User not found", ex.getMessage());
    }

    // Helper building a consistent ProblemDetail with status, title, and detail text.
    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
