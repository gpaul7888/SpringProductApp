package com.company.project.auth.config;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.factory.PasswordEncoderFactories;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Stateless security: no HTTP session, no CSRF token (the API is called with a bearer token,
 * not a cookie). Signup/login and the public key endpoint are open; everything else needs a JWT.
 */
/**
 * FILE ROLE: Spring Security filter chain & authentication beans for auth-service.
 * WHY IT EXISTS: Enforces stateless bearer-token auth, opens public endpoints
 * (signup, login, JWKS, health, Swagger), and defines password hashing + auth manager.
 *
 * DATA FLOW:
 * - Every inbound HTTP request passes through securityFilterChain first.
 * - Protected routes (e.g. GET /api/users/me) validate the JWT using JwtDecoder
 *   (from config/JwtKeyConfig.java) and map `roles` -> ROLE_* authorities.
 * - passwordEncoder() and authenticationManager() are injected into auth/AuthService.java.
 * - AuthenticationManager delegates user lookup to user/AppUserDetailsService.java.
 *
 * CRUD DATA FLOW (auth/user entry gate):
 * - PREVIOUS FILE: api-gateway/src/main/resources/application.yml (or product-service UserClient.java)
 * - NEXT FILE:     auth/AuthController.java (/api/auth/**), auth/JwksController.java (JWKS),
 *                  or user/UserController.java (/api/users/me, after JWT check)
 * - ON FAILURE:    returns HTTP 401 directly (bypasses GlobalExceptionHandler.java)
 */
@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

    // GET paths accessible without a Bearer token (JWKS, health probes, OpenAPI docs).
    private static final String[] PUBLIC_GET_ENDPOINTS = {
        "/.well-known/jwks.json",
        "/actuator/health/**",
        "/actuator/info",
        "/v3/api-docs/**",
        "/swagger-ui/**",
        "/swagger-ui.html"
    };

    // Builds the main HTTP security filter chain evaluated on every incoming request.
    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                // Disable CSRF because authentication uses Authorization headers, not cookies.
                .csrf(AbstractHttpConfigurer::disable)
                // Never create or read an HttpSession; every request must carry its own JWT.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Declare URL authorisation rules from most specific to fallback.
                .authorizeHttpRequests(auth -> auth
                        // Allow anonymous signup and login POST calls.
                        .requestMatchers(HttpMethod.POST, "/api/auth/signup", "/api/auth/login").permitAll()
                        // Allow anonymous GET access to public key, health, and Swagger endpoints.
                        .requestMatchers(HttpMethod.GET, PUBLIC_GET_ENDPOINTS).permitAll()
                        // Require a valid JWT for everything else (e.g. GET /api/users/me).
                        .anyRequest().authenticated())
                // Enable OAuth2 Bearer JWT validation and emit RFC 9457 JSON on filter-chain 401/403.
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

    /** Delegating encoder: hashes with BCrypt today and stays able to verify/upgrade other formats later. */
    @Bean
    PasswordEncoder passwordEncoder() {
        return PasswordEncoderFactories.createDelegatingPasswordEncoder();
    }

    // Wires DaoAuthenticationProvider with AppUserDetailsService and BCrypt PasswordEncoder.
    @Bean
    AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    /** Maps the {@code roles} claim (e.g. ["USER"]) to Spring authorities (ROLE_USER). */
    static JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        // Read roles from our custom `roles` claim instead of default `scope`/`scp`.
        authorities.setAuthoritiesClaimName("roles");
        // Add Spring Security's standard "ROLE_" prefix to match hasRole(...) conventions.
        authorities.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return converter;
    }
}
