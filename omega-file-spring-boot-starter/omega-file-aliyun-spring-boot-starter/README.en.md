# omega-file-aliyun-spring-boot-starter

[简体中文](README.md) | English

> Aliyun OSS storage provider for the Omega file module, using V4 signatures and supporting server-side copy, batch delete, and pre-signed URLs.

## Overview

`omega-file-aliyun-spring-boot-starter` provides `AliyunOssFileService`, which implements `FileService` using the Aliyun `aliyun-sdk-oss` SDK and reports storage type `FileUploadType.ALIYUN_OSS`. The client is built from `endpoint`, `region`, and static `access-key-id` / `access-key-secret`, with V4 signatures explicitly enabled.

The implementation is registered through `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` and auto-configured by `FileAutoConfiguration` in the core module.

## Features

- File upload, download, single delete, and batch delete.
- Server-side `copyObject` copy (within the same bucket).
- Rename implemented as server-side copy to a new key followed by deleting the old object.
- Pre-signed download URLs and pre-signed PUT upload URLs.
- Uses OSS V4 signatures and validates that `region` is not blank during construction.
- Registered automatically as a `FileService` bean; no manual auto-configuration switch is required.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project is built against Spring Boot 3.3.13)
- Requires `omega-file-core-spring-boot-starter` (pulled in transitively)
- Brings in `com.aliyun.oss:aliyun-sdk-oss` transitively
- A reachable Aliyun OSS endpoint, region, bucket, and valid AccessKey

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-aliyun-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

The module is auto-configured through the core module's `FileAutoConfiguration`; no extra annotations are needed. Configure OSS in `application.yml`:

```yaml
framework:
  file:
    upload:
      # Required only when multiple providers exist; optional for a single provider
      file-upload-type: ALIYUN_OSS
      endpoint: https://oss-cn-hangzhou.aliyuncs.com
      region: cn-hangzhou
      bucket-name: omega-files
      access-key-id: your-access-key-id
      access-key-secret: your-access-key-secret
```

`region` is mandatory: if it is null or blank, constructing `AliyunOssFileService` throws `IllegalArgumentException("Alibaba Cloud OSS region must not be blank")`. `endpoint`, `access-key-id`, and `access-key-secret` build the OSS client, while `bucket-name` is used by default-bucket overloads.

## Usage

```java
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URL;
import java.time.Duration;

@Service
public class AliyunOssFileExample {

    private final FileService fileService;

    public AliyunOssFileExample(FileService fileService) {
        this.fileService = fileService;
    }

    public String upload(InputStream in, String fileName) {
        // Upload to the default bucket configured by framework.file.upload.bucket-name
        return fileService.uploadFile(in, fileName);
    }

    public String copy(String oldKey, String fileName, String bucketName) {
        // OSS server-side copy returning a new permanent key
        return fileService.copyFile(oldKey, fileName, bucketName);
    }

    public URL downloadUrl(String key, String bucketName) {
        // Pre-signed download URL valid for 15 minutes
        return fileService.generatePreSignedDownloadUrl(key, bucketName, Duration.ofMinutes(15));
    }

    public URL uploadUrl(String key, String bucketName) {
        // Pre-signed PUT upload URL valid for 15 minutes
        return fileService.generatePreSignedUploadUrl(key, bucketName, Duration.ofMinutes(15));
    }
}
```

Outside Spring it can be constructed directly:

```java
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import com.lcsk42.frameworks.starter.file.aliyun.service.AliyunOssFileService;

public class ManualOssExample {

    public FileService create() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setEndpoint("https://oss-cn-hangzhou.aliyuncs.com");
        properties.setRegion("cn-hangzhou");
        properties.setAccessKeyId("your-access-key-id");
        properties.setAccessKeySecret("your-access-key-secret");
        properties.setBucketName("omega-files");
        return new AliyunOssFileService(properties);
    }
}
```

## Configuration Reference

This provider reuses `FileUploadProperties` under the prefix `framework.file.upload`.

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.file.upload.endpoint` | `String` | none | OSS service endpoint, e.g. `https://oss-cn-hangzhou.aliyuncs.com` |
| `framework.file.upload.region` | `String` | none | OSS region, e.g. `cn-hangzhou`; **required**, construction fails if blank |
| `framework.file.upload.access-key-id` | `String` | none | Access key ID |
| `framework.file.upload.access-key-secret` | `String` | none | Access key secret |
| `framework.file.upload.bucket-name` | `String` | none | Default bucket name |
| `framework.file.upload.file-upload-type` | `FileUploadType` | none | Only needed with multiple providers; set to `ALIYUN_OSS` |

`framework.file.upload.extra.public-bucket-name` is not read by this implementation.

## Implementation Notes

- **Client construction**: after checking that `region` is not blank, the constructor uses `OSSClientBuilder.create()` with `endpoint`, `region`, and `CredentialsProviderFactory.newDefaultCredentialProvider(accessKeyId, accessKeySecret)`, and sets `SignVersion.V4` through `ClientBuilderConfiguration`.
- **Upload**: calls `ossClient.putObject(bucketName, key, inputStream)` with a key generated by the shared rule; `bucketName` is used directly as the target bucket.
- **Copy**: overrides the default with a same-bucket `copyObject(bucketName, oldKey, bucketName, key)`; the destination key is the permanent key from `buildKey(fileName, false)`, and the new key is returned. Cross-bucket copy is not provided.
- **Rename**: copies to the new key from `buildKey(newFileName, false)`, then deletes the old object. Because the method returns `void`, the caller cannot obtain the new key.
- **Delete**: `deleteFile` calls `deleteObject`; `deleteFiles` is overridden to use a batch `DeleteObjectsRequest.withKeys(keys)`.
- **Download**: returns `ossClient.getObject(bucketName, key).getObjectContent()`; the caller closes the stream.
- **Pre-signed URLs**: download uses `generatePresignedUrl(bucket, key, expiration)`; upload builds a `GeneratePresignedUrlRequest(bucket, key, HttpMethod.PUT)` with an expiration. Expiration is computed from `LocalDateTime.now().plus(duration)` converted to a `Date` using `ZoneId.systemDefault()`.
- **Exception handling**: apart from constructor validation, SDK exceptions are not wrapped and runtime exceptions from the OSS SDK propagate directly.
- **i18n**: uses `FileErrorCode` together with the `i18n/omega/file/messages*.properties` bundles from `omega-file-core`, allowing exceptions to be localized at the Web/Gateway response boundary for the request locale.
- **Temporary files**: still use the `tmp/` key prefix; the module performs no expiration or cleanup.

## Related Documentation

- [Project root README](../../README.en.md)
- [Parent module omega-file-spring-boot-starter](../README.en.md)
- [Core module omega-file-core-spring-boot-starter](../omega-file-core-spring-boot-starter/README.en.md)
- [Local storage provider](../omega-file-local-spring-boot-starter/README.en.md)
- [AWS S3 storage provider](../omega-file-aws-spring-boot-starter/README.en.md)
- [SFTP storage provider](../omega-file-sftp-spring-boot-starter/README.en.md)
