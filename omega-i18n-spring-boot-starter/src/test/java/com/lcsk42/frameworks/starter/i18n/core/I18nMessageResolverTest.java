package com.lcsk42.frameworks.starter.i18n.core;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class I18nMessageResolverTest {

    private I18nMessageResolver resolver;

    @BeforeEach
    void setUp() {
        I18nProperties properties = new I18nProperties();
        resolver = new I18nMessageResolver(createMessageSource(), properties);
    }

    private ResourceBundleMessageSource createMessageSource() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasenames("i18n/omega/test/messages", "i18n/omega/convention/messages",
                "i18n/omega/i18n/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        source.setUseCodeAsDefaultMessage(false);
        return source;
    }

    @Test
    void resolvesMessagesByLocaleWithArguments() {
        assertThat(resolver.getMessage("test.greeting", new Object[] {"Omega"}, Locale.US))
                .isEqualTo("Hello, Omega");
        assertThat(resolver.getMessage("test.greeting", new Object[] {"Omega"},
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("你好，Omega");
    }

    @Test
    void fallsBackToDefaultLocaleThenDefaultMessageThenKey() {
        assertThat(resolver.getMessage("test.zh-only", null, Locale.US))
                .isEqualTo("仅中文消息");
        assertThat(resolver.getMessage("test.base-only", null, Locale.SIMPLIFIED_CHINESE))
                .isEqualTo("Base only message");
        assertThat(resolver.getMessage("test.missing", null, "fallback", Locale.US))
                .isEqualTo("fallback");
        assertThat(resolver.getMessage("test.missing", null, Locale.US)).isEqualTo("test.missing");
    }

    @Test
    void resolvesErrorCodeMessageKeysForLegacyExceptions() {
        ClientException exception = new ClientException(BaseErrorCode.CLIENT_ERROR);
        assertThat(exception.getMessageKey()).isEqualTo("error.common.client-error");
        assertThat(resolver.resolve(exception, Locale.US))
                .isEqualTo("Client-side error: Invalid request parameters or headers");
        assertThat(resolver.resolve(exception, Locale.SIMPLIFIED_CHINESE))
                .isEqualTo("客户端错误：请求参数或请求头无效");
    }

    @Test
    void resolvesLocalizedExceptionWithArguments() {
        ClientException keyed = ClientException.of("test.greeting", new Object[] {"Omega"},
                BaseErrorCode.CLIENT_ERROR);
        assertThat(resolver.resolve(keyed, Locale.SIMPLIFIED_CHINESE)).isEqualTo("你好，Omega");
        assertThat(resolver.resolve(keyed, Locale.US)).isEqualTo("Hello, Omega");
    }

    @Test
    void resolvesUnexpectedErrorRespectingExposeFlag() {
        IllegalStateException ex = new IllegalStateException("internal detail");
        assertThat(resolver.resolveUnexpectedError(ex, Locale.US))
                .isEqualTo("Internal server error");
        assertThat(resolver.resolveUnexpectedError(ex, Locale.SIMPLIFIED_CHINESE))
                .isEqualTo("服务器内部错误");

        I18nProperties properties = new I18nProperties();
        properties.setExposeInternalMessage(true);
        I18nMessageResolver exposing = new I18nMessageResolver(createMessageSource(), properties);
        assertThat(exposing.resolveUnexpectedError(ex, Locale.US)).isEqualTo("internal detail");
    }
}
