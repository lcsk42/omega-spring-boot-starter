package com.lcsk42.frameworks.starter.core.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CacheUtilTest {

    @Test
    void buildKeyJoinsNonBlankPartsWithColon() {
        assertThat(CacheUtil.buildKey("a", "b", "c")).isEqualTo("a:b:c");
        assertThat(CacheUtil.buildKey("a", "", null, " ", "b")).isEqualTo("a:b");
        assertThat(CacheUtil.buildKey()).isEmpty();
    }

    @Test
    void isNullOrBlankChecksNullAndBlankStrings() {
        assertThat(CacheUtil.isNullOrBlank(null)).isTrue();
        assertThat(CacheUtil.isNullOrBlank("")).isTrue();
        assertThat(CacheUtil.isNullOrBlank("   ")).isTrue();
        assertThat(CacheUtil.isNullOrBlank("value")).isFalse();
        assertThat(CacheUtil.isNullOrBlank(123)).isFalse();
    }
}
