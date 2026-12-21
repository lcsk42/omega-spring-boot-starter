# omega-file-aws-spring-boot-starter

[简体中文](README.md) | English

> AWS S3 storage provider for the Omega file module, supporting server-side copy, batch delete, and pre-signed upload/download URLs.

## Overview

`omega-file-aws-spring-boot-starter` provides `AwsS3FileService`, which implements `FileService` with the AWS SDK for Java v2 S3 client and reports storage type `FileUploadType.AWS_S3`. It uses static credentials from `access-key-id` / `access-key-secret` together with a custom `endpoint` and forces path-style access, so it also works with S3-compatible services such as MinIO.

The implementation is registered through `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` and auto-configured by `FileAutoConfiguration` in the core module.

## Features

- Upload (buffered to a local temp file to determine Content-Length), download, single delete, and batch delete.
- Server-side `CopyObject` copy; the implementation copies within the same bucket only.
- Rename implemented as server-side copy to a new key followed by deleting the old key.
- `generatePreSignedDownloadUrl` and `generatePreSignedUploadUrl` for time-limited pre-signed URLs.
- Path-style access is forced and chunked encoding is disabled on the upload client, aiding compatibility with custom S3 gateways.
- Registered automatically as a `FileService` bean; no manual auto-configuration switch is required.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project is built against Spring Boot 3.3.13)
- Requires `omega-file-core-spring-boot-starter` and `omega-i18n-spring-boot-starter` (pulled in transitively)
- Brings in `software.amazon.awssdk:s3` transitively
- A reachable S3 or S3-compatible endpoint and valid Access Key / Secret Key

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-aws-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

The module is auto-configured through the core module's `FileAutoConfiguration`; no extra annotations are needed. Configure S3 in `application.yml`:

```yaml
framework:
  file:
    upload:
      # Required only when multiple providers exist; optional for a single provider
      file-upload-type: AWS_S3
      endpoint: http://localhost:9000
      region: us-east-1
      bucket-name: omega-files
      access-key-id: your-access-key-id
      access-key-secret: your-access-key-secret
```

`endpoint`, `region`, `access-key-id`, and `access-key-secret` are read when constructing `AwsS3FileService` to build the `S3Client` and `S3Presigner`. Overloads that use the default bucket also require `bucket-name`.

## Usage

```java
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.net.URL;
import java.time.Duration;
import java.util.List;

@Service
public class S3FileExample {

    private final FileService fileService;

    public S3FileExample(FileService fileService) {
        this.fileService = fileService;
    }

    public String upload(InputStream in, String fileName, String bucketName) {
        // Generate a permanent key and upload to the given bucket
        return fileService.uploadFile(in, fileName, bucketName);
    }

    public URL downloadUrl(String key, String bucketName) {
        // Pre-signed download URL valid for 10 minutes
        return fileService.generatePreSignedDownloadUrl(key, bucketName, Duration.ofMinutes(10));
    }

    public URL uploadUrl(String key, String bucketName) {
        // Pre-signed upload URL (PUT) valid for 10 minutes
        return fileService.generatePreSignedUploadUrl(key, bucketName, Duration.ofMinutes(10));
    }

    public void cleanup(List<String> keys, String bucketName) {
        // Uses the S3 batch deleteObjects API
        fileService.deleteFiles(keys, bucketName);
    }
}
```

Outside Spring it can be constructed directly:

```java
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import com.lcsk42.frameworks.starter.file.aws.service.AwsS3FileService;

public class ManualS3Example {

    public FileService create() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setEndpoint("http://localhost:9000");
        properties.setRegion("us-east-1");
        properties.setAccessKeyId("your-access-key-id");
        properties.setAccessKeySecret("your-access-key-secret");
        properties.setBucketName("omega-files");
        return new AwsS3FileService(properties);
    }
}
```

## Configuration Reference

This provider reuses `FileUploadProperties` under the prefix `framework.file.upload`.

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.file.upload.endpoint` | `String` | none | S3 or S3-compatible endpoint passed to `endpointOverride` and `URI.create`; must be a valid URI |
| `framework.file.upload.region` | `String` | none | Region such as `us-east-1`, used with `Region.of` |
| `framework.file.upload.access-key-id` | `String` | none | Static access key ID |
| `framework.file.upload.access-key-secret` | `String` | none | Static access key secret |
| `framework.file.upload.bucket-name` | `String` | none | Default bucket name |
| `framework.file.upload.file-upload-type` | `FileUploadType` | none | Only needed with multiple providers; set to `AWS_S3` |

`framework.file.upload.extra.public-bucket-name` is not read by this implementation.

## Implementation Notes

- **Client construction**: the constructor builds the clients from `AwsBasicCredentials` and `StaticCredentialsProvider` without the default credentials chain. Both `S3Client` and `S3Presigner` set `endpointOverride` and path-style access; `S3Client` disables `chunkedEncodingEnabled`.
- **Upload**: the input stream is first copied into a local temp file (`File.createTempFile("upload-", ".tmp")`) and then uploaded with `RequestBody.fromInputStream` using the known length; the temp file is deleted in `finally`. The local temp directory must be writable with enough space. IO failures are wrapped in a `ServiceException` carrying `error.file.upload-failed-detail` and `FileErrorCode.FILE_UPLOAD_FAILED`, which the i18n message source resolves for the request locale.
- **Copy**: overrides the default with a server-side `CopyObjectRequest` within the same `bucketName`, copying `oldKey` to the new permanent key from `buildKey(fileName, false)` and returning that key. Cross-bucket copy is not provided.
- **Rename**: copies to the new key from `buildKey(newFileName, false)` and deletes the old object. Because the method returns `void`, the caller cannot obtain the new key.
- **Delete**: `deleteFile` calls `deleteObject`; `deleteFiles` is overridden to call the batch `deleteObjects` API.
- **Download**: returns the `InputStream` from `s3Client.getObject`; the caller closes it. Apart from the upload IO wrapping, runtime exceptions from the AWS SDK propagate directly.
- **Pre-signed URLs**: download uses `presignGetObject` and upload uses `presignPutObject`. URLs are generated locally by `S3Presigner` without network calls; validity is controlled by the `Duration` passed by the caller.
- **Temporary files**: still use the `tmp/` key prefix; the module performs no expiration or cleanup.

## Related Documentation

- [Project root README](../../README.en.md)
- [Parent module omega-file-spring-boot-starter](../README.en.md)
- [Core module omega-file-core-spring-boot-starter](../omega-file-core-spring-boot-starter/README.en.md)
- [Local storage provider](../omega-file-local-spring-boot-starter/README.en.md)
- [Aliyun OSS storage provider](../omega-file-aliyun-spring-boot-starter/README.en.md)
- [SFTP storage provider](../omega-file-sftp-spring-boot-starter/README.en.md)
