package com.lcsk42.frameworks.starter.common.util;

import com.lcsk42.frameworks.starter.convention.model.BaseUserInfoDTO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UserContextTest {

    @AfterEach
    void tearDown() {
        UserContext.removeUser();
    }

    @Test
    void getUserIdReturnsNullWhenNoUserBound() {
        assertThat(UserContext.getUser()).isNull();
        assertThat(UserContext.getUserId()).isNull();
    }

    @Test
    void storesAndClearsCurrentUser() {
        BaseUserInfoDTO user = BaseUserInfoDTO.of(1L, "tester", "token");
        UserContext.setUser(user);
        assertThat(UserContext.getUser()).isSameAs(user);
        assertThat(UserContext.getUserId()).isEqualTo(1L);

        UserContext.removeUser();
        assertThat(UserContext.getUser()).isNull();
        assertThat(UserContext.getUserId()).isNull();
    }
}
