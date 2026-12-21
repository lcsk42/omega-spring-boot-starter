# omega-file-spring-boot-starter

[简体中文](README.md) | English

> Aggregator for the Omega file module, organizing the core file storage contract and the local, AWS S3, Aliyun OSS, and SFTP storage implementations.

## Overview

`omega-file-spring-boot-starter` is the Maven aggregator (`packaging=pom`) for the `omega-file` module. It contains no business code and declares no dependencies on its child modules; it only organizes and builds the modules listed below. In practice, depend directly on the core module plus at least one storage provider module.

The core module abstracts storage differences behind the `FileService` interface and uses Java `ServiceLoader` (SPI) inside its Spring Boot auto-configuration to discover implementations on the classpath. The `FileService` bean is selected automatically when there is a single implementation, or by configuration when several are present.

File-domain error messages ship in `omega-file-core-spring-boot-starter` under `i18n/omega/file/messages.properties` and `messages_zh_CN.properties`. Storage providers throw localized exceptions with `ServiceException.of(messageKey, args, FileErrorCode)`, which are rendered in the request language by `omega-i18n-spring-boot-starter` together with the Web/Gateway exception handlers.

## Modules

| Module | Description |
| --- | --- |
| [omega-file-core-spring-boot-starter](omega-file-core-spring-boot-starter/README.en.md) | Core: `FileService` interface, `FileUploadProperties`, `FileUploadType` enum, and auto-configuration |
| [omega-file-local-spring-boot-starter](omega-file-local-spring-boot-starter/README.en.md) | Local filesystem implementation `LocalFileService` |
| [omega-file-aws-spring-boot-starter](omega-file-aws-spring-boot-starter/README.en.md) | AWS S3 implementation `AwsS3FileService` (supports pre-signed URLs) |
| [omega-file-aliyun-spring-boot-starter](omega-file-aliyun-spring-boot-starter/README.en.md) | Aliyun OSS implementation `AliyunOssFileService` (supports pre-signed URLs) |
| [omega-file-sftp-spring-boot-starter](omega-file-sftp-spring-boot-starter/README.en.md) | SFTP implementation `SftpFileService` |

## Requirements

- Java 21
- Spring Boot 3.3.x (the project is built against Spring Boot 3.3.13)
- Maven multi-module build

## Installation

The aggregator itself has the Maven coordinates `com.lcsk42:omega-file-spring-boot-starter:1.0.0`. It exists only for aggregation; **depending on this POM does not pull in any provider module**. Add the core module and one or more provider modules to your project:

```xml
<!-- Core: API, configuration properties, and auto-configuration -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- Pick one storage provider, for example local storage -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-local-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

Each provider already depends transitively on `omega-file-core-spring-boot-starter`, but declaring the core module explicitly keeps the dependency graph clear. All `omega-file-*` artifacts are listed in `omega-bom-spring-boot-starter` as well, so `<version>` can be omitted when the BOM is imported.

## Quick Start

1. Add the core module and the provider module you need.
2. Configure storage settings in `application.yml` (prefix `framework.file.upload`):

```yaml
framework:
  file:
    upload:
      # Only needed when multiple providers are on the classpath; a single provider is selected automatically
      file-upload-type: LOCAL
      bucket-name: /data/upload
```

3. Inject `FileService` directly; no manual auto-configuration switch is required:

```java
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Service
public class AvatarService {

    private final FileService fileService;

    public AvatarService(FileService fileService) {
        this.fileService = fileService;
    }

    public String upload(MultipartFile file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            // Stored in the default bucket configured by framework.file.upload.bucket-name
            return fileService.uploadFile(in, file.getOriginalFilename());
        }
    }
}
```

## Configuration Reference

All properties are defined in `FileUploadProperties` under the prefix `framework.file.upload`, and none has a built-in default value. Each provider requires a different subset of fields; see the provider READMEs and the [core module documentation](omega-file-core-spring-boot-starter/README.en.md).

| Property | Type | Description |
| --- | --- | --- |
| `framework.file.upload.file-upload-type` | `FileUploadType` | Storage type used to choose among multiple providers; values: `LOCAL`, `AWS_S3`, `ALIYUN_OSS`, `SFTP` |
| `framework.file.upload.endpoint` | `String` | Storage service endpoint URL, used by cloud storage and SFTP |
| `framework.file.upload.bucket-name` | `String` | Default bucket or directory name |
| `framework.file.upload.region` | `String` | Region identifier, used by AWS S3 and Aliyun OSS |
| `framework.file.upload.access-key-id` | `String` | Access key ID; for SFTP this is the username |
| `framework.file.upload.access-key-secret` | `String` | Access key secret; for SFTP this is the password |
| `framework.file.upload.extra.public-bucket-name` | `String` | Reserved public bucket name; none of the built-in providers currently reads it |

## Provider Selection and SPI Mechanics

The `FileAutoConfiguration` class in the core module is registered through `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and applies the following logic at startup:

1. It loads every implementation registered in `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` via `ServiceLoader.load(FileService.class)`.
2. If no implementation is found, it throws `IllegalArgumentException("No FileService implementation available")`.
3. If exactly one implementation is found, it returns the instance produced by calling `of(properties)` on it; `file-upload-type` is ignored in this case even if configured.
4. If multiple implementations are found, it reads `framework.file.upload.file-upload-type` and picks the provider whose `getFileUploadType()` matches; a missing value or no match results in an exception.
5. If the application declares its own `FileService` bean, the auto-configured bean is skipped because the `@Bean` method carries `@ConditionalOnMissingBean`.

In day-to-day use, add "core + one provider", or "core + multiple providers + `file-upload-type`". Note that adding several providers without setting the type will fail at startup.

## Extension and Customization

- Custom storage: implement `FileService`, provide a public no-arg constructor, implement `FileService of(FileUploadProperties properties)`, and register the fully qualified class name in `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService`.
- If only the custom implementation is registered on the classpath, it is selected automatically. If it coexists with others, its `getFileUploadType()` must return one of the existing `FileUploadType` constants (`LOCAL`, `AWS_S3`, `ALIYUN_OSS`, `SFTP`) and the matching `file-upload-type` must be configured.
- Alternatively, declare your own `FileService` bean to override the auto-configured one.
- Shared key generation, the temporary path prefix, default-bucket overloads, copy, and batch delete defaults are all default methods on `FileService`; see the [core module documentation](omega-file-core-spring-boot-starter/README.en.md).

## Related Documentation

- [Project root README](../README.en.md)
- [Core module omega-file-core-spring-boot-starter](omega-file-core-spring-boot-starter/README.en.md)
- [Local storage omega-file-local-spring-boot-starter](omega-file-local-spring-boot-starter/README.en.md)
- [AWS S3 storage omega-file-aws-spring-boot-starter](omega-file-aws-spring-boot-starter/README.en.md)
- [Aliyun OSS storage omega-file-aliyun-spring-boot-starter](omega-file-aliyun-spring-boot-starter/README.en.md)
- [SFTP storage omega-file-sftp-spring-boot-starter](omega-file-sftp-spring-boot-starter/README.en.md)
