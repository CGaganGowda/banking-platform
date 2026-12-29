package com.gagan.bank.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.security.KeyFactory;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;


@Configuration
public class RSAKeyConfig {

    @Bean
    public RSAPublicKey rsaPublicKey(
            @Value("${security.jwt.public-key}") String publicKey) {

        try {
            byte[] decoded = decodeKey(publicKey);

            X509EncodedKeySpec keySpec = new X509EncodedKeySpec(decoded);

            return (RSAPublicKey) KeyFactory.getInstance("RSA").generatePublic(keySpec);

        } catch (Exception ex) {
            throw new IllegalStateException("Failed to load RSA public key" + describe(publicKey), ex);
        }
    }

    @Bean
    public RSAPrivateKey rsaPrivateKey(@Value("${security.jwt.private-key}") String privateKey) {

        try {
            byte[] decoded = decodeKey(privateKey);

            PKCS8EncodedKeySpec keySpec = new PKCS8EncodedKeySpec(decoded);

            return (RSAPrivateKey) KeyFactory.getInstance("RSA").generatePrivate(keySpec);

        } catch (Exception ex) {
            throw new IllegalStateException("Failed to load RSA private key" + describe(privateKey), ex);
        }
    }

    /**
     * Accepts the key as plain single-line Base64 (DER) but also tolerates what usually ends up in an
     * environment variable or .env file when a PEM is pasted: BEGIN/END lines, real line breaks, escaped
     * line breaks (backslash-n, even double-escaped), surrounding quotes and any other stray character.
     */
    static byte[] decodeKey(String key) {
        String cleaned = key
                .replaceAll("-----(BEGIN|END)[A-Z ]*-----", "")
                .replaceAll("\\\\+[nrt]", "")
                .replaceAll("[^A-Za-z0-9+/=]", "");
        return Base64.getDecoder().decode(cleaned);
    }

    /** Non-secret hints (length, first characters, backslash count) to make a bad value easy to diagnose. */
    private static String describe(String value) {
        String start = value.length() > 10 ? value.substring(0, 10) : value;
        long backslashes = value.chars().filter(ch -> ch == '\\').count();
        return " (length=" + value.length() + ", starts with '" + start + "', backslashes=" + backslashes + ")";
    }
}
