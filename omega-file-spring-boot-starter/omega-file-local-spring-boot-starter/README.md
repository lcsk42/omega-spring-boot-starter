# omega-file-local-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 文件模块的本地文件系统存储实现，将文件读写到 `bucket-name` 指定的本地目录。

## 简介

`omega-file-local-spring-boot-starter` 提供 `LocalFileService`，是 `FileService` 的本地文件系统实现，存储类型为 `FileUploadType.LOCAL`。它通过 SPI 文件 `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 自动注册，与核心模块中的 `FileAutoConfiguration` 配合完成自动装配。

在该实现中，`bucketName` 表示本地根目录：上传、下载、删除、重命名等操作都会在 `bucketName` 对应目录下解析存储 key。若 `bucketName` 为空，则直接以 key 作为相对路径（相对于 JVM 当前工作目录）。

## 功能特性

- 基于本地文件系统的上传、下载、删除、重命名与复制。
- 上传时自动创建多级父目录；目录不存在时通过 `mkdirs` 创建，失败抛出 `ServiceException`。
- 文件 key 采用统一的 `[tmp/]yyyyMMdd/yyyyMMddHHmmssSSS_{32位UUID}_{fileName}` 规则。
- `bucketName` 为空时回退为相对当前工作目录；key 已包含 `bucketName/` 前缀时不会重复拼接目录。
- 自动注册为 `FileService` Bean，无需手动启用自动配置。
- 不支持预签名 URL，调用相关方法会抛出 `UnsupportedOperationException`。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- 需要 `omega-file-core-spring-boot-starter` 与 `omega-i18n-spring-boot-starter`（由本模块传递引入）
- 目标目录需具备读写权限，且所在磁盘空间满足业务需求

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-local-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

本模块通过核心模块的 `FileAutoConfiguration` 自动装配，无需额外注解。若类路径中只有本实现，配置根目录即可：

```yaml
framework:
  file:
    upload:
      bucket-name: /data/omega/upload
```

若同时引入了其他存储实现，需要显式指定类型：

```yaml
framework:
  file:
    upload:
      file-upload-type: LOCAL
      bucket-name: /data/omega/upload
```

## 使用示例

通过注入的 `FileService` 使用（推荐）：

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
            // 实际写入 {bucket-name}/{yyyyMMdd}/{前缀}{原文件名}
            return fileService.uploadFile(in, file.getOriginalFilename());
        }
    }

    public String uploadTemporary(MultipartFile file) throws IOException {
        try (InputStream in = file.getInputStream()) {
            // 实际写入 {bucket-name}/tmp/{yyyyMMdd}/{前缀}{原文件名}
            return fileService.uploadTemporaryFile(in, file.getOriginalFilename());
        }
    }
}
```

在非 Spring 环境中也可以直接实例化：

```java
import com.lcsk42.frameworks.starter.file.core.config.FileUploadProperties;
import com.lcsk42.frameworks.starter.file.core.service.FileService;
import com.lcsk42.frameworks.starter.file.local.service.LocalFileService;

public class ManualLocalExample {

    public FileService create() {
        FileUploadProperties properties = new FileUploadProperties();
        properties.setBucketName("/data/omega/upload");
        // 无参构造 + of(properties)，与 SPI 装配方式一致
        return new LocalFileService().of(properties);
        // 也可以直接使用 new LocalFileService(properties)
    }
}
```

## 配置项

本实现复用 `FileUploadProperties`，前缀 `framework.file.upload`。除下列属性外，其余属性（`endpoint`、`region`、`access-key-id`、`access-key-secret` 等）不会被 `LocalFileService` 读取。

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.file.upload.bucket-name` | `String` | 无 | 本地存储根目录；为空时以 key 作为相对路径（相对 JVM 工作目录） |
| `framework.file.upload.file-upload-type` | `FileUploadType` | 无 | 仅在存在多个 `FileService` 实现时需要，值为 `LOCAL` |

使用默认 bucket 的重载方法（如 `uploadFile(in, name)`、`deleteFile(key)`、`downloadFile(key)`）均以 `framework.file.upload.bucket-name` 作为 bucket。也可以在各方法中显式传入其他目录作为 `bucketName`。

## 实现细节与注意事项

- **路径解析**：`resolveFile` 会把 `bucketName` 和 key 中的反斜杠转为 `/`，并去掉 `bucketName` 末尾多余斜杠。若 key 本身等于 `bucketName` 或以 `bucketName/` 开头，则直接按 key 使用，否则使用 `new File(bucketName, key)` 拼接。
- **上传**：输入流会被 `try-with-resources` 关闭；上传失败（如 IO 异常）抛出携带 `error.file.upload-failed-detail` 与 `FileErrorCode.FILE_UPLOAD_FAILED` 的 `ServiceException`。
- **下载**：文件不存在时抛出携带 `error.file.not-found-detail` 与 `FileErrorCode.FILE_NOT_FOUND` 的 `ServiceException`；返回的 `FileInputStream` 由调用方负责关闭。
- **删除**：文件不存在时静默返回；存在但删除失败时抛出携带 `error.file.delete-failed-detail` 与 `FileErrorCode.FILE_DELETE_FAILED` 的 `ServiceException`。
- **重命名**：使用 `buildKey(newFileName, false)` 生成新的永久 key（位于当前日期目录下），旧文件不存在时静默返回，底层 `renameTo` 失败时抛出携带 `error.file.rename-failed-detail` 的 `ServiceException`。由于方法返回 `void`，调用方无法直接获得新 key。
- **国际化**：错误消息来自 `omega-file-core-spring-boot-starter` 的 `i18n/omega/file/messages*.properties`，由 `omega-i18n-spring-boot-starter` 按请求 Locale 解析。
- **复制**：沿用 `FileService` 默认实现，即下载旧文件后重新上传为永久文件；批量删除默认逐个调用 `deleteFile`。
- **临时文件**：仅写入 `tmp/` 子目录，不提供过期清理机制。
- **预签名 URL**：未覆盖相关方法，调用 `generatePreSignedDownloadUrl` 或 `generatePreSignedUploadUrl` 会抛出 `UnsupportedOperationException`。
- **多实例部署**：本地存储依赖本机磁盘，若应用多实例部署，需要共享存储卷或改用对象存储实现。

## 相关文档

- [项目根 README](../../README.md)
- [父模块 omega-file-spring-boot-starter](../README.md)
- [核心模块 omega-file-core-spring-boot-starter](../omega-file-core-spring-boot-starter/README.md)
- [AWS S3 存储实现](../omega-file-aws-spring-boot-starter/README.md)
- [阿里云 OSS 存储实现](../omega-file-aliyun-spring-boot-starter/README.md)
- [SFTP 存储实现](../omega-file-sftp-spring-boot-starter/README.md)
