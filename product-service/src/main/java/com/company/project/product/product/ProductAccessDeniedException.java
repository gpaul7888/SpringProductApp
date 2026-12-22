package com.company.project.product.product;

/**
 * FILE ROLE: Domain exception raised when a non-owner non-admin tries to modify a product.
 * WHY IT EXISTS: Keeps authorisation errors inside the service domain layer while
 * GlobalExceptionHandler converts them to HTTP 403 ProblemDetail.
 *
 * DATA FLOW: ProductService.findModifiableOrThrow() ->
 * common/GlobalExceptionHandler.handleAccessDenied() -> HTTP 403 -> frontend problem.ts.
 *
 * CRUD DATA FLOW (403 error branch):
 * - PREVIOUS FILE: ProductService.java (findModifiableOrThrow)
 * - NEXT FILE:     common/GlobalExceptionHandler.java (handleAccessDenied -> HTTP 403)
 */
public class ProductAccessDeniedException extends RuntimeException {

    public ProductAccessDeniedException(Long id) {
        super("You can only change products you own (product " + id + ")");
    }
}
