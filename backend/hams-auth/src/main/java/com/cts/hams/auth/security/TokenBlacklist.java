package com.cts.hams.auth.security;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * In-memory JWT revocation cache keyed by jti -> token-expiry epoch ms.
 * On logout we add the jti so subsequent requests bearing the same token
 * are rejected.
 *
 * NOTE: in a multi-instance deployment this needs to be backed by Redis
 * or a similar shared store. The interface is small enough that a Redis
 * implementation can drop in without touching callers.
 */
@Component
public class TokenBlacklist {

    private final Map<String, Long> revoked = new ConcurrentHashMap<>();
    private final ScheduledExecutorService gc =
            Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "jwt-blacklist-gc");
                t.setDaemon(true);
                return t;
            });

    public TokenBlacklist() {
        gc.scheduleAtFixedRate(this::sweep, 5, 5, TimeUnit.MINUTES);
    }

    public void revoke(String jti, long expiryEpochMs) {
        if (jti != null) revoked.put(jti, expiryEpochMs);
    }

    public boolean isRevoked(String jti) {
        if (jti == null) return false;
        Long exp = revoked.get(jti);
        if (exp == null) return false;
        if (System.currentTimeMillis() > exp) {
            revoked.remove(jti);
            return false;
        }
        return true;
    }

    private void sweep() {
        long now = System.currentTimeMillis();
        revoked.entrySet().removeIf(e -> e.getValue() < now);
    }
}
