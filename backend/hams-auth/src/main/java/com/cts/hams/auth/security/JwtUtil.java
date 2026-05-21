package com.cts.hams.auth.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.Key;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Component
public class JwtUtil {

    @Value("${jwt.secret:}")
    private String secret;

    @Value("${jwt.expiration.ms:900000}")
    private long expirationMs;

    @Value("${jwt.refresh.expiration.ms:604800000}")
    private long refreshExpirationMs;

    @Value("${jwt.issuer:hams-auth}")
    private String issuer;

    @PostConstruct
    void validateConfig() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "JWT_SECRET must be configured. Generate with: openssl rand -base64 32");
        }
        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("JWT_SECRET must be Base64-encoded", ex);
        }
        if (decoded.length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET must decode to at least 32 bytes (256-bit key) for HS256");
        }
    }

    private Key getSigningKey() {
        return Keys.hmacShaKeyFor(Base64.getDecoder().decode(secret));
    }

    public String generateAccessToken(Integer userId, String email, String role) {
        return buildToken(userId, email, role, "access", expirationMs);
    }

    public String generateRefreshToken(Integer userId, String email, String role) {
        return buildToken(userId, email, role, "refresh", refreshExpirationMs);
    }

    private String buildToken(Integer userId, String email, String role,
                              String type, long ttlMs) {
        Date now = new Date();
        return Jwts.builder()
                .setIssuer(issuer)
                .setSubject(String.valueOf(userId))
                .setId(UUID.randomUUID().toString())          // jti for revocation
                .claim("email", email)
                .claim("role", role)
                .claim("type", type)
                .setIssuedAt(now)
                .setExpiration(new Date(now.getTime() + ttlMs))
                .signWith(getSigningKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    public Claims parse(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSigningKey())
                .requireIssuer(issuer)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public boolean validateToken(String token) {
        try {
            parse(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public Integer getUserId(String token) {
        return Integer.parseInt(parse(token).getSubject());
    }

    public String getRole(String token) {
        return (String) parse(token).get("role");
    }

    public String getEmail(String token) {
        return (String) parse(token).get("email");
    }

    public String getType(String token) {
        return (String) parse(token).get("type");
    }

    public String getJti(String token) {
        return parse(token).getId();
    }

    public long getExpiryEpochMs(String token) {
        return parse(token).getExpiration().getTime();
    }
}
