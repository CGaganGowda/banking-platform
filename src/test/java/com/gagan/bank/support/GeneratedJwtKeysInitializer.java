package com.gagan.bank.support;

import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.Map;

/**
 * Supplies a freshly generated RSA key pair for {@code security.jwt.public-key} / {@code security.jwt.private-key}
 * in every Spring test context, so no private key has to be committed to the repository.
 * <p>
 * Registered through {@code META-INF/spring.factories} on the test classpath. The pair is generated once per JVM,
 * so all (cached) test contexts share the same keys, and it is added with the highest precedence so it wins over
 * any value in a properties/YAML file.
 */
public class GeneratedJwtKeysInitializer implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final KeyPair KEY_PAIR = generate();

    @Override
    public void initialize(ConfigurableApplicationContext applicationContext) {
        Map<String, Object> keys = Map.of(
                "security.jwt.public-key", Base64.getEncoder().encodeToString(KEY_PAIR.getPublic().getEncoded()),
                "security.jwt.private-key", Base64.getEncoder().encodeToString(KEY_PAIR.getPrivate().getEncoded())
        );
        applicationContext.getEnvironment().getPropertySources().addFirst(new MapPropertySource("generatedJwtKeys", keys));
    }

    private static KeyPair generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("RSA is not available in this JVM", e);
        }
    }
}
