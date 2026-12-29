package com.gagan.bank.security;

import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RSAKeyConfigTest {

    private final RSAKeyConfig config = new RSAKeyConfig();

    private KeyPair keyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        return generator.generateKeyPair();
    }

    @Test
    void shouldLoadPlainSingleLineBase64Keys() throws Exception {
        KeyPair pair = keyPair();
        String privateKey = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
        String publicKey = Base64.getEncoder().encodeToString(pair.getPublic().getEncoded());

        RSAPrivateKey loadedPrivate = config.rsaPrivateKey(privateKey);
        RSAPublicKey loadedPublic = config.rsaPublicKey(publicKey);

        assertEquals(((RSAPrivateKey) pair.getPrivate()).getPrivateExponent(), loadedPrivate.getPrivateExponent());
        assertEquals(((RSAPublicKey) pair.getPublic()).getModulus(), loadedPublic.getModulus());
    }

    @Test
    void shouldLoadPemWithHeadersAndLiteralBackslashNSequences() throws Exception {
        KeyPair pair = keyPair();
        String body = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(pair.getPrivate().getEncoded());
        // exactly what a PEM pasted into an env var / .env file looks like: "\n" is backslash + n, not a newline
        String pem = "-----BEGIN PRIVATE KEY-----\\n" + body.replace("\n", "\\n") + "\\n-----END PRIVATE KEY-----\\n";

        RSAPrivateKey loaded = config.rsaPrivateKey(pem);

        assertEquals(((RSAPrivateKey) pair.getPrivate()).getPrivateExponent(), loaded.getPrivateExponent());
    }

    @Test
    void shouldLoadPemWithRealLineBreaks() throws Exception {
        KeyPair pair = keyPair();
        String pem = "-----BEGIN PUBLIC KEY-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(pair.getPublic().getEncoded())
                + "\n-----END PUBLIC KEY-----\n";

        RSAPublicKey loaded = config.rsaPublicKey(pem);

        assertEquals(((RSAPublicKey) pair.getPublic()).getModulus(), loaded.getModulus());
    }

    @Test
    void shouldLoadQuotedPemWithDoubleEscapedNewlines() throws Exception {
        KeyPair pair = keyPair();
        String body = Base64.getEncoder().encodeToString(pair.getPrivate().getEncoded());
        String pem = "\"-----BEGIN PRIVATE KEY-----\\\\n" + body + "\\\\n-----END PRIVATE KEY-----\"";

        RSAPrivateKey loaded = config.rsaPrivateKey(pem);

        assertEquals(((RSAPrivateKey) pair.getPrivate()).getPrivateExponent(), loaded.getPrivateExponent());
    }
}
