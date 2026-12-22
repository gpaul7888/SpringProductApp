package com.company.project.auth.config;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.jwk.RSAKey;
import java.util.Base64;
import org.junit.jupiter.api.Test;

/**
 * FILE ROLE: Unit test for persistent PEM RSA key loading in JwtKeyConfig.
 */
class JwtKeyConfigTest {

    @Test
    void loadsConfiguredPemKeyPairWithStableKeyId() throws Exception {
        RSAKey generated = JwtKeyConfig.generateRsaKey();
        String privatePem = toPem("PRIVATE KEY", generated.toRSAPrivateKey().getEncoded());
        String publicPem = toPem("PUBLIC KEY", generated.toRSAPublicKey().getEncoded());

        RSAKey loaded = JwtKeyConfig.loadRsaKey(privatePem.replace("\n", "\\n"), publicPem, "prod-key-1");

        assertThat(loaded.getKeyID()).isEqualTo("prod-key-1");
        assertThat(loaded.toRSAPublicKey().getModulus()).isEqualTo(generated.toRSAPublicKey().getModulus());
        assertThat(loaded.toRSAPrivateKey().getPrivateExponent()).isEqualTo(generated.toRSAPrivateKey().getPrivateExponent());
    }

    private static String toPem(String type, byte[] der) {
        return "-----BEGIN " + type + "-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(der)
                + "\n-----END " + type + "-----";
    }
}
