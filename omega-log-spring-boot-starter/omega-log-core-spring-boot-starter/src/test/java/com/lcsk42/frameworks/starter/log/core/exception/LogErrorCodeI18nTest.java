package com.lcsk42.frameworks.starter.log.core.exception;

import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.web.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class LogErrorCodeI18nTest {

    private I18nMessageResolver resolver;
    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        I18nProperties properties = new I18nProperties();
        resolver = new I18nMessageResolver(
                OmegaI18nAutoConfiguration.buildMessageSource(new MockEnvironment(), properties),
                properties);
        handler = new GlobalExceptionHandler(resolver);
    }

    @AfterEach
    void tearDown() {
        I18nContext.clear();
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void resolvesAllLogErrorKeysInBothLocales() {
        for (LogErrorCode code : LogErrorCode.values()) {
            assertThat(resolver.getMessage(code.getMessageKey(), null,
                    Locale.SIMPLIFIED_CHINESE)).as(code.name()).isNotBlank();
            assertThat(resolver.getMessage(code.getMessageKey(), null, Locale.US))
                    .as(code.name()).isNotBlank();
        }
        assertThat(resolver.getMessage("error.log.missing-request", null,
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("缺少必要的请求对象");
        assertThat(resolver.getMessage("error.log.read-request-body-failed", null, Locale.US))
                .isEqualTo("Failed to read request body");
        assertThat(resolver.getMessage("error.log.missing-response", null,
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("缺少必要的响应对象");
    }

    @Test
    void localizesMissingRequestExceptionAtExceptionBoundary() {
        ServiceException exception = LogErrorCode.MISSING_REQUEST.toServiceException();

        assertThat(exception.getMessageKey()).isEqualTo("error.log.missing-request");
        assertThat(exception.getErrorCode()).isEqualTo("SERVICE-LOG-401");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/logs");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(zh.getBody()).isNotNull();
        assertThat(zh.getBody().getMessage()).isEqualTo("缺少必要的请求对象");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody()).isNotNull();
        assertThat(en.getBody().getMessage()).isEqualTo("Required request object is missing");
    }
}
