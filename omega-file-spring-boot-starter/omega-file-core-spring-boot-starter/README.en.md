# omega-file-core-spring-boot-starter

[简体中文](README.md) | English

> Core of the Omega file module, providing the unified `FileService` contract, file upload configuration properties, and SPI-based auto-configuration.

## Overview

`omega-file-core-spring-boot-starter` defines the shared file storage abstraction `FileService`, the configuration properties `FileUploadProperties`, the storage type enum `FileUploadType`, and the auto-configuration class `FileAutoConfiguration`.

This module does not ship any storage implementation (`META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` is an empty file). Pair it with one of the provider modules below, or supply your own `FileService` implementation:

- `omega-file-local-spring-boot-starter` (`LOCAL`)
- `omega-file-aws-spring-boot-starter` (`AWS_S3`)
- `omega-file-aliyun-spring-boot-starter` (`ALIYUN_OSS`)
- `omega-file-sftp-spring-boot-starter` (`SFTP`)

## Features

- Unified `FileService` interface covering upload, temporary upload, download, delete, batch delete, rename, copy, and pre-signed URLs.
- Default methods provide date-based paths, timestamp + UUID file names, default-bucket overloads, copy, and batch delete.
- A single `framework.file.upload` prefix groups the provider type, endpoint, bucket, region, and credentials.
- SPI discovery via `ServiceLoader`: a single provider is auto-selected, while multiple providers are selected by `file-upload-type`.
- Auto-configuration is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`; no manual enabling is needed.
- A user-declared `FileService` bean overrides the auto-configured bean.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project is built against Spring Boot 3.3.13)
- Depends on `omega-common-spring-boot-starter`, `omega-i18n-spring-boot-starter`, and `commons-io` (brought in transitively)

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- Pair with at least one storage provider, for example local storage -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-local-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

Once the core module and one provider are on the classpath, `FileAutoConfiguration` takes effect automatically and registers a `FileService` bean. No `@EnableConfigurationProperties` or other annotation is required. Configure the basic properties in `application.yml`:

```yaml
framework:
  file:
    upload:
      # Only needed when multiple providers are present on the classpath
      file-upload-type: LOCAL
      # Default bucket or directory
      bucket-name: /data/upload
```

Then inject `FileService` directly:

```java
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

@Service
public class DocumentService {

    private final FileService fileService;

    public DocumentService(FileService fileService) {
        this.fileService = fileService;
    }

    public String save(InputStream in, String fileName) {
        // Upload to the default bucket and generate a permanent key
        return fileService.uploadFile(in, fileName);
    }
}
```

## Usage

The example below depends only on `FileService`; apart from pre-signed URLs, which only some providers support, every operation works with all built-in providers:

```java
import java.io.InputStream;
import java.net.URL;
import java.time.Duration;
import java.util.List;

public class FileUsageExample {

    private final FileService fileService;

    public FileUsageExample(FileService fileService) {
        this.fileService = fileService;
    }

    public void demo(InputStream permanentIn, InputStream temporaryIn, String bucketName)
            throws Exception {
        // 1. Permanent upload to the default bucket (providers may close the supplied stream)
        String key = fileService.uploadFile(permanentIn, "report.pdf");

        // 2. Temporary upload: the key starts with tmp/
        String tmpKey = fileService.uploadTemporaryFile(temporaryIn, "preview.png");

        // 3. Download (the caller must close the stream)
        try (InputStream downloaded = fileService.downloadFile(key)) {
            downloaded.readAllBytes();
        }

        // 4. Copy to a given bucket (the default implementation downloads and uploads, always generating a permanent key)
        String copyKey = fileService.copyFile(key, "report-copy.pdf", bucketName);

        // 5. Rename (returns void; the new key is generated internally and cannot be retrieved)
        fileService.renameFile(copyKey, "renamed.pdf");

        // 6. Batch delete: the default implementation calls deleteFile for each key
        fileService.deleteFiles(List.of(tmpKey));

        // 7. Pre-signed URL: only some providers support it; otherwise UnsupportedOperationException is thrown
        URL url = fileService.generatePreSignedDownloadUrl(key, bucketName, Duration.ofMinutes(10));
    }
}
```

### Key Generation Rules

The default methods on `FileService` define a consistent storage key format:

- Date directory: `generateDateBasedDirectory()` returns `yyyyMMdd`.
- File name prefix: `generateFileNamePrefix()` returns `yyyyMMddHHmmssSSS_{32-char UUID without dashes}_`.
- Full key: `buildKey(fileName, temporary)` returns
  - Temporary file: `tmp/{yyyyMMdd}/{prefix}{fileName}`
  - Permanent file: `{yyyyMMdd}/{prefix}{fileName}`

A blank `fileName` throws `IllegalArgumentException`. Temporary files are distinguished only by the `tmp/` prefix; the module offers no expiration or automatic cleanup, so applications must clean them up.

### Core API Methods

| Method | Description |
| --- | --- |
| `FileService of(FileUploadProperties properties)` | Creates or configures the implementation with the given properties |
| `FileUploadType getFileUploadType()` | Returns the storage type of the implementation |
| `FileUploadProperties getUploadProperties()` | Returns the current configuration properties |
| `String generateDateBasedDirectory()` | Default method; generates the `yyyyMMdd` date directory |
| `String generateFileNamePrefix()` | Default method; generates the timestamp + UUID prefix |
| `String buildKey(String fileName, boolean temporary)` | Default method; builds the full key |
| `String uploadFile(InputStream in, String fileName)` | Default method; uploads a permanent file to the default bucket |
| `String uploadFile(InputStream in, String fileName, String bucketName)` | Default method; uploads a permanent file to the given bucket |
| `String uploadTemporaryFile(InputStream in, String fileName)` | Default method; uploads a temporary file to the default bucket |
| `String uploadTemporaryFile(InputStream in, String fileName, String bucketName)` | Default method; uploads a temporary file to the given bucket |
| `String uploadFile(InputStream in, String fileName, String bucketName, boolean temporary)` | Abstract method; implemented by each provider |
| `String copyFile(String oldKey, String fileName, String bucketName)` | Default method; downloads then uploads as a permanent file; no default-bucket overload |
| `void deleteFile(String key)` | Default method; deletes from the default bucket |
| `void deleteFile(String key, String bucketName)` | Abstract method; deletes from the given bucket |
| `void deleteFiles(List<String> keys)` | Default method; batch-deletes from the default bucket |
| `void deleteFiles(List<String> keys, String bucketName)` | Default method; calls `deleteFile` for each key |
| `void renameFile(String oldKey, String newFileName)` | Default method; renames a file in the default bucket |
| `void renameFile(String oldKey, String newFileName, String bucketName)` | Abstract method; renames a file in the given bucket |
| `InputStream downloadFile(String key)` | Default method; downloads from the default bucket |
| `InputStream downloadFile(String key, String bucketName)` | Abstract method; downloads from the given bucket |
| `URL generatePreSignedDownloadUrl(String key, String bucketName, Duration duration)` | Throws `UnsupportedOperationException` by default; overridden by providers |
| `URL generatePreSignedUploadUrl(String key, String bucketName, Duration duration)` | Throws `UnsupportedOperationException` by default; overridden by providers |

All overloads that refer to the "default bucket" use `getUploadProperties().getBucketName()`. The default `copyFile` reads the source via `downloadFile`, closes the stream in try-with-resources, and wraps an `IOException` in a `ServiceException` carrying the `error.file.copy-failed-detail` message key and `FileErrorCode.FILE_COPY_FAILED`.

### Internationalization (i18n)

This module ships file-domain message bundles:

```text
i18n/omega/file/messages.properties
i18n/omega/file/messages_zh_CN.properties
```

They provide keys such as `error.file.upload-failed-detail`, `error.file.not-found-detail`, and `error.file.copy-failed-detail`. Exceptions carry `messageKey` and `messageArgs`; `omega-i18n-spring-boot-starter` and the Web/Gateway exception handlers resolve them using `Accept-Language`. When i18n is disabled, the exception handler returns the message key.

## Configuration Reference

`FileUploadProperties` binds the prefix `framework.file.upload` (constant `FileUploadProperties.PREFIX`) using Spring Boot relaxed binding, so kebab-case is used in YAML. All fields default to `null`; the module ships no `default-*.yml`.

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.file.upload.file-upload-type` | `FileUploadType` | none | Selects a provider when several are present; values: `LOCAL`, `AWS_S3`, `ALIYUN_OSS`, `SFTP`. Ignored when only one provider exists |
| `framework.file.upload.endpoint` | `String` | none | Cloud storage endpoint URL or SFTP host |
| `framework.file.upload.bucket-name` | `String` | none | Default bucket/container name; root directory for local storage, remote base directory for SFTP |
| `framework.file.upload.region` | `String` | none | Cloud region identifier, required by AWS S3 and Aliyun OSS |
| `framework.file.upload.access-key-id` | `String` | none | Access key ID; SFTP username |
| `framework.file.upload.access-key-secret` | `String` | none | Access key secret; SFTP password |
| `framework.file.upload.extra.public-bucket-name` | `String` | none | Reserved public bucket name; not read by any built-in provider |

## Auto-Configuration and SPI Mechanics

`FileAutoConfiguration` is registered through `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and binds properties with `@EnableConfigurationProperties({FileUploadProperties.class})`. Its `fileService()` bean is annotated with `@ConditionalOnMissingBean` and applies this logic:

1. `ServiceLoader.load(FileService.class)` reads and instantiates every implementation registered in `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` (implementations need a no-arg constructor).
2. No implementation found: throws `IllegalArgumentException("No FileService implementation available")`.
3. Exactly one implementation: returns `impl.of(properties)` without checking `file-upload-type`.
4. Multiple implementations: requires a non-null `file-upload-type` (`Objects.requireNonNull` throws `NullPointerException` otherwise), filters by `getFileUploadType()`, and calls `of(properties)`; no match throws `IllegalArgumentException`.
5. A `ServiceConfigurationError` during loading is wrapped in `IllegalStateException("Failed to load FileService implementations")`.

When initialization completes, it logs at DEBUG level: `[Omega] - Auto Configuration 'File' completed initialization.`

## Extension and Customization

There are two ways to add custom storage:

1. **SPI registration** (for coexistence with built-in providers): implement `FileService`, provide a public no-arg constructor, and register the fully qualified class name in `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService`. `of(FileUploadProperties)` returns the configured instance, `getFileUploadType()` returns one of the existing `FileUploadType` constants, and `framework.file.upload.file-upload-type` selects it.
2. **Bean override**: declare your own `FileService` bean in a Spring configuration. Because the auto-configured bean is `@ConditionalOnMissingBean`, your bean is used directly and SPI selection is bypassed.

## Related Documentation

- [Project root README](../../README.en.md)
- [Parent module omega-file-spring-boot-starter](../README.en.md)
- [Local storage provider](../omega-file-local-spring-boot-starter/README.en.md)
- [AWS S3 storage provider](../omega-file-aws-spring-boot-starter/README.en.md)
- [Aliyun OSS storage provider](../omega-file-aliyun-spring-boot-starter/README.en.md)
- [SFTP storage provider](../omega-file-sftp-spring-boot-starter/README.en.md)
