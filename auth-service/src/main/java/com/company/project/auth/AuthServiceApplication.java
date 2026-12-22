package com.company.project.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * FILE ROLE: Entry point for auth-service (:8082).
 * WHY IT EXISTS: Boots Spring Boot, component-scans com.company.project.auth.*,
 * and enables typed binding for @ConfigurationProperties records (JwtProperties).
 *
 * DATA FLOW & CONNECTIONS:
 * - Configured by auth-service/src/main/resources/application.yml.
 * - Registers with discovery-server (Eureka :8761).
 * - Exposes /api/auth/** (AuthController), /api/users/me (UserController), and
 *   /.well-known/jwks.json (JwksController).
 * - Persists users to auth_db via Flyway + Spring Data JPA.
 *
 * CRUD DATA FLOW (bootstrap):
 * - PREVIOUS FILE: start-all.sh / start-all.cmd (launches JVM)
 * - NEXT FILE:     application.yml -> config/SecurityConfig.java (handles incoming requests)
 */
@SpringBootApplication
// Scans for @ConfigurationProperties records such as config/JwtProperties.java.
@ConfigurationPropertiesScan
public class AuthServiceApplication {

    public static void main(String[] args) {
        // Starts Spring Boot, applies Flyway V1 migration, generates RSA key, and registers in Eureka.
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
