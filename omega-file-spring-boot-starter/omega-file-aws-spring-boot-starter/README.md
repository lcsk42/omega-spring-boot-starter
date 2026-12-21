# omega-file-aws-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 文件模块的 AWS S3 存储实现，支持服务端拷贝、批量删除与预签名上传/下载 URL。

## 简介

`omega-file-aws-spring-boot-starter` 提供 `AwsS3FileService`，基于 AWS SDK for Java v2 S3 客户端实现 `FileService`，存储类型为 `FileUploadType.AWS_S3`。实现使用配置中的静态凭证（`access-key-id` / `access-key-secret`）与自定义 `endpoint`，并强制启用 path-style 访问，因此同样适用于 MinIO 等 S3 兼容服务。

实现通过 `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 注册为 SPI 实现，由核心模块的 `FileAutoConfiguration` 自动装配。

## 功能特性

- 文件上传（先落地临时文件以确定 Content-Length）、下载、单个删除与批量删除。
- 服务端 `CopyObject` 复制，仅支持同一 bucket 内复制。
- 重命名为“服务端复制到新 key + 删除旧 key”。
- 支持 `generatePreSignedDownloadUrl` 与 `generatePreSignedUploadUrl` 生成限时预签名 URL。
- 强制 path-style 访问并关闭上传客户端的 chunked encoding，兼容自建 S3 网关。
- 自动注册为 `FileService` Bean，无需手动启用自动配置。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- 需要 `omega-file-core-spring-boot-starter` 与 `omega-i18n-spring-boot-starter`（由本模块传递引入）
- 传递引入 `software.amazon.awssdk:s3`
- 可访问的 S3 或 S3 兼容服务端点，以及有效的 Access Key / Secret Key

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-aws-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

本模块通过核心模块的 `FileAutoConfiguration` 自动装配，无需额外注解。在 `application.yml` 中配置 S3 参数：

```yaml
framework:
  file:
    upload:
      # 存在多个实现时必须配置；唯一实现时可省略
      file-upload-type: AWS_S3
      endpoint: http://localhost:9000
      region: us-east-1
      bucket-name: omega-files
      access-key-id: your-access-key-id
      access-key-secret: your-access-key-secret
```

`endpoint`、`region`、`access-key-id`、`access-key-secret` 均在构造 `AwsS3FileService` 时被读取并用于创建 `S3Client` 与 `S3Presigner`；使用默认 bucket 的重载方法还需要 `bucket-name`。

## 使用示例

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
        // 生成永久 key 并上传到指定 bucket
        return fileService.uploadFile(in, fileName, bucketName);
    }

    public URL downloadUrl(String key, String bucketName) {
        // 生成 10 分钟内有效的预签名下载 URL
        return fileService.generatePreSignedDownloadUrl(key, bucketName, Duration.ofMinutes(10));
    }

    public URL uploadUrl(String key, String bucketName) {
        // 生成 10 分钟内有效的预签名上传 URL（PUT）
        return fileService.generatePreSignedUploadUrl(key, bucketName, Duration.ofMinutes(10));
    }

    public void cleanup(List<String> keys, String bucketName) {
        // 使用 S3 批量删除接口 deleteObjects
        fileService.deleteFiles(keys, bucketName);
    }
}
```

非 Spring 环境可直接构造：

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

## 配置项

本实现复用 `FileUploadProperties`，前缀 `framework.file.upload`。

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.file.upload.endpoint` | `String` | 无 | S3 或 S3 兼容服务端点，传入 `endpointOverride` 与 `URI.create`，必须为合法 URI |
| `framework.file.upload.region` | `String` | 无 | 区域，如 `us-east-1`，用于 `Region.of` |
| `framework.file.upload.access-key-id` | `String` | 无 | 静态访问密钥 ID |
| `framework.file.upload.access-key-secret` | `String` | 无 | 静态访问密钥 Secret |
| `framework.file.upload.bucket-name` | `String` | 无 | 默认 bucket 名称 |
| `framework.file.upload.file-upload-type` | `FileUploadType` | 无 | 仅多实现时需要，值为 `AWS_S3` |

`framework.file.upload.extra.public-bucket-name` 在本实现中未被读取。

## 实现细节与注意事项

- **客户端构建**：构造函数使用 `AwsBasicCredentials` + `StaticCredentialsProvider` 创建客户端，不启用默认凭证链；`S3Client` 与 `S3Presigner` 均设置 `endpointOverride` 与 path-style 访问，`S3Client` 关闭 `chunkedEncodingEnabled`。
- **上传**：先把输入流复制到本地临时文件（`File.createTempFile("upload-", ".tmp")`），再通过 `RequestBody.fromInputStream` 携带确定长度上传，`finally` 中删除临时文件；因此需要本地临时目录可写并具备足够空间。IO 异常包装为携带 `error.file.upload-failed-detail` 与 `FileErrorCode.FILE_UPLOAD_FAILED` 的 `ServiceException`，可由 i18n 消息源按请求语言解析。
- **复制**：覆盖了默认实现，使用 `CopyObjectRequest` 在同一 `bucketName` 内从 `oldKey` 复制到 `buildKey(fileName, false)` 生成的新永久 key，返回新 key；不提供跨 bucket 复制。
- **重命名**：先复制到 `buildKey(newFileName, false)` 生成的新 key，再删除旧对象；由于方法返回 `void`，调用方无法直接获得新 key。
- **删除**：`deleteFile` 调用 `deleteObject`；`deleteFiles` 覆盖为 `deleteObjects` 批量删除。
- **下载**：返回 `s3Client.getObject` 得到的 `InputStream`，调用方负责关闭；除上传 IO 异常外，S3 SDK 抛出的运行时异常会直接向外传播。
- **预签名 URL**：下载使用 `presignGetObject`，上传使用 `presignPutObject`，由 `S3Presigner` 在本地生成，不发起网络请求；有效时长由调用方传入的 `Duration` 决定。
- **临时文件**：仍遵循 `tmp/` key 前缀，模块不提供过期清理。

## 相关文档

- [项目根 README](../../README.md)
- [父模块 omega-file-spring-boot-starter](../README.md)
- [核心模块 omega-file-core-spring-boot-starter](../omega-file-core-spring-boot-starter/README.md)
- [本地存储实现](../omega-file-local-spring-boot-starter/README.md)
- [阿里云 OSS 存储实现](../omega-file-aliyun-spring-boot-starter/README.md)
- [SFTP 存储实现](../omega-file-sftp-spring-boot-starter/README.md)
