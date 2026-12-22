package com.company.project.product.product;

import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * The caller, extracted from the verified JWT once in the controller so the service layer
 * does not depend on Spring Security types.
 *
 * @param id          user id ({@code sub} claim)
 * @param name        display name ({@code name} claim)
 * @param admin       whether the caller has the ADMIN role
 * @param bearerToken {@code "Bearer <jwt>"}, used to relay the caller's identity to auth-service
 */
/**
 * FILE ROLE: Domain representation of the authenticated caller.
 * WHY IT EXISTS: Translates Spring Security's Jwt once in ProductController so
 * ProductService, ProductSummaryService, and Product stay decoupled from Spring Security.
 *
 * DATA FLOW: JWT verified by config/JwtDecoderConfig.java -> @AuthenticationPrincipal Jwt
 * in ProductController -> CurrentUser.from(jwt) -> passed into ProductService,
 * ProductSummaryService (relays bearerToken to UserClient), and ProductResponse.
 * Overrides toString() so bearerToken is never leaked into logs.
 *
 * CRUD DATA FLOW (caller context):
 * - PREVIOUS FILE: ProductController.java (from @AuthenticationPrincipal Jwt)
 * - NEXT FILE:     ProductService.java, ProductSummaryService.java, & dto/ProductResponse.java
 */
public record CurrentUser(UUID id, String name, boolean admin, String bearerToken) {

    // Extracts caller identity and raw Bearer header from Spring Security's verified Jwt.
    public static CurrentUser from(Jwt jwt) {
        // Read `roles` claim emitted by auth-service TokenService.
        List<String> roles = jwt.getClaimAsStringList("roles");
        return new CurrentUser(
                // `sub` claim holds the user's UUID from auth_db.app_user.
                UUID.fromString(jwt.getSubject()),
                // `name` claim is stored as owner_name on new products and used in fallback summaries.
                jwt.getClaimAsString("name"),
                // Null-safe check whether caller holds the ADMIN role.
                roles != null && roles.contains("ADMIN"),
                // Preserve exact Authorization header format for relaying to auth-service.
                "Bearer " + jwt.getTokenValue());
    }

    // Omit bearerToken from toString() so secrets cannot accidentally leak into logs.
    @Override
    public String toString() {
        return "CurrentUser[id=" + id + ", name=" + name + ", admin=" + admin + "]";
    }
}
