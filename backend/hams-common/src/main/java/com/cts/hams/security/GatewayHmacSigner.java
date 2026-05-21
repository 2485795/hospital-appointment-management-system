package com.cts.hams.security;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Computes / verifies HMAC-SHA256 signatures over identity headers so that
 * a malicious caller cannot bypass the gateway by setting X-Auth-* headers
 * directly on a downstream service port.
 *
 * Canonical signing string:
 *   userId + "|" + role + "|" + email + "|" + timestamp
 */
public final class GatewayHmacSigner {

    public static final String HEADER_USER_ID    = "X-Auth-User-Id";
    public static final String HEADER_ROLE       = "X-Auth-Role";
    public static final String HEADER_EMAIL      = "X-Auth-Email";
    public static final String HEADER_TIMESTAMP  = "X-Internal-Timestamp";
    public static final String HEADER_SIGNATURE  = "X-Internal-Signature";

    /** Reject requests whose timestamp drifts more than this from server clock. */
    public static final long MAX_CLOCK_SKEW_MS = 5 * 60 * 1000L;

    private static final String HMAC_ALGO = "HmacSHA256";

    private GatewayHmacSigner() {}

    public static String canonical(String userId, String role, String email, String timestamp) {
        return safe(userId) + "|" + safe(role) + "|" + safe(email) + "|" + safe(timestamp);
    }

    public static String sign(String secret, String userId, String role, String email, String timestamp) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "INTERNAL_GATEWAY_SECRET is not configured");
        }
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
            byte[] raw = mac.doFinal(
                    canonical(userId, role, email, timestamp).getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute gateway HMAC", ex);
        }
    }

    /** Constant-time signature compare + clock-skew check. */
    public static boolean verify(String secret,
                                 String userId, String role, String email,
                                 String timestamp, String signature) {

        if (secret == null || secret.isBlank() || signature == null || timestamp == null) {
            return false;
        }
        long ts;
        try {
            ts = Long.parseLong(timestamp);
        } catch (NumberFormatException ex) {
            return false;
        }
        if (Math.abs(System.currentTimeMillis() - ts) > MAX_CLOCK_SKEW_MS) {
            return false;
        }
        String expected = sign(secret, userId, role, email, timestamp);
        return constantTimeEquals(expected, signature);
    }

    private static boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        byte[] x = a.getBytes(StandardCharsets.UTF_8);
        byte[] y = b.getBytes(StandardCharsets.UTF_8);
        if (x.length != y.length) return false;
        int r = 0;
        for (int i = 0; i < x.length; i++) r |= x[i] ^ y[i];
        return r == 0;
    }

    private static String safe(String s) {
        return s == null ? "" : s;
    }
}
