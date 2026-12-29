package com.gagan.bank.configuration;

import com.gagan.bank.enums.Role;
import com.gagan.bank.model.User;
import com.gagan.bank.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Creates the first administrator on startup. Disabled unless {@code bank.bootstrap-admin.username} is set
 * (e.g. via the BANK_BOOTSTRAP_ADMIN_USERNAME / BANK_BOOTSTRAP_ADMIN_PASSWORD environment variables).
 * Does nothing when that username already exists, so it is safe to leave configured.
 */
@Slf4j
@Component
@ConditionalOnExpression("!'${bank.bootstrap-admin.username:}'.isEmpty()")
public class AdminBootstrapRunner implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String username;
    private final String password;

    public AdminBootstrapRunner(UserRepository userRepository,
                                PasswordEncoder passwordEncoder,
                                @Value("${bank.bootstrap-admin.username}") String username,
                                @Value("${bank.bootstrap-admin.password:}") String password) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.username = username;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (password.isBlank()) {
            throw new IllegalStateException("bank.bootstrap-admin.password must be set when bank.bootstrap-admin.username is set");
        }
        if (userRepository.existsByUsername(username)) {
            log.info("Bootstrap admin '{}' already exists; skipping", username);
            return;
        }
        User admin = new User();
        admin.setUsername(username);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(Role.ROLE_ADMIN);
        userRepository.save(admin);
        log.info("Created bootstrap admin '{}'", username);
    }
}
