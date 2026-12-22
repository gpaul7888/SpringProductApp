package com.company.project.product.common;

import com.company.project.product.product.ProductAccessDeniedException;
import com.company.project.product.product.ProductNotFoundException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.core.PropertyReferenceException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Maps exceptions to RFC 9457 problem responses ({@code application/problem+json}). */
/**
 * FILE ROLE: Centralised HTTP error mapper for product-service controllers.
 * WHY IT EXISTS: Translates validation, ownership, missing-row, conflict, and
 * bad-sort exceptions into RFC 9457 `application/problem+json` responses.
 *
 * DATA FLOW: Exceptions from ProductController/ProductService -> mapped here
 * -> ProblemDetail JSON -> parsed by frontend/src/app/core/http/problem.ts.
 * Note: filter-chain 401/403 (missing/expired JWT) bypass @RestControllerAdvice.
 *
 * CRUD DATA FLOW (error branch):
 * - PREVIOUS FILE: product/ProductController.java or product/ProductService.java (thrown exceptions)
 * - NEXT FILE:     HTTP application/problem+json -> api-gateway -> frontend/.../core/http/problem.ts
 */
@RestControllerAdvice
class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
                                                                  HttpHeaders headers,
                                                                  HttpStatusCode status,
                                                                  WebRequest request) {
        // Keep field errors in deterministic order.
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        // Collect the first validation message per invalid field name.
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage()));
        // Reuse Spring's RFC 9457 ProblemDetail body.
        ProblemDetail problem = ex.getBody();
        // Set human-readable heading and summary.
        problem.setTitle("Validation failed");
        problem.setDetail("One or more fields are invalid.");
        // Attach field -> error map consumed by frontend problem.ts.
        problem.setProperty("errors", fieldErrors);
        return handleExceptionInternal(ex, problem, headers, status, request);
    }

    // Missing product ID -> HTTP 404 Not Found.
    @ExceptionHandler(ProductNotFoundException.class)
    ProblemDetail handleNotFound(ProductNotFoundException ex) {
        return problem(HttpStatus.NOT_FOUND, "Product not found", ex.getMessage());
    }

    // Non-owner / non-admin attempting update/delete -> HTTP 403 Forbidden.
    @ExceptionHandler(ProductAccessDeniedException.class)
    ProblemDetail handleAccessDenied(ProductAccessDeniedException ex) {
        return problem(HttpStatus.FORBIDDEN, "Not allowed", ex.getMessage());
    }

    // Hibernate @Version mismatch on concurrent DB updates -> HTTP 409 Conflict.
    @ExceptionHandler(OptimisticLockingFailureException.class)
    ProblemDetail handleConcurrentUpdate(OptimisticLockingFailureException ex) {
        return problem(HttpStatus.CONFLICT, "Concurrent update", "The product was changed by someone else. Reload and try again.");
    }

    /** e.g. {@code ?sort=doesNotExist} */
    // Unknown ?sort= field -> HTTP 400 Bad Request instead of 500.
    @ExceptionHandler(PropertyReferenceException.class)
    ProblemDetail handleBadSort(PropertyReferenceException ex) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid sort property", ex.getMessage());
    }

    // Shared helper constructing an RFC 9457 ProblemDetail payload.
    private static ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
