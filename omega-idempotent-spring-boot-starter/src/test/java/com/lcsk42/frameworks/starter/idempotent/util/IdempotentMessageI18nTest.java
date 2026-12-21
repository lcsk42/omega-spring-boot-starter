package com.lcsk42.frameworks.starter.idempotent.util;

import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.exception.IdempotentErrorCode;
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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IdempotentMessageI18nTest {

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
    void resolvesAllIdempotentErrorCodeKeysInBothLocales() {
        for (IdempotentErrorCode code : IdempotentErrorCode.values()) {
            assertThat(resolver.getMessage(code.getMessageKey(), null,
                    Locale.SIMPLIFIED_CHINESE)).as(code.name()).isNotBlank();
            assertThat(resolver.getMessage(code.getMessageKey(), null, Locale.US))
                    .as(code.name()).isNotBlank();
        }
        assertThat(resolver.getMessage("error.idempotent.idempotent-token-null-error", null,
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("幂等 Token 为空");
        assertThat(resolver.getMessage("error.idempotent.idempotent-token-delete-error", null,
                Locale.US))
                .isEqualTo("Idempotency token has already been used or expired");
        assertThat(resolver.getMessage(IdempotentMessageUtils.DEFAULT_MESSAGE_KEY, null,
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("请勿重复操作");
        assertThat(resolver.getMessage(IdempotentMessageUtils.DEFAULT_MESSAGE_KEY, null,
                Locale.US)).isEqualTo("Please do not repeat this operation");
    }

    @Test
    void localizesRepeatOperationExceptionAtExceptionBoundary() {
        Idempotent idempotent = mock(Idempotent.class);
        when(idempotent.messageKey()).thenReturn(" ");
        ClientException exception = IdempotentMessageUtils.createException(idempotent,
                IdempotentErrorCode.IDEMPOTENT_TOKEN_DELETE_ERROR);

        assertThat(exception.getMessageKey())
                .isEqualTo(IdempotentMessageUtils.DEFAULT_MESSAGE_KEY);
        assertThat(exception.getErrorCode())
                .isEqualTo(IdempotentErrorCode.IDEMPOTENT_TOKEN_DELETE_ERROR.getCode());

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/orders");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(zh.getBody()).isNotNull();
        assertThat(zh.getBody().getMessage()).isEqualTo("请勿重复操作");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody()).isNotNull();
        assertThat(en.getBody().getMessage()).isEqualTo("Please do not repeat this operation");
    }

    @Test
    void localizesTokenNullExceptionAtExceptionBoundary() {
        ClientException exception =
                IdempotentErrorCode.IDEMPOTENT_TOKEN_NULL_ERROR.toClientException();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/orders");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getBody()).isNotNull();
        assertThat(zh.getBody().getMessage()).isEqualTo("幂等 Token 为空");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody()).isNotNull();
        assertThat(en.getBody().getMessage()).isEqualTo("Idempotency token is empty");
    }
}
