package com.company.project.auth.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Type-safe, immutable binding of {@code app.jwt.*} properties.
 *
 * @param issuer         value written to the {@code iss} claim and checked when decoding
 * @param accessTokenTtl lifetime of an access token (e.g. {@code 1h})
 * @param keyId          optional JWK key ID ({@code kid}) when loading persistent PEM keys
 * @param privateKeyPem  optional PKCS#8 PEM RSA private key (env {@code JWT_PRIVATE_KEY_PEM})
 * @param publicKeyPem   optional X.509 PEM RSA public key (env {@code JWT_PUBLIC_KEY_PEM})
 */
/**
 * FILE ROLE: Typed configuration record binding `app.jwt.*` properties.
 * WHY IT EXISTS: Fails fast at startup (@Validated) if issuer or TTL is missing,
 * instead of failing later when someone tries to log in.
 *
 * DATA FLOW: auth-service/src/main/resources/application.yml (or env vars
 * JWT_ISSUER, JWT_TTL, JWT_PRIVATE_KEY_PEM, JWT_PUBLIC_KEY_PEM)
 * -> AuthServiceApplication (@ConfigurationPropertiesScan)
 * -> JwtKeyConfig (decoder issuer check + optional persistent keys) & TokenService (`iss`, `exp`).
 *
 * CRUD DATA FLOW (config wiring):
 * - PREVIOUS FILE: auth-service/src/main/resources/application.yml
 * - NEXT FILE:     config/JwtKeyConfig.java & auth/TokenService.java
 */
@Validated
@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        @NotBlank String issuer,
        @NotNull Duration accessTokenTtl,
        String keyId,
        String privateKeyPem,
        String publicKeyPem) {

    // Convenience constructor for tests/callers specifying only issuer and TTL (ephemeral key mode).
    public JwtProperties(String issuer, Duration accessTokenTtl) {
        this(issuer, accessTokenTtl, null, null, null);
    }

    // Never leak PEM private key material if properties are logged.
    @Override
    public String toString() {
        return "JwtProperties[issuer=" + issuer + ", accessTokenTtl=" + accessTokenTtl + ", persistentKey=" + hasPersistentKey() + "]";
    }

    // Returns true only when both public and private PEM values are configured.
    public boolean hasPersistentKey() {
        return privateKeyPem != null && !privateKeyPem.isBlank()
                && publicKeyPem != null && !publicKeyPem.isBlank();
    }
}
