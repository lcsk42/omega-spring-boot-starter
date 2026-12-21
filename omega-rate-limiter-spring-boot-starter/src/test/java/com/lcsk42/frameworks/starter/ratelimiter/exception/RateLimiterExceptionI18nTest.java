package com.lcsk42.frameworks.starter.ratelimiter.exception;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.model.I18nMessage;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.ratelimiter.aop.RateLimiterAspect;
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

class RateLimiterExceptionI18nTest {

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
    void resolvesAllRateLimiterKeysInBothLocales() {
        for (RateLimiterErrorCode code : RateLimiterErrorCode.values()) {
            assertThat(resolver.getMessage(code.getMessageKey(), null,
                    Locale.SIMPLIFIED_CHINESE)).as(code.name()).isNotBlank();
            assertThat(resolver.getMessage(code.getMessageKey(), null, Locale.US))
                    .as(code.name()).isNotBlank();
        }
        assertThat(resolver.getMessage(RateLimiterAspect.DEFAULT_MESSAGE_KEY, null,
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("操作过于频繁，请稍后再试");
        assertThat(resolver.getMessage(RateLimiterAspect.DEFAULT_MESSAGE_KEY, null, Locale.US))
                .isEqualTo("Too many requests, please try again later");
        assertThat(resolver.getMessage(RateLimiterErrorCode.RATE_LIMITER_EXCEPTION.getMessageKey(),
                null, Locale.SIMPLIFIED_CHINESE)).isEqualTo("服务器限流异常，请稍候再试");
    }

    @Test
    void localizesTooManyRequestsExceptionAtExceptionBoundary() {
        RateLimiterException exception = RateLimiterException.of(
                I18nMessage.of(RateLimiterAspect.DEFAULT_MESSAGE_KEY),
                BaseErrorCode.SERVICE_ERROR);

        assertThat(exception.getMessageKey()).isEqualTo(RateLimiterAspect.DEFAULT_MESSAGE_KEY);
        assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.SERVICE_ERROR.getCode());

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/orders");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(zh.getBody()).isNotNull();
        assertThat(zh.getBody().getMessage()).isEqualTo("操作过于频繁，请稍后再试");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody()).isNotNull();
        assertThat(en.getBody().getMessage())
                .isEqualTo("Too many requests, please try again later");
    }
}
