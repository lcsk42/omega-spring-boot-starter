package com.lcsk42.frameworks.starter.file.local.service;

import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.web.GlobalExceptionHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;

import java.nio.file.Path;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class LocalFileServiceI18nTest {

    @TempDir
    Path tempDir;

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

    @Test
    void localizesMissingFileExceptionAtExceptionBoundary() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setBucketName(tempDir.toString());
        LocalFileService service = new LocalFileService(properties);

        ServiceException exception = catchThrowableOfType(
                () -> service.downloadFile("missing.txt", tempDir.toString()),
                ServiceException.class);

        assertThat(exception.getMessageKey()).isEqualTo("error.file.not-found-detail");
        assertThat(exception.getMessageArgs()).containsExactly("missing.txt");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/files/missing.txt");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(zh.getBody()).isNotNull();
        assertThat(zh.getBody().getMessage()).isEqualTo("文件不存在：missing.txt");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody()).isNotNull();
        assertThat(en.getBody().getMessage()).isEqualTo("File not found: missing.txt");
    }
}
