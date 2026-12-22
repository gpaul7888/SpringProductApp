package com.company.project.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Edge service. Routes are declared in {@code application.yml}; {@code lb://service-name}
 * URIs are resolved through Eureka and load-balanced across instances.
 */
/**
 * FILE ROLE: Entry point for the API gateway (:8090).
 * WHY IT EXISTS: Gives the frontend one stable backend URL and centralises
 * routing, CORS, and load balancing in front of the microservices.
 *
 * DATA FLOW & CONNECTIONS:
 * - Inbound: receives all /api/** calls forwarded by frontend/proxy.conf.json
 *   (or direct clients targeting http://localhost:8090).
 * - Discovery: reads service locations from discovery-server (Eureka :8761).
 * - Outbound: routes declared in api-gateway/src/main/resources/application.yml
 *   forward /api/auth/** & /api/users/** to auth-service (:8082) and
 *   /api/products/** to product-service (:8081).
 * - Note: does not validate JWTs itself; each service verifies tokens locally.
 *
 * CRUD DATA FLOW (step 5):
 * - PREVIOUS FILE: frontend/proxy.conf.json (strict JSON, forwards /api/** to :8090)
 * - NEXT FILE:     api-gateway/src/main/resources/application.yml (via discovery-server)
 *                  -> product-service SecurityConfig.java (or auth-service SecurityConfig.java)
 * - RETURN FLOW:   relays response back to frontend/proxy.conf.json -> auth.interceptor.ts
 */
@SpringBootApplication
public class ApiGatewayApplication {

    public static void main(String[] args) {
        // Boots reactive Netty server, loads gateway routes from application.yml, and registers in Eureka.
        SpringApplication.run(ApiGatewayApplication.class, args);
    }
}
