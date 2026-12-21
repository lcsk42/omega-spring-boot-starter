package com.lcsk42.frameworks.starter.i18n.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class I18nContextTest {

    @AfterEach
    void tearDown() {
        I18nContext.clear();
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void storesAndClearsLocale() {
        I18nContext.setLocale(Locale.US);
        assertThat(I18nContext.getLocale()).isEqualTo(Locale.US);
        assertThat(I18nContext.getContextLocale()).isEqualTo(Locale.US);

        I18nContext.clear();
        assertThat(I18nContext.getContextLocale()).isNull();

        I18nContext.setLocale(Locale.US);
        I18nContext.setLocale(null);
        assertThat(I18nContext.getContextLocale()).isNull();
    }

    @Test
    void fallsBackToLocaleContextHolder() {
        LocaleContextHolder.setLocale(Locale.UK);
        assertThat(I18nContext.getLocale()).isEqualTo(Locale.UK);

        I18nContext.setLocale(Locale.US);
        assertThat(I18nContext.getLocale()).isEqualTo(Locale.US);
    }

    @Test
    void callWithLocaleRestoresPreviousContext() throws Exception {
        I18nContext.setLocale(Locale.US);
        LocaleContextHolder.setLocale(Locale.US);

        String result = I18nContext.callWithLocale(Locale.SIMPLIFIED_CHINESE,
                () -> I18nContext.getLocale().toLanguageTag());

        assertThat(result).isEqualTo("zh-CN");
        assertThat(I18nContext.getLocale()).isEqualTo(Locale.US);
        assertThat(LocaleContextHolder.getLocale()).isEqualTo(Locale.US);
        I18nContext.clear();
        assertThat(I18nContext.getContextLocale()).isNull();
    }

    @Test
    void runWithLocaleRestoresContextOnException() {
        I18nContext.setLocale(Locale.US);
        try {
            I18nContext.runWithLocale(Locale.SIMPLIFIED_CHINESE, () -> {
                assertThat(I18nContext.getLocale()).isEqualTo(Locale.SIMPLIFIED_CHINESE);
                throw new IllegalStateException("boom");
            });
        } catch (IllegalStateException ignored) {
            // expected
        }
        assertThat(I18nContext.getLocale()).isEqualTo(Locale.US);
    }
}
