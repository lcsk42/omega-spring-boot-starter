package com.lcsk42.frameworks.starter.file.local.service;

import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.enums.FileUploadType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LocalFileServiceTest {

    @TempDir
    Path tempDir;

    private String bucket;
    private LocalFileService service;

    @BeforeEach
    void setUp() {
        bucket = tempDir.resolve("bucket").toString();
        FileUploadProperties properties = new FileUploadProperties();
        properties.setBucketName(bucket);
        service = new LocalFileService(properties);
    }

    @Test
    void uploadsCreatesDirectoriesAndSupportsDownloadDeleteRenameAndCopy() throws Exception {
        String key = service.uploadFile(
                new ByteArrayInputStream("hello".getBytes(StandardCharsets.UTF_8)), "test.txt",
                bucket, false);

        Path uploaded = Path.of(bucket, key);
        assertThat(uploaded).exists();
        assertThat(Files.readString(uploaded)).isEqualTo("hello");

        try (InputStream inputStream = service.downloadFile(key, bucket)) {
            assertThat(new String(inputStream.readAllBytes(), StandardCharsets.UTF_8))
                    .isEqualTo("hello");
        }

        service.renameFile(key, "renamed.txt", bucket);
        assertThat(uploaded).doesNotExist();
        Optional<Path> renamed = Files.walk(Path.of(bucket))
                .filter(Files::isRegularFile)
                .filter(path -> path.getFileName().toString().endsWith("renamed.txt"))
                .findFirst();
        assertThat(renamed).isPresent();
        String renamedKey = Path.of(bucket).relativize(renamed.get()).toString();
        try (InputStream inputStream = service.downloadFile(renamedKey, bucket)) {
            assertThat(new String(inputStream.readAllBytes(), StandardCharsets.UTF_8))
                    .isEqualTo("hello");
        }

        String copied = service.copyFile(renamedKey, "copy.txt", bucket);
        try (InputStream inputStream = service.downloadFile(copied, bucket)) {
            assertThat(new String(inputStream.readAllBytes(), StandardCharsets.UTF_8))
                    .isEqualTo("hello");
        }

        service.deleteFile(renamedKey, bucket);
        assertThat(renamed.get()).doesNotExist();
        service.deleteFile("not-exists", bucket);
    }

    @Test
    void exposesTypeAndCreatesConfiguredInstances() {
        assertThat(service.getFileUploadType()).isEqualTo(FileUploadType.LOCAL);
        assertThat(service.getUploadProperties().getBucketName()).isEqualTo(bucket);
        assertThat(new LocalFileService().of(service.getUploadProperties()).getFileUploadType())
                .isEqualTo(FileUploadType.LOCAL);
    }

    @Test
    void uploadsTemporaryFilesUnderTmpDirectory() {
        String key = service.uploadFile(
                new ByteArrayInputStream("tmp".getBytes(StandardCharsets.UTF_8)), "tmp.txt",
                bucket, true);
        assertThat(key).startsWith("tmp/");
        assertThat(Path.of(bucket, key)).exists();
    }

    @Test
    void reportsMissingFilesAsServiceException() {
        assertThatThrownBy(() -> service.downloadFile("missing.txt", bucket))
                .isInstanceOf(ServiceException.class)
                .satisfies(ex -> {
                    ServiceException serviceException = (ServiceException) ex;
                    assertThat(serviceException.getMessageKey())
                            .isEqualTo("error.file.not-found-detail");
                    assertThat(serviceException.getMessageArgs()).containsExactly("missing.txt");
                });
    }
}
