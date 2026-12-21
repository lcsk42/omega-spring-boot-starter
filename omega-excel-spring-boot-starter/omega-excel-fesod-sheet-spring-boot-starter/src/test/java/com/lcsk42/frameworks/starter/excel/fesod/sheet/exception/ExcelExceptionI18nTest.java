package com.lcsk42.frameworks.starter.excel.fesod.sheet.exception;

import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.util.ExcelUtil;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.web.GlobalExceptionHandler;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExcelExceptionI18nTest {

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
    void resolvesAllExcelErrorCodeKeysInBothLocales() {
        for (ExcelErrorCode code : ExcelErrorCode.values()) {
            assertThat(resolver.getMessage(code.getMessageKey(), null,
                    Locale.SIMPLIFIED_CHINESE)).as(code.name()).isNotBlank();
            assertThat(resolver.getMessage(code.getMessageKey(), null, Locale.US))
                    .as(code.name()).isNotBlank();
        }
        assertThat(resolver.getMessage("error.excel.export-failed", null,
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("导出 Excel 出现错误");
        assertThat(resolver.getMessage("error.excel.export-failed", null, Locale.US))
                .isEqualTo("Failed to export Excel");
    }

    @Test
    void localizesExportFailureAtExceptionBoundary() throws Exception {
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(response.getOutputStream()).thenThrow(new IOException("write failed"));

        ServiceException exception = catchThrowableOfType(
                () -> ExcelUtil.export(List.of(), "users", Object.class, response),
                ServiceException.class);

        assertThat(exception.getMessageKey()).isEqualTo("error.excel.export-failed");
        assertThat(exception.getErrorCode()).isEqualTo("SERVICE-COMMON-001");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/excel/export");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(zh.getBody()).isNotNull();
        assertThat(zh.getBody().getMessage()).isEqualTo("导出 Excel 出现错误");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody()).isNotNull();
        assertThat(en.getBody().getMessage()).isEqualTo("Failed to export Excel");
    }
}
