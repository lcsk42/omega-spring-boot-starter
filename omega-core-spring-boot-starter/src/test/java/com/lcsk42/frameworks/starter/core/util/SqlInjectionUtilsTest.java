package com.lcsk42.frameworks.starter.core.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SqlInjectionUtilsTest {

    @Test
    void detectsCommonSqlInjectionPayloads() {
        assertThat(SqlInjectionUtils.check("1 or 1=1")).isTrue();
        assertThat(SqlInjectionUtils.check("select * from users")).isTrue();
        assertThat(SqlInjectionUtils.check("admin'; drop table user;--")).isTrue();
        assertThat(SqlInjectionUtils.check("1 union select password from user")).isTrue();
        assertThat(SqlInjectionUtils.check("sleep(5)")).isTrue();
        assertThat(SqlInjectionUtils.check("hello", "hello")).isTrue();
    }

    @Test
    void allowsBlankAndNormalValues() {
        assertThat(SqlInjectionUtils.check(null)).isFalse();
        assertThat(SqlInjectionUtils.check("  ")).isFalse();
        assertThat(SqlInjectionUtils.check("hello world")).isFalse();
        assertThat(SqlInjectionUtils.check("user_name_123")).isFalse();
    }
}
