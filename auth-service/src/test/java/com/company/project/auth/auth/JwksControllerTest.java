package com.company.project.auth.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.company.project.auth.config.JwtKeyConfig;
import com.nimbusds.jose.jwk.RSAKey;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * FILE ROLE: Unit test ensuring JwksController exposes only public RSA key material.
 * WHY IT EXISTS: Guards against accidentally leaking private key components (d, p, q, dp, dq, qi).
 */
class JwksControllerTest {

    @Test
    @SuppressWarnings("unchecked")
    void exposesPublicJwkWithoutPrivateComponents() {
        RSAKey key = JwtKeyConfig.generateRsaKey();
        JwksController controller = new JwksController(key);

        Map<String, Object> body = controller.jwks();
        List<Map<String, Object>> keys = (List<Map<String, Object>>) body.get("keys");

        assertThat(keys).hasSize(1);
        Map<String, Object> published = keys.getFirst();
        assertThat(published).containsKeys("kty", "kid", "n", "e");
        assertThat(published).doesNotContainKeys("d", "p", "q", "dp", "dq", "qi");
    }
}
