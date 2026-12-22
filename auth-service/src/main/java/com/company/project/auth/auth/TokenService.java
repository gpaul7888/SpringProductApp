package com.company.project.auth.auth;

import com.company.project.auth.auth.dto.AuthResponse;
import com.company.project.auth.config.JwtProperties;
import com.company.project.auth.user.AppUser;
import com.company.project.auth.user.UserResponse;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/** Issues RS256-signed access tokens. Other services verify them with the public JWKS only. */
/**
 * FILE ROLE: RS256 JWT minting service.
 * WHY IT EXISTS: Encapsulates token claim structure, expiry, and signing in one
 * place so issued tokens stay consistent across signup and login.
 *
 * DATA FLOW:
 * - Inbound: called by AuthService with a persisted AppUser entity.
 * - Uses JwtEncoder (private RSA key from config/JwtKeyConfig.java),
 *   JwtProperties (issuer + TTL from application.yml), and Clock.
 * - Outbound: wraps token + metadata + UserResponse into AuthResponse.
 * - Claims emitted here (`sub`, `iss`, `email`, `name`, `roles`) are read by:
 *   auth-service SecurityConfig/UserController,
 *   product-service SecurityConfig/JwtDecoderConfig/CurrentUser, and
 *   frontend auth.service.ts (via expiresIn & user fields).
 *
 * CONNECTIONS: Tested by src/test/.../auth/TokenServiceTest.java.
 *
 * CRUD DATA FLOW (auth return step):
 * - PREVIOUS FILE: auth/AuthService.java (with persisted user/AppUser.java)
 * - NEXT FILE:     dto/AuthResponse.java (plus user/UserResponse.java) -> AuthController.java
 */
@Service
public class TokenService {

    // Standardised custom JWT claim names shared with product-service.
    public static final String CLAIM_EMAIL = "email";
    public static final String CLAIM_NAME = "name";
    public static final String CLAIM_ROLES = "roles";

    // Encodes and signs JWTs using the RSA private key configured in JwtKeyConfig.
    private final JwtEncoder jwtEncoder;
    // Holds configured issuer and token TTL from application.yml.
    private final JwtProperties properties;
    // Injectable UTC clock used to compute `iat` and `exp`.
    private final Clock clock;

    public TokenService(JwtEncoder jwtEncoder, JwtProperties properties, Clock clock) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
        this.clock = clock;
    }

    // Mints a signed RS256 access token plus API response wrapper for the given user.
    public AuthResponse issueFor(AppUser user) {
        // Capture current UTC timestamp once so `iat` and `exp` stay aligned.
        Instant now = clock.instant();
        // Assemble the JWT payload claims.
        JwtClaimsSet claims = JwtClaimsSet.builder()
                // `iss`: identifies auth-service as the token issuer.
                .issuer(properties.issuer())
                // `iat`: issuance time.
                .issuedAt(now)
                // `exp`: expiration time (now + configured TTL).
                .expiresAt(now.plus(properties.accessTokenTtl()))
                // `sub`: immutable user UUID used as owner ID in product-service.
                .subject(user.getId().toString())
                // Custom claim carrying user's normalised email.
                .claim(CLAIM_EMAIL, user.getEmail())
                // Custom claim carrying display name (used by product-service & fallback profile).
                .claim(CLAIM_NAME, user.getFullName())
                // Custom claim listing role names for Spring Security authorities.
                .claim(CLAIM_ROLES, List.of(user.getRole().name()))
                .build();
        // Explicitly choose RS256 asymmetric signature algorithm in the JWS header.
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).build();
        // Sign and serialise header.payload.signature into a compact JWT string.
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        // Return token, scheme ("Bearer"), TTL in seconds, and safe user DTO.
        return new AuthResponse(token, "Bearer", properties.accessTokenTtl().toSeconds(), UserResponse.from(user));
    }
}
