package com.cts.hams.gateway.filter;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Base64;
import java.util.List;

/**
 * Validates incoming JWT, then signs the identity envelope (userId, role,
 * email, timestamp) with HMAC-SHA256 using the shared internal-gateway secret.
 * Downstream services verify the signature so that requests cannot bypass the
 * gateway and forge identity headers.
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);
    private static final String HMAC_ALGO = "HmacSHA256";

    @Value("${jwt.secret:}")
    private String jwtSecret;

    @Value("${jwt.issuer:hams-auth}")
    private String jwtIssuer;

    @Value("${internal.gateway.secret:}")
    private String internalGatewaySecret;

    private static final List<String> PUBLIC_PATHS = List.of(
            "/auth/register",
            "/auth/login",
            "/auth/refresh",
            "/v3/api-docs",
            "/swagger-ui",
            "/webjars",
            "/actuator/health",
            "/actuator/info"
    );

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        // Strip any client-supplied identity / signature headers so they can never
        // be forwarded as-is and trick a downstream service.
        ServerHttpRequest stripped = request.mutate()
                .headers(h -> {
                    h.remove("X-Auth-User-Id");
                    h.remove("X-Auth-Role");
                    h.remove("X-Auth-Email");
                    h.remove("X-Internal-Timestamp");
                    h.remove("X-Internal-Signature");
                    h.remove("X-Internal-Gateway");
                })
                .build();

        if (PUBLIC_PATHS.stream().anyMatch(path::startsWith)) {
            return chain.filter(exchange.mutate().request(stripped).build());
        }

        if (jwtSecret == null || jwtSecret.isBlank()
                || internalGatewaySecret == null || internalGatewaySecret.isBlank()) {
            log.error("Gateway secrets not configured (JWT_SECRET / INTERNAL_GATEWAY_SECRET)");
            return rejectRequest(exchange, "Gateway is not configured");
        }

        String authHeader = stripped.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return rejectRequest(exchange, "Missing or invalid Authorization header");
        }

        String token = authHeader.substring(7).trim();

        try {
            Key signingKey = Keys.hmacShaKeyFor(Base64.getDecoder().decode(jwtSecret));

            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(signingKey)
                    .requireIssuer(jwtIssuer)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            String userId = claims.getSubject();
            String role   = claims.get("role", String.class);
            String email  = claims.get("email", String.class);

            if (userId == null || role == null) {
                return rejectRequest(exchange, "Invalid token claims");
            }

            String timestamp = String.valueOf(System.currentTimeMillis());
            String signature = signEnvelope(userId, role, email == null ? "" : email, timestamp);

            ServerHttpRequest modifiedRequest = stripped.mutate()
                    .header("X-Auth-User-Id", userId)
                    .header("X-Auth-Role", role)
                    .header("X-Auth-Email", email == null ? "" : email)
                    .header("X-Internal-Timestamp", timestamp)
                    .header("X-Internal-Signature", signature)
                    .build();

            return chain.filter(exchange.mutate().request(modifiedRequest).build());

        } catch (JwtException ex) {
            log.warn("JWT validation failed: {}", ex.getMessage());
            return rejectRequest(exchange, "Invalid or expired token");
        } catch (Exception ex) {
            log.error("Unexpected error in JWT filter", ex);
            return rejectRequest(exchange, "Authentication error");
        }
    }

    private String signEnvelope(String userId, String role, String email, String timestamp) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(
                    internalGatewaySecret.getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
            String canonical = userId + "|" + role + "|" + email + "|" + timestamp;
            byte[] raw = mac.doFinal(canonical.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(raw);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to sign internal envelope", ex);
        }
    }

    private Mono<Void> rejectRequest(ServerWebExchange exchange, String reason) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().add("Content-Type", "application/json");
        String body = "{\"success\":false,\"message\":\"" + reason + "\",\"data\":null}";
        return response.writeWith(Mono.just(
                response.bufferFactory().wrap(body.getBytes(StandardCharsets.UTF_8))));
    }

    @Override
    public int getOrder() {
        return -1;
    }
}
