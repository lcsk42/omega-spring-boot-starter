# omega-file-local-spring-boot-starter

[简体中文](README.md) | English

> Local filesystem storage provider for the Omega file module, reading and writing files under the directory configured by `bucket-name`.

## Overview

`omega-file-local-spring-boot-starter` provides `LocalFileService`, a local filesystem implementation of `FileService` with storage type `FileUploadType.LOCAL`. It registers itself through the SPI file `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` and is wired automatically by `FileAutoConfiguration` from the core module.

In this implementation, `bucketName` represents a local root directory: upload, download, delete, rename, and related operations resolve storage keys beneath that directory. When `bucketName` is empty, the key itself is used as a relative path against the JVM working directory.

## Features

- Upload, download, delete, rename, and copy backed by the local filesystem.
- Uploads create missing parent directories with `mkdirs`; a failure throws `ServiceException`.
- Storage keys follow the shared `[tmp/]yyyyMMdd/yyyyMMddHHmmssSSS_{32-char UUID}_{fileName}` rule.
- Falls back to the current working directory when `bucketName` is empty, and avoids duplicating the bucket prefix if the key already starts with `bucketName/`.
- Registered automatically as a `FileService` bean; no manual auto-configuration switch is required.
- Pre-signed URLs are not supported and throw `UnsupportedOperationException`.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project is built against Spring Boot 3.3.13)
- Requires `omega-file-core-spring-boot-starter` and `omega-i18n-spring-boot-starter` (pulled in transitively)
- Read/write permission on the target directory and sufficient disk space

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-local-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

The module is auto-configured through the core module's `FileAutoConfiguration`; no extra annotations are needed. If this is the only provider on the classpath, configure the root directory:

```yaml
framework:
  file:
    upload:
      bucket-name: /data/omega/upload
```

If other storage providers are also on the classpath, specify the type explicitly:

```yaml
framework:
  file:
    upload:
      file-upload-type: LOCAL
      bucket-name: /data/omega/upload
```

## Usage

Using the injected `FileService` (recommended):

```java
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

@Service
public class LocalFileExample {

    private final FileService fileService;

    public LocalFileExample(FileService fileService) {
        this.fileService = fileService;
    }

    public String upload(MultipartFile file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            // Written to {bucket-name}/{yyyyMMdd}/{prefix}{originalFileName}
            return fileService.uploadFile(in, file.getOriginalFilename());
        }
    }

    public String uploadTemporary(MultipartFile file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            // Written to {bucket-name}/tmp/{yyyyMMdd}/{prefix}{originalFileName}
            return fileService.uploadTemporaryFile(in, file.getOriginalFilename());
        }
    }
}
```

It can also be instantiated directly outside Spring:

```java
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import com.lcsk42.frameworks.starter.file.local.service.LocalFileService;

public class ManualLocalExample {

    public FileService create() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setBucketName("/data/omega/upload");
        // No-arg constructor + of(properties), matching how SPI wires it
        return new LocalFileService().of(properties);
        // Or use new LocalFileService(properties) directly
    }
}
```

## Configuration Reference

This provider reuses `FileUploadProperties` under the prefix `framework.file.upload`. Other properties (`endpoint`, `region`, `access-key-id`, `access-key-secret`, etc.) are not read by `LocalFileService`.

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.file.upload.bucket-name` | `String` | none | Local storage root directory; when empty, keys are relative paths under the JVM working directory |
| `framework.file.upload.file-upload-type` | `FileUploadType` | none | Only needed when multiple `FileService` providers exist; set to `LOCAL` |

Overloads that use the default bucket (`uploadFile(in, name)`, `deleteFile(key)`, `downloadFile(key)`, etc.) use `framework.file.upload.bucket-name`. You can also pass a different directory as `bucketName` to methods that accept it.

## Implementation Notes

- **Path resolution**: `resolveFile` converts backslashes to `/` in both `bucketName` and key, trims trailing slashes from `bucketName`, uses the key as-is when it equals `bucketName` or starts with `bucketName/`, and otherwise resolves it with `new File(bucketName, key)`.
- **Upload**: the input stream is closed by `try-with-resources`; an IO failure throws a `ServiceException` carrying `error.file.upload-failed-detail` and `FileErrorCode.FILE_UPLOAD_FAILED`.
- **Download**: a missing file throws a `ServiceException` carrying `error.file.not-found-detail` and `FileErrorCode.FILE_NOT_FOUND`; the caller must close the returned `FileInputStream`.
- **Delete**: a missing file is ignored silently; a failed deletion throws a `ServiceException` carrying `error.file.delete-failed-detail` and `FileErrorCode.FILE_DELETE_FAILED`.
- **Rename**: the new key is generated with `buildKey(newFileName, false)` (a permanent key under the current date directory). A missing source file is ignored silently, and a failed `renameTo` throws a `ServiceException` carrying `error.file.rename-failed-detail`. Because the method returns `void`, the caller cannot obtain the new key.
- **i18n**: messages come from `i18n/omega/file/messages*.properties` in `omega-file-core-spring-boot-starter` and are resolved for the request locale by `omega-i18n-spring-boot-starter`.
- **Copy**: uses the `FileService` default implementation (download then upload as a permanent file); batch delete calls `deleteFile` for each key.
- **Temporary files**: only stored under the `tmp/` subdirectory; no expiration or cleanup is implemented.
- **Pre-signed URLs**: not overridden; `generatePreSignedDownloadUrl` and `generatePreSignedUploadUrl` throw `UnsupportedOperationException`.
- **Multi-instance deployments**: local storage relies on the host disk, so multiple instances need a shared volume or an object storage provider.

## Related Documentation

- [Project root README](../../README.en.md)
- [Parent module omega-file-spring-boot-starter](../README.en.md)
- [Core module omega-file-core-spring-boot-starter](../omega-file-core-spring-boot-starter/README.en.md)
- [AWS S3 storage provider](../omega-file-aws-spring-boot-starter/README.en.md)
- [Aliyun OSS storage provider](../omega-file-aliyun-spring-boot-starter/README.en.md)
- [SFTP storage provider](../omega-file-sftp-spring-boot-starter/README.en.md)
