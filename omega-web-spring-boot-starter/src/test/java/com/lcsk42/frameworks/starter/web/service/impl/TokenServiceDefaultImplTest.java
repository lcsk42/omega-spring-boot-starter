package com.lcsk42.frameworks.starter.web.service.impl;

import com.lcsk42.frameworks.starter.common.util.JwtUtil;
import com.lcsk42.frameworks.starter.convention.model.BaseUserInfoDTO;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class TokenServiceDefaultImplTest {

    private static final String SECRET = "01234567890123456789012345678901";

    @Test
    void parsesValidBearerTokenIntoTUserInfo() {
        String header = JwtUtil.TOKEN_PREFIX
                + JwtUtil.generateToken(Map.of("id", 9L, "username", "omega"), SECRET);
        TokenServiceDefaultImpl tokenService = new TokenServiceDefaultImpl(SECRET);

        BaseUserInfoDTO user = tokenService.handlerToken(header);
        assertThat(user.getUserId()).isEqualTo(9L);
        assertThat(user.getUsername()).isEqualTo("omega");
        assertThat(user.getToken()).isEqualTo(header);
    }

    @Test
    void returnsEmptyUserForInvalidTokenOrMissingSecret() {
        String header = JwtUtil.TOKEN_PREFIX
                + JwtUtil.generateToken(Map.of("username", "omega"), SECRET);
        assertThat(new TokenServiceDefaultImpl(SECRET).handlerToken("Bearer invalid").getUserId())
                .isNull();
        assertThat(new TokenServiceDefaultImpl("wrong-secret-wrong-secret-wrong-secret")
                .handlerToken(header).getUserId()).isNull();
        assertThat(new TokenServiceDefaultImpl((String) null).handlerToken(header).getUserId())
                .isNull();
    }
}
