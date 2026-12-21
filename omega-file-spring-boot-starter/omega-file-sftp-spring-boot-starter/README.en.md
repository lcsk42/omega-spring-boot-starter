# omega-file-sftp-spring-boot-starter

[简体中文](README.md) | English

> SFTP storage provider for the Omega file module, connecting to a remote server via JSch and managing files under the directory configured by `bucket-name`.

## Overview

`omega-file-sftp-spring-boot-starter` provides `SftpFileService`, which implements `FileService` using `com.github.mwiede:jsch` and reports storage type `FileUploadType.SFTP`. It reuses the core configuration properties: `endpoint` is the SFTP server address, `access-key-id` is the login username, `access-key-secret` is the login password, and `bucket-name` is the remote base directory.

The implementation is registered through `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` and auto-configured by `FileAutoConfiguration` in the core module.

## Features

- Supports both `host` and `host:port` formats for `endpoint`; a missing or non-numeric port falls back to `22`.
- Lazily creates the connection: the constructor only stores properties, while the first file operation opens the SFTP session and channel. A connected `ChannelSftp` is reused and reconnected automatically when disconnected.
- Uploads create remote directories level by level (`lstat` / `mkdir` / `cd`).
- Supports download, delete, rename, plus the inherited copy and batch delete behavior.
- A blank endpoint throws `ServiceException` when connecting.
- Registered automatically as a `FileService` bean; no manual auto-configuration switch is required.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project is built against Spring Boot 3.3.13)
- Requires `omega-file-core-spring-boot-starter` and `omega-i18n-spring-boot-starter` (pulled in transitively)
- Brings in `com.github.mwiede:jsch` transitively
- A reachable SFTP server, valid credentials, and read/write permission on the target directory

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-sftp-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

The module is auto-configured through the core module's `FileAutoConfiguration`; no extra annotations are needed. Configure SFTP in `application.yml`:

```yaml
framework:
  file:
    upload:
      # Required only when multiple providers exist; optional for a single provider
      file-upload-type: SFTP
      endpoint: sftp.example.com:2222
      bucket-name: /data/omega/upload
      access-key-id: sftp-user
      access-key-secret: sftp-password
```

`endpoint` can be written as `sftp.example.com` (default port 22) or `sftp.example.com:2222`. If the port part is not numeric (for example `sftp.example.com:invalid`), the implementation falls back to port `22`.

## Usage

```java
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

@Service
public class SftpFileExample {

    private final FileService fileService;

    public SftpFileExample(FileService fileService) {
        this.fileService = fileService;
    }

    public String upload(InputStream in, String fileName) {
        // Creates the date directory under bucket-name on the remote server and uploads
        return fileService.uploadFile(in, fileName);
    }

    public String uploadTemporary(InputStream in, String fileName) {
        // Stored under the remote bucket-name/tmp/{yyyyMMdd}/ directory
        return fileService.uploadTemporaryFile(in, fileName);
    }

    public byte[] download(String key) throws IOException {
        try (InputStream in = fileService.downloadFile(key)) {
            return in.readAllBytes();
        }
    }

    public void delete(String key) {
        fileService.deleteFile(key);
    }
}
```

Outside Spring it can be constructed directly:

```java
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import com.lcsk42.frameworks.starter.file.sftp.service.SftpFileService;

public class ManualSftpExample {

    public FileService create() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setEndpoint("sftp.example.com:2222");
        properties.setBucketName("/data/omega/upload");
        properties.setAccessKeyId("sftp-user");
        properties.setAccessKeySecret("sftp-password");
        return new SftpFileService(properties);
    }
}
```

## Configuration Reference

This provider reuses `FileUploadProperties` under the prefix `framework.file.upload`.

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.file.upload.endpoint` | `String` | none | SFTP server address as `host` or `host:port`, default port 22; blank causes `ServiceException` on connect |
| `framework.file.upload.access-key-id` | `String` | none | SFTP login username |
| `framework.file.upload.access-key-secret` | `String` | none | SFTP login password |
| `framework.file.upload.bucket-name` | `String` | none | Remote base directory |
| `framework.file.upload.file-upload-type` | `FileUploadType` | none | Only needed with multiple providers; set to `SFTP` |

`framework.file.upload.region` and `framework.file.upload.extra.public-bucket-name` are not read by this implementation.

## Implementation Notes

- **Connection handling**: `getFtpClient()` reuses `channelSftp` when it is connected; otherwise it logs in with `JSch.getSession(username, hostname, port)`, sets the password, `StrictHostKeyChecking=no`, and a session timeout of `60_000` ms, then opens the `sftp` channel. On connection failure it disconnects any created channel and session and throws a `ServiceException` carrying `error.file.connection-failed` and `FileErrorCode.SFTP_OPERATION_FAILED`.
- **Upload**: after generating the key, it splits the directory and file name at the last `/`, calls `createDirectoryAndChangeToIt(bucketName + "/" + directory)` to check existence with `lstat` and `mkdir` / `cd` as needed, then calls `channelSftp.put(inputStream, filename)`. Directory traversal splits on `/` and skips empty segments. Failures throw a `ServiceException` carrying `error.file.upload-failed-detail`.
- **Delete**: if the key does not start with `bucketName`, it first calls `cd(bucketName)`, then `channelSftp.rm(key)`. Failures (including a missing file) throw a `ServiceException` carrying `error.file.delete-failed-detail`.
- **Rename**: `StringUtils.replace(oldKey, FilenameUtils.getName(oldKey), newFileName)` replaces the file name in the old path with `newFileName` to form a new path in the same directory, then `channelSftp.rename(oldKey, newPath)` is executed. It does not regenerate the date directory or UUID prefix, and the method returns `void`. Failures throw a `ServiceException` carrying `error.file.rename-failed-detail`.
- **Download**: if the key does not start with `bucketName`, it first calls `cd(bucketName)`, then returns the `InputStream` from `channelSftp.get(key)`. Failures throw a `ServiceException` carrying `error.file.download-failed-detail`.
- **Copy and batch delete**: the defaults are not overridden. `copyFile` downloads and re-uploads to generate a permanent key; `deleteFiles` calls `deleteFile` for each key.
- **Pre-signed URLs**: not implemented; `generatePreSignedDownloadUrl` / `generatePreSignedUploadUrl` throw `UnsupportedOperationException`.
- **Concurrency and state**: the service instance holds a single mutable `ChannelSftp` field that is reused or reconnected on each operation; sharing one instance across threads requires attention to concurrent use of the connection.
- **Host key checking**: the connection disables `StrictHostKeyChecking`, so server host keys are not verified. Use only in trusted networks or test environments, and assess man-in-the-middle risk for production.
- **Temporary files**: still use the `tmp/` key prefix; the module performs no expiration or cleanup.

## Related Documentation

- [Project root README](../../README.en.md)
- [Parent module omega-file-spring-boot-starter](../README.en.md)
- [Core module omega-file-core-spring-boot-starter](../omega-file-core-spring-boot-starter/README.en.md)
- [Local storage provider](../omega-file-local-spring-boot-starter/README.en.md)
- [AWS S3 storage provider](../omega-file-aws-spring-boot-starter/README.en.md)
- [Aliyun OSS storage provider](../omega-file-aliyun-spring-boot-starter/README.en.md)
