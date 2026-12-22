package com.company.project.discovery;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

/**
 * Service registry. Every other service registers here under its {@code spring.application.name},
 * and callers resolve {@code lb://<name>} / {@code http://<name>} through it.
 */
/**
 * FILE ROLE: Entry point for the Eureka service discovery server (:8761).
 * WHY IT EXISTS: Hosts the live registry of running service instances so callers
 * use logical names (lb://auth-service, http://auth-service) instead of fixed ports.
 *
 * DATA FLOW & CONNECTIONS:
 * - Started first by start-all.sh / start-all.cmd.
 * - Configured by discovery-server/src/main/resources/application.yml.
 * - Receives registrations and heartbeats from:
 *   api-gateway, auth-service, and product-service.
 * - Serves the registry lookup table that lets api-gateway route requests and
 *   lets product-service call auth-service (JWKS + /api/users/me).
 *
 * CRUD DATA FLOW (side lookup):
 * - PREVIOUS FILE: api-gateway/src/main/resources/application.yml (or product-service HttpClientConfig.java)
 * - NEXT FILE:     returns instance address -> product-service SecurityConfig.java (or auth-service)
 */
@SpringBootApplication
// @EnableEurekaServer activates the Eureka registry dashboard and REST endpoints (/eureka/**).
@EnableEurekaServer
public class DiscoveryServerApplication {

    public static void main(String[] args) {
        // Boots the embedded server and starts the Eureka registry using application.yml.
        SpringApplication.run(DiscoveryServerApplication.class, args);
    }
}
