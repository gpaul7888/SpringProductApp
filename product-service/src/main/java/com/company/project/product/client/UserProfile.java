package com.company.project.product.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.UUID;

/**
 * This service's OWN copy of the user shape it needs - no shared classes with auth-service.
 * Unknown fields are ignored ("tolerant reader"), so auth-service can add fields freely.
 */
/**
 * FILE ROLE: Service-local DTO mirroring auth-service's UserResponse JSON.
 * WHY IT EXISTS: Preserves loose coupling ("tolerant reader"): auth-service can
 * add fields freely without breaking product-service deserialisation.
 *
 * DATA FLOW: auth-service UserController (/api/users/me) JSON -> deserialised
 * by client/UserClient.java -> embedded in product/dto/ProductSummary.java
 * -> rendered in frontend products-page.html stats card.
 *
 * CRUD DATA FLOW (summary read return):
 * - PREVIOUS FILE: auth-service/.../user/UserResponse.java (over HTTP via UserClient.java)
 * - NEXT FILE:     product/ProductSummaryService.java -> product/dto/ProductSummary.java
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record UserProfile(UUID id, String email, String fullName, String role) {
}
