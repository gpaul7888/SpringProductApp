package com.company.project.auth.config;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.JWKSource;
import com.nimbusds.jose.proc.SecurityContext;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.time.Clock;
import java.util.Base64;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * RSA signing key and JWT encoder/decoder.
 *
 * <p>The key pair is generated at startup, so tokens become invalid when this service restarts.
 * That is fine for learning; in production load the key from a secret store (Vault, KMS, a
 * mounted keystore) and rotate it by publishing several keys in the JWK set.
 */
/**
 * FILE ROLE: RSA-2048 signing key, JwtEncoder, JwtDecoder, and UTC Clock beans.
 * WHY IT EXISTS: Provides asymmetric cryptography (RS256) so auth-service signs
 * tokens with the private key while other services verify using only the public key.
 *
 * CONNECTIONS & DATA FLOW:
 * - rsaSigningKey() -> auth/JwksController.java (exposes public key at /.well-known/jwks.json).
 * - jwkSource() -> jwtEncoder() -> auth/TokenService.java (signs JWTs on login/signup).
 * - jwtDecoder() -> config/SecurityConfig.java (verifies JWTs on /api/users/me).
 * - clock() -> auth/TokenService.java (injectable UTC time for testability).
 * - Note: ephemeral startup key; restarting auth-service invalidates issued tokens.
 *
 * CRUD DATA FLOW (crypto provider):
 * - PREVIOUS FILE: config/JwtProperties.java (issuer config)
 * - NEXT FILE:     auth/TokenService.java (signing), auth/JwksController.java (public key),
 *                  & config/SecurityConfig.java (verifying /api/users/me)
 */
@Configuration(proxyBeanMethods = false)
public class JwtKeyConfig {

    private static final Logger log = LoggerFactory.getLogger(JwtKeyConfig.class);

    // Loads persistent PEM RSA keys when configured, otherwise generates an ephemeral key for local dev.
    @Bean
    RSAKey rsaSigningKey(JwtProperties properties) {
        if (properties.hasPersistentKey()) {
            log.info("Loading persistent RSA signing key from configuration");
            return loadRsaKey(properties.privateKeyPem(), properties.publicKeyPem(), properties.keyId());
        }
        log.warn("No persistent JWT key configured; generating an ephemeral RSA key (restarts invalidate existing tokens)");
        return generateRsaKey();
    }

    // Wraps the signing key in an immutable JWK source required by NimbusJwtEncoder.
    @Bean
    JWKSource<SecurityContext> jwkSource(RSAKey rsaSigningKey) {
        return new ImmutableJWKSet<>(new JWKSet(rsaSigningKey));
    }

    // Creates the RS256 token signer injected into TokenService.
    @Bean
    JwtEncoder jwtEncoder(JWKSource<SecurityContext> jwkSource) {
        return new NimbusJwtEncoder(jwkSource);
    }

    /** Decoder for this service's own protected endpoints (e.g. {@code /api/users/me}). */
    @Bean
    JwtDecoder jwtDecoder(RSAKey rsaSigningKey, JwtProperties properties) throws JOSEException {
        // Verify signatures directly with the local RSA public key (no HTTP call needed).
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withPublicKey(rsaSigningKey.toRSAPublicKey()).build();
        // Validate expiry, not-before, and expected `iss` claim from JwtProperties.
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(properties.issuer()));
        return decoder;
    }

    // Supplies UTC time to TokenService (injecting Clock makes tests deterministic).
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    // Parses PKCS#8 private PEM and X.509 public PEM into a Nimbus RSAKey (supports literal "\n" from env vars).
    public static RSAKey loadRsaKey(String privateKeyPem, String publicKeyPem, String configuredKeyId) {
        try {
            KeyFactory keyFactory = KeyFactory.getInstance("RSA");
            byte[] privateDer = decodePem(privateKeyPem, "PRIVATE KEY");
            byte[] publicDer = decodePem(publicKeyPem, "PUBLIC KEY");
            RSAPrivateKey privateKey = (RSAPrivateKey) keyFactory.generatePrivate(new PKCS8EncodedKeySpec(privateDer));
            RSAPublicKey publicKey = (RSAPublicKey) keyFactory.generatePublic(new X509EncodedKeySpec(publicDer));
            String keyId = (configuredKeyId != null && !configuredKeyId.isBlank())
                    ? configuredKeyId.trim()
                    : UUID.randomUUID().toString();
            return new RSAKey.Builder(publicKey)
                    .privateKey(privateKey)
                    .keyID(keyId)
                    .keyUse(KeyUse.SIGNATURE)
                    .algorithm(JWSAlgorithm.RS256)
                    .build();
        } catch (NoSuchAlgorithmException | InvalidKeySpecException | IllegalArgumentException ex) {
            throw new IllegalStateException("Failed to load configured RSA key pair", ex);
        }
    }

    // Strips PEM header/footer and whitespace (including escaped "\n") and Base64-decodes DER bytes.
    private static byte[] decodePem(String pem, String type) {
        String normalised = pem.replace("\\n", "\n")
                .replace("-----BEGIN " + type + "-----", "")
                .replace("-----END " + type + "-----", "")
                .replaceAll("\\s+", "");
        return Base64.getDecoder().decode(normalised);
    }

    // Builds a fresh 2048-bit RSA keypair with a random key ID (`kid`) tagged for RS256 signing.
    public static RSAKey generateRsaKey() {
        try {
            // Request the JVM's RSA key-pair generator.
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            // 2048-bit modulus is the standard baseline for RS256 signatures.
            generator.initialize(2048);
            // Generate public + private key material.
            KeyPair keyPair = generator.generateKeyPair();
            // Package the pair as a Nimbus RSAKey JWK with metadata used in JWT headers and JWKS.
            return new RSAKey.Builder((RSAPublicKey) keyPair.getPublic())
                    .privateKey((RSAPrivateKey) keyPair.getPrivate())
                    // Random `kid` lets resource servers detect key changes after restart.
                    .keyID(UUID.randomUUID().toString())
                    // Mark key strictly for digital signatures (not encryption).
                    .keyUse(KeyUse.SIGNATURE)
                    // Declare RSA + SHA-256 signing algorithm.
                    .algorithm(JWSAlgorithm.RS256)
                    .build();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("RSA algorithm not available", ex);
        }
    }
}
