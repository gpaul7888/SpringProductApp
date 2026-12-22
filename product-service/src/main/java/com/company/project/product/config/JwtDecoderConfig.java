package com.company.project.product.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.web.client.RestTemplate;

/**
 * Verifies access tokens locally using auth-service's PUBLIC keys (JWKS).
 * The key set is downloaded once and cached; an unknown key id triggers a refresh,
 * so a restarted auth-service (new key) is picked up automatically.
 */
/**
 * FILE ROLE: JwtDecoder bean verifying RS256 bearer tokens against auth-service JWKS.
 * WHY IT EXISTS: Enables stateless, local signature + issuer verification with
 * no shared secret and no network call on every request (keys are cached).
 *
 * DATA FLOW:
 * - Fetches public keys from `http://auth-service/.well-known/jwks.json`
 *   (served by auth-service JwksController) via loadBalancedRestTemplate from
 *   HttpClientConfig (resolved through Eureka).
 * - Injected into Spring Security's OAuth2 filter chain (config/SecurityConfig.java).
 *
 * CRUD DATA FLOW (JWT verification step):
 * - PREVIOUS FILE: config/SecurityConfig.java
 * - NEXT FILE:     config/HttpClientConfig.java -> auth-service/.../JwksController.java (cached)
 * - RETURN FLOW:   verified Jwt -> config/SecurityConfig.java -> product/ProductController.java
 */
@Configuration(proxyBeanMethods = false)
public class JwtDecoderConfig {

    @Bean
    JwtDecoder jwtDecoder(AuthServiceProperties properties, RestTemplate loadBalancedRestTemplate) {
        // Point NimbusJwtDecoder at auth-service's JWKS URL using the Eureka-aware RestTemplate.
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri())
                .restOperations(loadBalancedRestTemplate)
                .build();
        // Enforce standard timestamp checks PLUS exact `iss` match against AuthServiceProperties.
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        return decoder;
    }
}
