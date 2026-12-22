package com.company.project.product.product;

/**
 * FILE ROLE: Domain exception raised when a requested product ID is missing from product_db.
 * WHY IT EXISTS: Keeps ProductService HTTP-agnostic while GlobalExceptionHandler
 * turns it into a 404 Not Found ProblemDetail response.
 *
 * DATA FLOW: ProductService.findOrThrow() ->
 * common/GlobalExceptionHandler.handleNotFound() -> HTTP 404 -> frontend problem.ts.
 *
 * CRUD DATA FLOW (404 error branch):
 * - PREVIOUS FILE: ProductService.java (findOrThrow)
 * - NEXT FILE:     common/GlobalExceptionHandler.java (handleNotFound -> HTTP 404)
 */
public class ProductNotFoundException extends RuntimeException {

    public ProductNotFoundException(Long id) {
        super("Product " + id + " was not found");
    }
}
