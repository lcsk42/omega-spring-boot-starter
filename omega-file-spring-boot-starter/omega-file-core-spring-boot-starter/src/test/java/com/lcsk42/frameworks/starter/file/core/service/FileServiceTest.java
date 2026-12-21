package com.lcsk42.frameworks.starter.file.core.service;

import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.enums.FileUploadType;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FileServiceTest {

    static class InMemoryFileService implements FileService {
        private FileUploadProperties properties = new FileUploadProperties();
        private final Map<String, String> store = new HashMap<>();
        private String uploadBucket;

        @Override
        public FileService of(FileUploadProperties properties) {
            this.properties = properties;
            return this;
        }

        @Override
        public FileUploadType getFileUploadType() {
            return FileUploadType.LOCAL;
        }

        @Override
        public FileUploadProperties getUploadProperties() {
            return properties;
        }

        @Override
        public String uploadFile(InputStream inputStream, String fileName, String bucketName,
                boolean temporary) {
            uploadBucket = bucketName;
            String key = buildKey(fileName, temporary);
            try {
                store.put(key, new String(inputStream.readAllBytes(), StandardCharsets.UTF_8));
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return key;
        }

        @Override
        public void deleteFile(String key, String bucketName) {
            store.remove(key);
        }

        @Override
        public void renameFile(String oldKey, String newFileName, String bucketName) {
            store.put(newFileName, store.remove(oldKey));
        }

        @Override
        public InputStream downloadFile(String key, String bucketName) {
            return new ByteArrayInputStream(store.get(key).getBytes(StandardCharsets.UTF_8));
        }
    }

    @Test
    void buildsDateBasedKeysAndFileNamePrefix() {
        InMemoryFileService service = new InMemoryFileService();
        assertThat(service.generateDateBasedDirectory())
                .isEqualTo(LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd")));
        assertThat(service.generateFileNamePrefix()).matches("\\d{17}_[0-9a-f]{32}_");

        String key = service.buildKey("avatar.png", true);
        assertThat(key).startsWith("tmp/").endsWith("_avatar.png");
        String permanent = service.buildKey("avatar.png", false);
        assertThat(permanent).doesNotStartWith("tmp/").endsWith("_avatar.png");
        assertThatThrownBy(() -> service.buildKey(" ", false))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void defaultCopyFileUploadsToRequestedBucketAndClosesStream() {
        InMemoryFileService service = new InMemoryFileService();
        String oldKey = service.uploadFile(
                new ByteArrayInputStream("content".getBytes(StandardCharsets.UTF_8)),
                "old.txt", "bucket-a", false);
        assertThat(service.uploadBucket).isEqualTo("bucket-a");

        String newKey = service.copyFile(oldKey, "copy.txt", "bucket-b");
        assertThat(service.uploadBucket).isEqualTo("bucket-b");
        assertThat(service.store.get(newKey)).isEqualTo("content");
    }

    @Test
    void uploadAndDeleteDefaultBucketHelpersDelegateToConfiguredBucket() {
        InMemoryFileService service = new InMemoryFileService();
        FileUploadProperties properties = new FileUploadProperties();
        properties.setBucketName("default-bucket");
        InMemoryFileService configured = (InMemoryFileService) service.of(properties);

        String key = configured.uploadFile(
                new ByteArrayInputStream("x".getBytes(StandardCharsets.UTF_8)), "x.txt");
        assertThat(configured.uploadBucket).isEqualTo("default-bucket");

        String tmpKey = configured.uploadTemporaryFile(
                new ByteArrayInputStream("y".getBytes(StandardCharsets.UTF_8)), "y.txt");
        assertThat(tmpKey).startsWith("tmp/");

        configured.deleteFile(key);
        assertThat(configured.store).doesNotContainKey(key);
    }

    @Test
    void preSignedUrlsAreUnsupportedByDefault() {
        InMemoryFileService service = new InMemoryFileService();
        assertThatThrownBy(
                () -> service.generatePreSignedDownloadUrl("k", "b", Duration.ofMinutes(1)))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(
                () -> service.generatePreSignedUploadUrl("k", "b", Duration.ofMinutes(1)))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
