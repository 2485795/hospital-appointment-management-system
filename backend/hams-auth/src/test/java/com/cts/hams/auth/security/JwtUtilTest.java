package com.cts.hams.auth.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtUtilTest {

    private JwtUtil jwtUtil;

    @BeforeEach
    void setUp() {
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret",
                "aGFtc1NlY3JldEtleUZvckpXVEF1dGhlbnRpY2F0aW9uSGFtczIwMjQ=");
        ReflectionTestUtils.setField(jwtUtil, "expirationMs", 3_600_000L);
        ReflectionTestUtils.setField(jwtUtil, "refreshExpirationMs", 86_400_000L);
        ReflectionTestUtils.setField(jwtUtil, "issuer", "hams-auth");
    }

    @Test
    void generateAccessToken_isValidAndCarriesClaims() {
        String token = jwtUtil.generateAccessToken(42, "doc@hams.com", "DOCTOR");
        assertThat(token).isNotBlank();
        assertThat(jwtUtil.validateToken(token)).isTrue();
        assertThat(jwtUtil.getUserId(token)).isEqualTo(42);
        assertThat(jwtUtil.getRole(token)).isEqualTo("DOCTOR");
        assertThat(jwtUtil.getEmail(token)).isEqualTo("doc@hams.com");
        assertThat(jwtUtil.getType(token)).isEqualTo("access");
        assertThat(jwtUtil.getJti(token)).isNotBlank();
    }

    @Test
    void generateRefreshToken_carriesRefreshType() {
        String token = jwtUtil.generateRefreshToken(42, "doc@hams.com", "DOCTOR");
        assertThat(jwtUtil.getType(token)).isEqualTo("refresh");
    }

    @Test
    void validateToken_rejectsBadInput() {
        assertThat(jwtUtil.validateToken("not.a.valid.jwt")).isFalse();
        assertThat(jwtUtil.validateToken("")).isFalse();
    }
}
