# omega-file-aliyun-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 文件模块的阿里云 OSS 存储实现，使用 V4 签名，支持服务端拷贝、批量删除与预签名 URL。

## 简介

`omega-file-aliyun-spring-boot-starter` 提供 `AliyunOssFileService`，基于阿里云 SDK `aliyun-sdk-oss` 实现 `FileService`，存储类型为 `FileUploadType.ALIYUN_OSS`。客户端使用 `endpoint`、`region` 与静态 `access-key-id` / `access-key-secret` 构建，并显式启用 V4 签名版本。

实现通过 `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 注册为 SPI 实现，由核心模块的 `FileAutoConfiguration` 自动装配。

## 功能特性

- 文件上传、下载、单个删除与批量删除。
- 服务端 `copyObject` 复制（同一 bucket）。
- 重命名为“服务端复制到新 key + 删除旧对象”。
- 支持预签名下载 URL 与预签名 PUT 上传 URL。
- 启用 OSS V4 签名；构造时强制校验 `region` 非空。
- 自动注册为 `FileService` Bean，无需手动启用自动配置。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- 需要 `omega-file-core-spring-boot-starter`（由本模块传递引入）
- 传递引入 `com.aliyun.oss:aliyun-sdk-oss`
- 可访问的阿里云 OSS endpoint、region、bucket 与有效的 AccessKey

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-aliyun-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

本模块通过核心模块的 `FileAutoConfiguration` 自动装配，无需额外注解。在 `application.yml` 中配置 OSS 参数：

```yaml
framework:
  file:
    upload:
      # 存在多个实现时必须配置；唯一实现时可省略
      file-upload-type: ALIYUN_OSS
      endpoint: https://oss-cn-hangzhou.aliyuncs.com
      region: cn-hangzhou
      bucket-name: omega-files
      access-key-id: your-access-key-id
      access-key-secret: your-access-key-secret
```

`region` 为必填项：为空或空白字符串时，`AliyunOssFileService` 构造阶段会抛出 `IllegalArgumentException("Alibaba Cloud OSS region must not be blank")`。`endpoint`、`access-key-id`、`access-key-secret` 用于构建 OSS 客户端，`bucket-name` 供默认 bucket 重载使用。

## 使用示例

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
        // 上传到 framework.file.upload.bucket-name 指定的默认 bucket
        return fileService.uploadFile(in, fileName);
    }

    public String copy(String oldKey, String fileName, String bucketName) {
        // OSS 服务端拷贝，返回新的永久 key
        return fileService.copyFile(oldKey, fileName, bucketName);
    }

    public URL downloadUrl(String key, String bucketName) {
        // 生成 15 分钟内有效的预签名下载 URL
        return fileService.generatePreSignedDownloadUrl(key, bucketName, Duration.ofMinutes(15));
    }

    public URL uploadUrl(String key, String bucketName) {
        // 生成 15 分钟内有效的预签名 PUT 上传 URL
        return fileService.generatePreSignedUploadUrl(key, bucketName, Duration.ofMinutes(15));
    }
}
```

非 Spring 环境可直接构造：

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

## 配置项

本实现复用 `FileUploadProperties`，前缀 `framework.file.upload`。

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.file.upload.endpoint` | `String` | 无 | OSS 服务 endpoint，如 `https://oss-cn-hangzhou.aliyuncs.com` |
| `framework.file.upload.region` | `String` | 无 | OSS 区域，如 `cn-hangzhou`；**必填**，空白时构造失败 |
| `framework.file.upload.access-key-id` | `String` | 无 | 访问密钥 ID |
| `framework.file.upload.access-key-secret` | `String` | 无 | 访问密钥 Secret |
| `framework.file.upload.bucket-name` | `String` | 无 | 默认 bucket 名称 |
| `framework.file.upload.file-upload-type` | `FileUploadType` | 无 | 仅多实现时需要，值为 `ALIYUN_OSS` |

`framework.file.upload.extra.public-bucket-name` 在本实现中未被读取。

## 实现细节与注意事项

- **客户端构建**：构造函数校验 `region` 非空后，使用 `OSSClientBuilder.create()` 设置 `endpoint`、`region`、`CredentialsProviderFactory.newDefaultCredentialProvider(accessKeyId, accessKeySecret)`，并通过 `ClientBuilderConfiguration` 设置 `SignVersion.V4`。
- **上传**：调用 `ossClient.putObject(bucketName, key, inputStream)`，key 使用通用规则生成；`bucketName` 直接作为目标 bucket。
- **复制**：覆盖默认实现，调用同 bucket 的 `copyObject(bucketName, oldKey, bucketName, key)`，目标 key 由 `buildKey(fileName, false)` 生成永久 key，返回新 key；不提供跨 bucket 复制。
- **重命名**：先 `copyObject` 到 `buildKey(newFileName, false)` 生成的新 key，再删除旧对象；方法返回 `void`，调用方无法直接获得新 key。
- **删除**：`deleteFile` 调用 `deleteObject`；`deleteFiles` 覆盖为基于 `DeleteObjectsRequest.withKeys(keys)` 的批量删除。
- **下载**：返回 `ossClient.getObject(bucketName, key).getObjectContent()`，调用方负责关闭流。
- **预签名 URL**：下载使用 `generatePresignedUrl(bucket, key, expiration)`；上传构造 `GeneratePresignedUrlRequest(bucket, key, HttpMethod.PUT)` 并设置过期时间。过期时间基于 `LocalDateTime.now().plus(duration)` 并转换为 `ZoneId.systemDefault()` 对应的 `Date`。
- **异常处理**：除构造参数校验外，实现未额外包装 SDK 异常，OSS SDK 抛出的运行时异常会直接向外传播。
- **国际化**：使用本实现相关的 `FileErrorCode` 与 `omega-file-core` 提供的 `i18n/omega/file/messages*.properties` 消息包，异常可在 Web/Gateway 响应边界按请求 Locale 本地化。
- **临时文件**：仍遵循 `tmp/` key 前缀，模块不提供过期清理。

## 相关文档

- [项目根 README](../../README.md)
- [父模块 omega-file-spring-boot-starter](../README.md)
- [核心模块 omega-file-core-spring-boot-starter](../omega-file-core-spring-boot-starter/README.md)
- [本地存储实现](../omega-file-local-spring-boot-starter/README.md)
- [AWS S3 存储实现](../omega-file-aws-spring-boot-starter/README.md)
- [SFTP 存储实现](../omega-file-sftp-spring-boot-starter/README.md)
