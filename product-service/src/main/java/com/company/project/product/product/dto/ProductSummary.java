package com.company.project.product.product.dto;

import com.company.project.product.client.UserProfile;
import java.math.BigDecimal;

/**
 * Dashboard data combining this service's database with auth-service.
 *
 * @param owner                  profile of the caller
 * @param profileFromAuthService false when auth-service was unavailable and the profile was
 *                               built from the token instead (graceful degradation)
 * @param myProductCount         products owned by the caller
 * @param myInventoryValue       sum of the caller's product prices
 * @param totalProducts          products in the whole catalogue
 */
/**
 * FILE ROLE: Outbound DTO for GET /api/products/summary dashboard stats.
 * WHY IT EXISTS: Combines remote user profile (from auth-service or JWT fallback)
 * with local product_db aggregates in a single HTTP response.
 *
 * DATA FLOW: ProductSummaryService.summarize() -> ProductController.summary() ->
 * mirrored by `ProductSummary` in frontend product.models.ts -> stat cards in
 * frontend/src/app/features/products/products-page.html.
 *
 * CRUD DATA FLOW (summary-read return step):
 * - PREVIOUS FILE: ProductSummaryService.java
 * - NEXT FILE:     ProductController.java -> JSON -> api-gateway -> frontend product-api.ts
 */
public record ProductSummary(
        UserProfile owner,
        boolean profileFromAuthService,
        long myProductCount,
        BigDecimal myInventoryValue,
        long totalProducts) {
}
