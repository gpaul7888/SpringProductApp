package com.company.project.auth.auth;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Publishes the PUBLIC part of the signing key. Resource servers (product-service) download it
 * and verify tokens locally, so they never need a shared secret or a call per request.
 */
/**
 * FILE ROLE: Public JWKS endpoint (GET /.well-known/jwks.json).
 * WHY IT EXISTS: Shares the RSA PUBLIC key so resource servers verify JWT
 * signatures locally without holding private keys or calling auth-service per request.
 *
 * DATA FLOW:
 * - Key source: RSAKey bean from config/JwtKeyConfig.java (`.toPublicJWK()` strips private key).
 * - Permitted anonymously in config/SecurityConfig.java.
 * - Consumed by: product-service config/JwtDecoderConfig.java via
 *   `http://auth-service/.well-known/jwks.json` (resolved through Eureka).
 *
 * CRUD DATA FLOW (public-key lookup):
 * - PREVIOUS FILE: config/JwtKeyConfig.java (RSAKey bean)
 * - NEXT FILE:     product-service/.../config/JwtDecoderConfig.java (caches public key)
 */
@RestController
@Tag(name = "Authentication")
class JwksController {

    // Pre-computed JSON object containing ONLY the public JWK (private modulus stripped).
    private final Map<String, Object> publicJwkSet;

    JwksController(RSAKey rsaSigningKey) {
        // Call .toPublicJWK() so private key material is never exposed over HTTP.
        this.publicJwkSet = new JWKSet(rsaSigningKey.toPublicJWK()).toJSONObject();
    }

    // Standard well-known URI polled by Spring Security OAuth2 resource servers (product-service).
    @GetMapping("/.well-known/jwks.json")
    @Operation(summary = "Public keys used to verify access tokens")
    Map<String, Object> jwks() {
        return publicJwkSet;
    }
}
