package com.cts.hams.gateway.filter;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Key;
import java.util.Base64;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtAuthenticationFilterTest {

    private static final String SECRET =
            "aGFtc1NlY3JldEtleUZvckpXVEF1dGhlbnRpY2F0aW9uSGFtczIwMjQ=";
    private static final String INTERNAL =
            "ZGV2LWludGVybmFsLWdhdGV3YXktc2VjcmV0LXVzZWQtZm9yLXRlc3Rz";

    private JwtAuthenticationFilter filter;
    private GatewayFilterChain chain;

    @BeforeEach
    void setUp() {
        filter = new JwtAuthenticationFilter();
        ReflectionTestUtils.setField(filter, "jwtSecret", SECRET);
        ReflectionTestUtils.setField(filter, "jwtIssuer", "hams-auth");
        ReflectionTestUtils.setField(filter, "internalGatewaySecret", INTERNAL);
        chain = mock(GatewayFilterChain.class);
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());
    }

    private String token(boolean expired) {
        Key key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(SECRET));
        long now = System.currentTimeMillis();
        return Jwts.builder()
                .setIssuer("hams-auth")
                .setSubject("7")
                .claim("email", "user@hams.com")
                .claim("role", "PATIENT")
                .claim("type", "access")
                .setId("jti-1")
                .setIssuedAt(new Date(now - 60_000))
                .setExpiration(new Date(expired ? now - 1_000 : now + 60_000))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();
    }

    @Test
    void publicPath_bypassesAuth() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/auth/login").build());
        filter.filter(exchange, chain).block();
        assertThat(exchange.getResponse().getStatusCode()).isNotEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void missingAuthHeader_returns401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/medical-history/1").build());
        filter.filter(exchange, chain).block();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void invalidScheme_returns401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/medical-history/1")
                        .header("Authorization", "NotBearer xyz").build());
        filter.filter(exchange, chain).block();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void validToken_proceeds() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/medical-history/1")
                        .header("Authorization", "Bearer " + token(false)).build());
        filter.filter(exchange, chain).block();
        assertThat(exchange.getResponse().getStatusCode()).isNotEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    void expiredToken_returns401() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/medical-history/1")
                        .header("Authorization", "Bearer " + token(true)).build());
        filter.filter(exchange, chain).block();
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
}
