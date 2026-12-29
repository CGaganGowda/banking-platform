package com.gagan.bank.security;

import com.gagan.bank.exception.TooManyLoginAttemptsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Limits repeated failed logins per username: after {@code maxFailures} failures within the window the
 * username is locked for {@code lockout}. State is held in memory, so it is per application instance; use a
 * shared store (e.g. Redis) or an API gateway rate limiter if the service is scaled horizontally.
 * <p>
 * Trade-off: because the key is the username, someone can deliberately lock out a known username.
 */
@Component
public class LoginAttemptService {

    private static final int CLEANUP_THRESHOLD = 10_000;

    private final int maxFailures;
    private final Duration lockout;
    private final ConcurrentHashMap<String, Attempts> attempts = new ConcurrentHashMap<>();

    public LoginAttemptService(
            @Value("${security.login.max-failures:5}") int maxFailures,
            @Value("${security.login.lockout:15m}") Duration lockout) {
        this.maxFailures = maxFailures;
        this.lockout = lockout;
    }

    public void assertNotLocked(String username) {
        Attempts current = attempts.get(key(username));
        if (current != null && current.lockedUntil != null) {
            if (Instant.now().isBefore(current.lockedUntil)) {
                throw new TooManyLoginAttemptsException("Too many failed login attempts. Please try again later.");
            }
            attempts.remove(key(username), current);
        }
    }

    public void recordFailure(String username) {
        if (attempts.size() > CLEANUP_THRESHOLD) {
            Instant now = Instant.now();
            attempts.values().removeIf(a -> a.lockedUntil == null || now.isAfter(a.lockedUntil));
        }
        attempts.compute(key(username), (k, existing) -> {
            Attempts updated = existing == null ? new Attempts() : existing;
            updated.failures++;
            if (updated.failures >= maxFailures) {
                updated.lockedUntil = Instant.now().plus(lockout);
            }
            return updated;
        });
    }

    public void recordSuccess(String username) {
        attempts.remove(key(username));
    }

    private String key(String username) {
        return username == null ? "" : username.toLowerCase(Locale.ROOT);
    }

    private static final class Attempts {
        private int failures;
        private Instant lockedUntil;
    }
}
