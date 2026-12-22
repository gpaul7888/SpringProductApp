package com.company.project.product.product.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Body for create and update. There is deliberately no {@code id} or {@code owner} field:
 * the id comes from the URL / database and the owner from the verified token.
 * Limits mirror the database columns so bad input is a 400, not a database error.
 */
/**
 * FILE ROLE: Inbound DTO for POST /api/products and PUT /api/products/{id}.
 * WHY IT EXISTS: Validates fields against V2__add_ownership_and_audit.sql column
 * limits before reaching ProductService/DB, and blocks mass-assignment of id/owner.
 *
 * DATA FLOW: frontend products-page.ts -> product-api.ts -> api-gateway ->
 * ProductController.create()/update() -> ProductService.
 * Mirrored by `ProductRequest` in frontend/src/app/features/products/product.models.ts.
 *
 * CRUD DATA FLOW (create/update input):
 * - PREVIOUS FILE: ProductController.java (JSON from frontend product-api.ts)
 * - NEXT FILE:     ProductService.java (create() / update())
 */
public record ProductRequest(
        // Rejects null, empty, or whitespace-only product names.
        @NotBlank(message = "Product name cannot be blank")
        // Matches VARCHAR(255) column in product_db.product.
        @Size(max = 255, message = "Product name must be at most 255 characters")
        String name,

        // Optional field; bounded to VARCHAR(1000) column in V2 migration.
        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        // Price is mandatory.
        @NotNull(message = "Price is required")
        // Minimum allowed positive currency price.
        @DecimalMin(value = "0.01", message = "Price must be at least 0.01")
        // Matches DECIMAL(10,2): max 8 integer digits and 2 fractional digits.
        @Digits(integer = 8, fraction = 2, message = "Price must have at most 8 digits and 2 decimals")
        BigDecimal price,

        // Optional optimistic-lock version; when sent on PUT, stale values return 409 Conflict.
        Long version) {

    // Convenience constructor for callers/tests omitting optimistic-lock version.
    public ProductRequest(String name, String description, BigDecimal price) {
        this(name, description, price, null);
    }
}
