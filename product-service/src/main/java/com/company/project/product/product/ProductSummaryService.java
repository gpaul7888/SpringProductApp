package com.company.project.product.product;

import com.company.project.product.client.UserClient;
import com.company.project.product.client.UserProfile;
import com.company.project.product.product.dto.ProductSummary;
import java.math.BigDecimal;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

/**
 * Explicit virtual-thread fan-out.
 *
 * <p>The summary needs one remote call (auth-service) and three database queries. They are
 * independent, so each runs on its own virtual thread and the response time is roughly the
 * slowest of them instead of their sum. Virtual threads are cheap enough to create per request,
 * so a fresh executor in try-with-resources is the idiomatic pattern (closing waits for all tasks).
 */
/**
 * FILE ROLE: Dashboard aggregator combining product_db stats with auth-service profile.
 * WHY IT EXISTS: Demonstrates parallel virtual-thread fan-out and graceful
 * degradation when a downstream microservice (auth-service) is unavailable.
 *
 * DATA FLOW:
 * - Inbound: called by ProductController.summary() (GET /api/products/summary).
 * - Fan-out on 4 virtual threads:
 *     1) client/UserClient.currentUser(bearerToken) -> auth-service /api/users/me
 *     2) ProductRepository.countByOwnerId()   -> product_db
 *     3) ProductRepository.sumPriceByOwnerId() -> product_db
 *     4) ProductRepository.count()            -> product_db
 *   (Note: 3 concurrent DB queries can use up to 3 pool connections per request.)
 * - Outbound: returns dto/ProductSummary -> frontend products-page.html stat cards.
 *
 * CONNECTIONS: Tested by src/test/.../ProductSummaryServiceTest.java.
 *
 * CRUD DATA FLOW (read-summary branch):
 * - PREVIOUS FILE: ProductController.java (summary())
 * - NEXT FILE:     ProductRepository.java (product_db) AND client/UserClient.java (auth-service)
 * - RETURN FLOW:   dto/ProductSummary.java -> ProductController.java -> frontend product-api.ts
 */
@Service
public class ProductSummaryService {

    private static final Logger log = LoggerFactory.getLogger(ProductSummaryService.class);

    private final ProductRepository productRepository;
    private final UserClient userClient;

    public ProductSummaryService(ProductRepository productRepository, UserClient userClient) {
        this.productRepository = productRepository;
        this.userClient = userClient;
    }

    public ProductSummary summarize(CurrentUser user) {
        // Create a per-request virtual-thread executor; try-with-resources awaits all tasks before closing.
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            // Task 1: remote HTTP GET http://auth-service/api/users/me (relays Bearer JWT).
            CompletableFuture<UserProfile> profile = CompletableFuture.supplyAsync(() -> fetchProfile(user), executor);
            // Task 2: COUNT(*) of products owned by this user in product_db.
            CompletableFuture<Long> myCount = CompletableFuture.supplyAsync(() -> productRepository.countByOwnerId(user.id()), executor);
            // Task 3: SUM(price) of products owned by this user in product_db.
            CompletableFuture<BigDecimal> myValue = CompletableFuture.supplyAsync(() -> productRepository.sumPriceByOwnerId(user.id()), executor);
            // Task 4: COUNT(*) across the entire product catalogue.
            CompletableFuture<Long> total = CompletableFuture.supplyAsync(productRepository::count, executor);

            // Wait for auth-service call (returns null instead of throwing if unavailable).
            UserProfile owner = profile.join();
            // Combine remote profile (or JWT fallback) with the three local DB results.
            return new ProductSummary(
                    owner != null ? owner : fallbackProfile(user),
                    owner != null,
                    myCount.join(),
                    myValue.join(),
                    total.join());
        }
    }

    /** Service-to-service call. Returns null instead of failing the whole summary if auth-service is down. */
    private UserProfile fetchProfile(CurrentUser user) {
        try {
            // Execute declarative @HttpExchange call through Eureka load balancer.
            return userClient.currentUser(user.bearerToken());
        } catch (ResourceAccessException | HttpServerErrorException | IllegalStateException ex) {
            // Degrade gracefully on network down, 5xx, or no Eureka instance — do not hide 401/404 bugs.
            log.warn("auth-service unavailable, using token data for user {}: {}", user.id(), ex.getMessage());
            return null;
        }
    }

    // Reconstructs a minimal profile purely from verified JWT claims when auth-service is unreachable.
    private static UserProfile fallbackProfile(CurrentUser user) {
        return new UserProfile(user.id(), null, user.name(), user.admin() ? "ADMIN" : "USER");
    }
}
