package com.cts.hams.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory login throttle. Tracks failed attempts per email address and
 * locks the account out for {@code lockoutMinutes} after
 * {@code maxAttempts} consecutive failures.
 *
 * For multi-instance deployments back this with Redis (same interface).
 */
@Service
public class LoginThrottlingService {

    @Value("${auth.login.max-attempts:5}")
    private int maxAttempts;

    @Value("${auth.login.lockout-minutes:15}")
    private int lockoutMinutes;

    private static class State {
        int failures;
        Instant lockedUntil;
    }

    private final Map<String, State> attempts = new ConcurrentHashMap<>();

    public boolean isLocked(String email) {
        State s = attempts.get(key(email));
        if (s == null || s.lockedUntil == null) return false;
        if (Instant.now().isAfter(s.lockedUntil)) {
            attempts.remove(key(email));
            return false;
        }
        return true;
    }

    public void recordFailure(String email) {
        attempts.compute(key(email), (k, s) -> {
            if (s == null) s = new State();
            s.failures++;
            if (s.failures >= maxAttempts) {
                s.lockedUntil = Instant.now().plusSeconds(lockoutMinutes * 60L);
            }
            return s;
        });
    }

    public void recordSuccess(String email) {
        attempts.remove(key(email));
    }

    private String key(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
