package com.lcsk42.frameworks.starter.file.aws.service;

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
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class AwsS3FileServiceI18nTest {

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
    void localizesUploadFailureAtExceptionBoundary() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setEndpoint("http://localhost:9000");
        properties.setRegion("us-east-1");
        properties.setAccessKeyId("test-access-key");
        properties.setAccessKeySecret("test-secret-key");
        properties.setBucketName("test-bucket");
        AwsS3FileService service = new AwsS3FileService(properties);
        InputStream failingStream = new InputStream() {
            @Override
            public int read() throws IOException {
                throw new IOException("read failed");
            }
        };

        ServiceException exception = catchThrowableOfType(
                () -> service.uploadFile(failingStream, "file.txt", "test-bucket", false),
                ServiceException.class);

        assertThat(exception.getMessageKey()).isEqualTo("error.file.upload-failed-detail");
        assertThat(exception.getMessageArgs()).containsExactly("file.txt");
        assertThat(exception.getCause()).isInstanceOf(IOException.class);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/files/upload");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(zh.getBody()).isNotNull();
        assertThat(zh.getBody().getMessage()).isEqualTo("文件上传失败：file.txt");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody()).isNotNull();
        assertThat(en.getBody().getMessage()).isEqualTo("File upload failed: file.txt");
    }
}
