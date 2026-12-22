package com.company.project.product;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * FILE ROLE: Entry point for product-service (:8081).
 * WHY IT EXISTS: Boots Spring Boot, scans com.company.project.product.*, and
 * enables typed binding for @ConfigurationProperties (AuthServiceProperties).
 *
 * DATA FLOW & CONNECTIONS:
 * - Configured by product-service/src/main/resources/application.yml.
 * - Registers with discovery-server (Eureka :8761).
 * - Exposes /api/products/** (ProductController) to api-gateway (:8090).
 * - Verifies JWTs via JWKS from auth-service and calls auth-service /api/users/me.
 * - Persists products to product_db via Flyway + Spring Data JPA.
 *
 * CRUD DATA FLOW (bootstrap):
 * - PREVIOUS FILE: start-all.sh / start-all.cmd (launches JVM)
 * - NEXT FILE:     application.yml -> config/SecurityConfig.java (handles incoming requests)
 */
@SpringBootApplication
// Scans for @ConfigurationProperties records such as config/AuthServiceProperties.java.
@ConfigurationPropertiesScan
public class ProductServiceApplication {

    public static void main(String[] args) {
        // Starts Spring Boot, applies Flyway V1+V2 migrations, validates JPA schema, and registers in Eureka.
        SpringApplication.run(ProductServiceApplication.class, args);
    }
}
