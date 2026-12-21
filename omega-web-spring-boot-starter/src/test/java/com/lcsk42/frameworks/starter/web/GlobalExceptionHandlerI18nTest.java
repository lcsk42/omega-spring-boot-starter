package com.lcsk42.frameworks.starter.web;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerI18nTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        I18nProperties properties = new I18nProperties();
        I18nMessageResolver resolver = new I18nMessageResolver(
                OmegaI18nAutoConfiguration.buildMessageSource(new MockEnvironment(), properties),
                properties);
        handler = new GlobalExceptionHandler(resolver);
    }

    @AfterEach
    void tearDown() {
        I18nContext.clear();
        LocaleContextHolder.resetLocaleContext();
    }

    static class DemoController {
        public void submit(Object body) {}
    }

    @Test
    void localizesAbstractExceptionByRequestLocale() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ClientException exception = new ClientException(BaseErrorCode.CLIENT_ERROR);

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(zh.getBody().getCode()).isEqualTo(BaseErrorCode.CLIENT_ERROR.getCode());
        assertThat(zh.getBody().getMessage()).isEqualTo("客户端错误：请求参数或请求头无效");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody().getMessage())
                .isEqualTo("Client-side error: Invalid request parameters or headers");
    }

    @Test
    void localizesCustomMessageKey() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ClientException exception = ClientException.of("error.common.validation.failed", null,
                BaseErrorCode.CLIENT_ERROR);

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        assertThat(handler.abstractException(request, exception).getBody().getMessage())
                .isEqualTo("请求参数校验失败");

        I18nContext.setLocale(Locale.US);
        assertThat(handler.abstractException(request, exception).getBody().getMessage())
                .isEqualTo("Request validation failed");
    }

    @Test
    void localizesValidationWrapperAndMissingFieldMessages() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "body");
        Object rejected = new Object();
        bindingResult.addError(new FieldError("body", "name", rejected, false, null, null, null));
        Method method = DemoController.class.getDeclaredMethod("submit", Object.class);
        MethodArgumentNotValidException exception =
                new MethodArgumentNotValidException(new org.springframework.core.MethodParameter(
                        method, 0), bindingResult);

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        Result<Map<String, java.util.List<String>>> zh =
                handler.validExceptionHandler(request, exception);
        assertThat(zh.getMessage()).isEqualTo("请求参数校验失败");
        assertThat(zh.getData().get("name")).containsExactly("字段校验失败");

        I18nContext.setLocale(Locale.US);
        Result<Map<String, java.util.List<String>>> en =
                handler.validExceptionHandler(request, exception);
        assertThat(en.getMessage()).isEqualTo("Request validation failed");
        assertThat(en.getData().get("name")).containsExactly("Field validation failed");
    }

    @Test
    void localizesUnexpectedErrorAndHidesInternalMessageByDefault() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        IllegalStateException exception = new IllegalStateException("internal secret");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        assertThat(handler.defaultErrorHandler(request, exception).getMessage())
                .isEqualTo("服务器内部错误");

        I18nContext.setLocale(Locale.US);
        assertThat(handler.defaultErrorHandler(request, exception).getMessage())
                .isEqualTo("Internal server error");
    }
}
