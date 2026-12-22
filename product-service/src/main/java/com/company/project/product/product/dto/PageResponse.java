package com.company.project.product.product.dto;

import java.util.List;
import org.springframework.data.domain.Page;

/** Stable JSON shape for paged results (instead of serialising Spring's {@code Page} internals). */
/**
 * FILE ROLE: Generic outbound DTO wrapping paged API results.
 * WHY IT EXISTS: Prevents exposing Spring Data Page's unstable internal JSON layout.
 *
 * DATA FLOW: ProductRepository Page<Product> -> ProductService.search() ->
 * PageResponse.from() -> ProductController -> mirrored by `Page<T>` in
 * frontend/src/app/features/products/product.models.ts.
 *
 * CRUD DATA FLOW (list-read return step):
 * - PREVIOUS FILE: ProductService.java (wraps Page<ProductResponse>)
 * - NEXT FILE:     ProductController.java -> JSON -> api-gateway -> frontend product-api.ts
 */
public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    // Flattens Spring's Page<T> metadata into a minimal, stable JSON contract.
    public static <T> PageResponse<T> from(Page<T> page) {
        return new PageResponse<>(page.getContent(), page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages());
    }
}
