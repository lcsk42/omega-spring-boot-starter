package com.lcsk42.frameworks.starter.file.core.service;

import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.enums.FileUploadType;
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
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;

class FileServiceI18nTest {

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
    void resolvesAllFileDetailMessagesInBothLocales() {
        List<String> keysWithArgument = List.of(
                "error.file.upload-failed-detail",
                "error.file.delete-failed-detail",
                "error.file.rename-failed-detail",
                "error.file.download-failed-detail",
                "error.file.not-found-detail",
                "error.file.create-directory-failed",
                "error.file.directory-check-failed",
                "error.file.copy-failed-detail",
                "error.file.connection-failed");
        for (String key : keysWithArgument) {
            assertThat(resolver.getMessage(key, new Object[] {"demo.txt"},
                    Locale.SIMPLIFIED_CHINESE)).as(key).contains("demo.txt");
            assertThat(resolver.getMessage(key, new Object[] {"demo.txt"}, Locale.US)).as(key)
                    .contains("demo.txt");
        }
        assertThat(resolver.getMessage("error.file.endpoint-blank", null,
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("SFTP 服务地址不能为空");
        assertThat(resolver.getMessage("error.file.endpoint-blank", null, Locale.US))
                .isEqualTo("File service endpoint must not be blank");
    }

    @Test
    void localizesCopyFileFailureAtExceptionBoundary() {
        FileService service = new FileService() {
            @Override
            public FileService of(FileUploadProperties properties) {
                return this;
            }

            @Override
            public FileUploadType getFileUploadType() {
                return FileUploadType.LOCAL;
            }

            @Override
            public FileUploadProperties getUploadProperties() {
                return new FileUploadProperties();
            }

            @Override
            public String uploadFile(InputStream inputStream, String fileName, String bucketName,
                    boolean temporary) {
                return "copied-key";
            }

            @Override
            public void deleteFile(String key, String bucketName) {}

            @Override
            public void renameFile(String oldKey, String newFileName, String bucketName) {}

            @Override
            public InputStream downloadFile(String key, String bucketName) {
                return new InputStream() {
                    @Override
                    public int read() {
                        return -1;
                    }

                    @Override
                    public void close() throws IOException {
                        throw new IOException("close failed");
                    }
                };
            }
        };

        ServiceException exception = catchThrowableOfType(
                () -> service.copyFile("old.txt", "new.txt", "bucket"),
                ServiceException.class);

        assertThat(exception.getMessageKey()).isEqualTo("error.file.copy-failed-detail");
        assertThat(exception.getMessageArgs()).containsExactly("old.txt");
        assertThat(exception.getErrorCode()).isEqualTo("SERVICE-FILE-008");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/files/copy");

        I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
        ResponseEntity<Result<Void>> zh = handler.abstractException(request, exception);
        assertThat(zh.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(zh.getBody()).isNotNull();
        assertThat(zh.getBody().getMessage()).isEqualTo("文件复制失败：old.txt");

        I18nContext.setLocale(Locale.US);
        ResponseEntity<Result<Void>> en = handler.abstractException(request, exception);
        assertThat(en.getBody()).isNotNull();
        assertThat(en.getBody().getMessage()).isEqualTo("File copy failed: old.txt");
    }
}
