package com.lcsk42.frameworks.starter.i18n.core;

import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class I18nLocaleUtilsTest {

    @Test
    void parsesAndNormalizesLocales() {
        assertThat(I18nLocaleUtils.parseLocale("zh_CN")).isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.parseLocale("zh-CN")).isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.parseLocale("en_US")).isEqualTo(Locale.US);
        assertThat(I18nLocaleUtils.parseLocale("en")).isEqualTo(Locale.ENGLISH);
        assertThat(I18nLocaleUtils.parseLocale("")).isNull();
        assertThat(I18nLocaleUtils.parseLocale(null)).isNull();
    }

    @Test
    void resolvesDefaultAndSupportedLocales() {
        I18nProperties properties = new I18nProperties();
        assertThat(I18nLocaleUtils.resolveDefaultLocale(properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.resolveSupportedLocales(properties))
                .containsExactly(Locale.SIMPLIFIED_CHINESE, Locale.US);

        I18nProperties custom = new I18nProperties();
        custom.setDefaultLocale("en_US");
        custom.setSupportedLocales(List.of("zh_CN"));
        assertThat(I18nLocaleUtils.resolveSupportedLocales(custom))
                .containsExactly(Locale.SIMPLIFIED_CHINESE, Locale.US);
    }

    @Test
    void resolvesRequestedLocaleWithLanguageFallbackAndDefault() {
        I18nProperties properties = new I18nProperties();
        assertThat(I18nLocaleUtils.resolveLocale(Locale.US, properties)).isEqualTo(Locale.US);
        assertThat(I18nLocaleUtils.resolveLocale(Locale.UK, properties)).isEqualTo(Locale.US);
        assertThat(I18nLocaleUtils.resolveLocale(Locale.SIMPLIFIED_CHINESE, properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.resolveLocale(Locale.JAPAN, properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.resolveLocale((Locale) null, properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.resolveLocale(List.of(Locale.JAPAN, Locale.US), properties))
                .isEqualTo(Locale.US);
    }

    @Test
    void resolvesAcceptLanguageHeaderWithQualityAndInvalidHeader() {
        I18nProperties properties = new I18nProperties();
        assertThat(I18nLocaleUtils.resolveLocaleFromAcceptLanguage(
                "en-US,en;q=0.9,zh-CN;q=0.8", properties)).isEqualTo(Locale.US);
        assertThat(I18nLocaleUtils.resolveLocaleFromAcceptLanguage(
                "zh-Hans-CN,zh;q=0.9,en;q=0.8", properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.resolveLocaleFromAcceptLanguage("fr-FR,ja;q=0.7", properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.resolveLocaleFromAcceptLanguage("*", properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.resolveLocaleFromAcceptLanguage("invalid;q=abc", properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
        assertThat(I18nLocaleUtils.resolveLocaleFromAcceptLanguage(null, properties))
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
    }
}
