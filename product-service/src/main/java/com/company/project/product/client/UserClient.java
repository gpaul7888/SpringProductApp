package com.company.project.product.client;

import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * Contract for the parts of auth-service this service uses. Only an interface - the
 * implementation is generated in {@code HttpClientConfig}.
 *
 * <p>The caller's token is passed explicitly rather than read from the security context,
 * because the call may run on a different (virtual) thread that has no security context.
 */
/**
 * FILE ROLE: Declarative HTTP client interface to auth-service (/api/users/me).
 * WHY IT EXISTS: Calls auth-service cleanly without RestClient boilerplate or
 * shared Java libraries between services.
 *
 * DATA FLOW: ProductSummaryService.fetchProfile() (virtual thread) -> proxy
 * built in config/HttpClientConfig.java -> Eureka resolves http://auth-service
 * -> auth-service user/UserController.me() -> returns UserProfile.
 *
 * CRUD DATA FLOW (summary read branch):
 * - PREVIOUS FILE: product/ProductSummaryService.java
 * - NEXT FILE:     config/HttpClientConfig.java -> auth-service/.../user/UserController.java
 * - RETURN FLOW:   client/UserProfile.java -> product/ProductSummaryService.java
 */
@HttpExchange("/api/users")
public interface UserClient {

    // Declares GET http://auth-service/api/users/me; relays the caller's Bearer token explicitly.
    @GetExchange("/me")
    UserProfile currentUser(@RequestHeader(HttpHeaders.AUTHORIZATION) String bearerToken);
}
