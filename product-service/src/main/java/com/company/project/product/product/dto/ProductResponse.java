package com.company.project.product.product.dto;

import com.company.project.product.product.CurrentUser;
import com.company.project.product.product.Product;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * @param editable whether the caller may update/delete this product (lets the UI hide buttons)
 */
/**
 * FILE ROLE: Outbound DTO describing a single product returned to clients.
 * WHY IT EXISTS: Decouples the HTTP JSON contract from the Product JPA entity and
 * computes `editable` on the server using the same rule that protects PUT/DELETE.
 *
 * DATA FLOW: Product entity + CurrentUser -> ProductResponse.from() ->
 * ProductService -> ProductController -> JSON -> mirrored by `Product` in
 * frontend/src/app/features/products/product.models.ts (controls Edit/Delete buttons).
 *
 * CRUD DATA FLOW (return step):
 * - PREVIOUS FILE: ProductService.java (mapped from Product.java + CurrentUser.java)
 * - NEXT FILE:     ProductController.java -> JSON -> api-gateway -> frontend product-api.ts
 */
public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        UUID ownerId,
        String ownerName,
        Instant createdAt,
        Instant updatedAt,
        // Optimistic-lock version echoed back on PUT to prevent lost updates across stale forms.
        Long version,
        boolean editable) {

    // Copies persistent fields from Product and computes caller-specific `editable` permission flag.
    public static ProductResponse from(Product product, CurrentUser viewer) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getOwnerId(),
                product.getOwnerName(),
                product.getCreatedAt(),
                product.getUpdatedAt(),
                product.getVersion(),
                // Tells the Angular UI whether to display Edit/Delete buttons for this row.
                product.canBeModifiedBy(viewer));
    }
}
