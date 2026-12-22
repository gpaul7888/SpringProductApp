package com.company.project.auth.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.project.auth.auth.dto.AuthResponse;
import com.company.project.auth.config.JwtKeyConfig;
import com.company.project.auth.config.JwtProperties;
import com.company.project.auth.user.AppUser;
import com.company.project.auth.user.Role;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * FILE ROLE: Unit test for TokenService RS256 signing and claims.
 * WHY IT EXISTS: Proves tokens minted with the private RSA key verify cleanly
 * with only the public key and contain the claims downstream services depend on.
 *
 * CONNECTIONS: Exercises auth/TokenService.java, config/JwtKeyConfig.java,
 * config/JwtProperties.java, and user/AppUser.java.
 */
class TokenServiceTest {

    private final RSAKey key = JwtKeyConfig.generateRsaKey();
    private final JwtProperties properties = new JwtProperties("test-issuer", Duration.ofMinutes(30));

    @Test
    void issuesTokenThatVerifiesWithThePublicKeyAndCarriesUserClaims() throws Exception {
        // Freeze time so token issuance is deterministic.
        Clock clock = Clock.fixed(Instant.now(), ZoneOffset.UTC);
        // Construct TokenService using a real Nimbus encoder backed by the generated RSA keypair.
        TokenService tokenService = new TokenService(new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key))), properties, clock);
        // Build an in-memory user and assign a synthetic UUID via reflection (normally DB-generated).
        AppUser user = new AppUser("ada@example.com", "Ada Lovelace", "{noop}x", Role.USER);
        UUID id = UUID.randomUUID();
        ReflectionTestUtils.setField(user, "id", id);

        // Mint the JWT + AuthResponse.
        AuthResponse response = tokenService.issueFor(user);

        // Decode using ONLY the public key (simulating product-service verification).
        Jwt jwt = NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build().decode(response.accessToken());
        // Assert every claim and response field matches the contract.
        assertThat(jwt.getSubject()).isEqualTo(id.toString());
        assertThat(jwt.getClaimAsString("iss")).isEqualTo("test-issuer");
        assertThat(jwt.getClaimAsString(TokenService.CLAIM_EMAIL)).isEqualTo("ada@example.com");
        assertThat(jwt.getClaimAsString(TokenService.CLAIM_NAME)).isEqualTo("Ada Lovelace");
        assertThat(jwt.getClaimAsStringList(TokenService.CLAIM_ROLES)).containsExactly("USER");
        assertThat(response.expiresIn()).isEqualTo(1800);
        assertThat(response.tokenType()).isEqualTo("Bearer");
    }
}
