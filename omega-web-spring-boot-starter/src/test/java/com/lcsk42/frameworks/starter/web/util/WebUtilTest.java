package com.lcsk42.frameworks.starter.web.util;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class WebUtilTest {

    @Test
    void matchesPathPatterns() {
        assertThat(WebUtil.isMatch("/api/v1/users", "/api/**")).isTrue();
        assertThat(WebUtil.isMatch("/api/v1/users", "/admin/**")).isFalse();
        assertThat(WebUtil.isMatch("/doc.html", List.of("/doc.html", "/swagger-ui/**"))).isTrue();
        assertThat(WebUtil.isMatch("/other", "/a/**", "/b/**")).isFalse();
    }
}
