package com.lcsk42.frameworks.starter.i18n.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class I18nPropertiesTest {

    @Test
    void hasExpectedDefaults() {
        I18nProperties properties = new I18nProperties();
        assertThat(properties.isEnabled()).isTrue();
        assertThat(properties.getDefaultLocale()).isEqualTo("zh_CN");
        assertThat(properties.getSupportedLocales()).containsExactly("zh_CN", "en_US");
        assertThat(properties.getBasenames()).isEmpty();
        assertThat(properties.isScanModules()).isTrue();
        assertThat(properties.isExposeInternalMessage()).isFalse();
    }
}
