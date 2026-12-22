package com.company.project.product.config;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;

/** Stateless OAuth2 resource server: every API call must carry a valid bearer token. */
/**
 * FILE ROLE: Spring Security resource-server filter chain for product-service.
 * WHY IT EXISTS: Protects every /api/products/** endpoint with stateless JWT auth
 * while leaving health, info, and Swagger docs publicly reachable.
 *
 * DATA FLOW: Inbound request from api-gateway -> validates Bearer JWT via
 * config/JwtDecoderConfig.java -> maps `roles` claim to ROLE_* authorities
 * -> forwards authenticated @AuthenticationPrincipal Jwt to ProductController.
 *
 * CONNECTIONS: Also imported directly by src/test/.../ProductControllerTest.java.
 *
 * CRUD DATA FLOW (step 6):
 * - PREVIOUS FILE: api-gateway/src/main/resources/application.yml (routed /api/products/**)
 * - NEXT FILE:     config/JwtDecoderConfig.java (verifies JWT), then product/ProductController.java
 * - ON FAILURE:    returns HTTP 401 directly to api-gateway (bypasses GlobalExceptionHandler.java)
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    // Public GET endpoints reachable without a JWT (probes + OpenAPI UI).
    private static final String[] PUBLIC_GET_ENDPOINTS = {
        "/actuator/health/**",
        "/actuator/info",
        "/v3/api-docs/**",
        "/swagger-ui/**",
        "/swagger-ui.html"
    };

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // Disable CSRF for stateless Bearer-token REST APIs.
                .csrf(AbstractHttpConfigurer::disable)
                // Do not store authentication state in HTTP sessions.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Allow anonymous health/docs checks.
                        .requestMatchers(HttpMethod.GET, PUBLIC_GET_ENDPOINTS).permitAll()
                        // Require a valid JWT on every /api/products/** request.
                        .anyRequest().authenticated())
                // Wire OAuth2 JWT resource server and emit RFC 9457 JSON on filter-chain 401/403.
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint((req, res, ex) -> {
                            new BearerTokenAuthenticationEntryPoint().commence(req, res, ex);
                            writeProblem(res, HttpStatus.UNAUTHORIZED, "Unauthorized", "Authentication is required to access this resource.");
                        })
                        .accessDeniedHandler((req, res, ex) -> {
                            new BearerTokenAccessDeniedHandler().handle(req, res, ex);
                            writeProblem(res, HttpStatus.FORBIDDEN, "Forbidden", "You do not have permission to access this resource.");
                        }))
                .build();
    }

    // Writes RFC 9457 application/problem+json for filter-chain rejections that bypass @RestControllerAdvice.
    private static void writeProblem(HttpServletResponse response, HttpStatus status, String title, String detail) throws IOException {
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write("{\"title\":\"" + title + "\",\"status\":" + status.value() + ",\"detail\":\"" + detail + "\"}");
    }

    // Converts JWT `roles` claim (e.g. ["USER"]) into Spring ROLE_* GrantedAuthorities.
    static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
