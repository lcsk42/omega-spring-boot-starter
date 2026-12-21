package com.lcsk42.frameworks.starter.common.util;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtUtilTest {

    private static final String SECRET = "01234567890123456789012345678901";

    @Test
    void generatesAndParsesToken() {
        String token = JwtUtil.generateToken(Map.of("id", 7L, "username", "omega"), SECRET);
        String headerValue = JwtUtil.TOKEN_PREFIX + token;

        Optional<Claims> parsed = JwtUtil.parseToken(headerValue, SECRET);
        assertThat(parsed).isPresent();
        assertThat(parsed.get().get("username", String.class)).isEqualTo("omega");
        assertThat(parsed.get().getIssuer()).isEqualTo("Omega");
        assertThat(JwtUtil.validateToken(headerValue, SECRET)).isTrue();
        assertThat(JwtUtil.getClaim(headerValue, SECRET, "username", String.class))
                .contains("omega");
        assertThat(JwtUtil.getExpirationDate(headerValue, SECRET)).isPresent();
        assertThat(JwtUtil.isTokenExpired(headerValue, SECRET)).isFalse();
    }

    @Test
    void rejectsInvalidOrExpiredTokens() {
        String token = JwtUtil.generateToken(Map.of("username", "omega"), SECRET);
        assertThat(JwtUtil.parseToken(token, SECRET)).isEmpty();
        assertThat(JwtUtil.parseToken("Bearer bad-token", SECRET)).isEmpty();
        assertThat(JwtUtil.parseToken(JwtUtil.TOKEN_PREFIX + token,
                "wrong-secret-wrong-secret-wrong-secret"))
                .isEmpty();
        assertThat(JwtUtil.parseToken(JwtUtil.TOKEN_PREFIX + token, null)).isEmpty();

        String expired = JwtUtil.generateToken(Map.of(), SECRET, -10);
        assertThat(JwtUtil.parseToken(JwtUtil.TOKEN_PREFIX + expired, SECRET)).isEmpty();
        assertThat(JwtUtil.isTokenExpired(JwtUtil.TOKEN_PREFIX + expired, SECRET)).isTrue();
    }

    @Test
    void refreshesTokenAndValidatesSecret() {
        String token = JwtUtil.TOKEN_PREFIX
                + JwtUtil.generateToken(Map.of("username", "omega"), SECRET);
        Optional<String> refreshed = JwtUtil.refreshToken(token, SECRET);
        assertThat(refreshed).isPresent();
        assertThat(JwtUtil.validateToken(JwtUtil.TOKEN_PREFIX + refreshed.get(), SECRET)).isTrue();

        assertThatThrownBy(() -> JwtUtil.generateToken(Map.of(), " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
