# omega-file-core-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 文件模块核心，提供统一的 `FileService` 契约、文件上传配置属性与基于 SPI 的自动装配能力。

## 简介

`omega-file-core-spring-boot-starter` 定义了文件存储的统一抽象 `FileService`，以及所有存储实现共用的配置属性 `FileUploadProperties`、存储类型枚举 `FileUploadType` 和自动配置类 `FileAutoConfiguration`。

本模块自身不附带任何存储实现（`META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 为空文件），需要搭配以下任一实现模块使用，或自行提供 `FileService` 实现：

- `omega-file-local-spring-boot-starter`（`LOCAL`）
- `omega-file-aws-spring-boot-starter`（`AWS_S3`）
- `omega-file-aliyun-spring-boot-starter`（`ALIYUN_OSS`）
- `omega-file-sftp-spring-boot-starter`（`SFTP`）

## 功能特性

- 统一 `FileService` 接口，覆盖上传、临时上传、下载、删除、批量删除、重命名、复制与预签名 URL。
- 默认方法内置基于日期的路径与带时间戳、UUID 的文件名生成规则，以及默认桶重载、拷贝与批量删除实现。
- `framework.file.upload` 配置前缀，统一管理实现类型、endpoint、bucket、region 与访问密钥。
- 基于 `ServiceLoader` 的 SPI 自动发现：唯一实现自动装配，多实现按 `file-upload-type` 选择。
- 自动配置已登记到 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`，无需手动启用。
- 支持通过自定义 `FileService` Bean 覆盖默认装配结果。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- 依赖 `omega-common-spring-boot-starter`、`omega-i18n-spring-boot-starter` 与 `commons-io`（由本模块传递引入）

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- 搭配至少一个存储实现，例如本地存储 -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-local-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

引入核心模块与一个实现模块后，`FileAutoConfiguration` 会自动生效并注册 `FileService` Bean，无需添加 `@EnableConfigurationProperties` 或其他注解。在 `application.yml` 中配置基础属性：

```yaml
framework:
  file:
    upload:
      # 仅在类路径存在多个实现时需要配置
      file-upload-type: LOCAL
      # 默认 bucket 或目录
      bucket-name: /data/upload
```

随后直接注入 `FileService`：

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
        // 上传到默认 bucket，生成永久文件 key
        return fileService.uploadFile(in, fileName);
    }
}
```

## 使用示例

以下示例仅依赖 `FileService` 接口；除预签名 URL 仅部分实现支持外，其余操作对所有内置实现通用：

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
        // 1. 永久上传到默认 bucket（上传实现可能关闭传入的流）
        String key = fileService.uploadFile(permanentIn, "report.pdf");

        // 2. 临时上传：key 以 tmp/ 开头
        String tmpKey = fileService.uploadTemporaryFile(temporaryIn, "preview.png");

        // 3. 下载（调用方负责关闭流）
        try (InputStream downloaded = fileService.downloadFile(key)) {
            downloaded.readAllBytes();
        }

        // 4. 复制到指定 bucket（默认实现为下载后上传，始终生成永久 key）
        String copyKey = fileService.copyFile(key, "report-copy.pdf", bucketName);

        // 5. 重命名（返回值为 void，新 key 由实现内部生成，调用方无法直接获取）
        fileService.renameFile(copyKey, "renamed.pdf");

        // 6. 批量删除：默认实现为逐个调用 deleteFile
        fileService.deleteFiles(List.of(tmpKey));

        // 7. 预签名 URL：仅部分实现支持，不支持时抛出 UnsupportedOperationException
        URL url = fileService.generatePreSignedDownloadUrl(key, bucketName, Duration.ofMinutes(10));
    }
}
```

### 键名生成规则

`FileService` 的默认方法定义了统一的存储 key 格式：

- 日期目录：`generateDateBasedDirectory()` 返回 `yyyyMMdd`。
- 文件名前缀：`generateFileNamePrefix()` 返回 `yyyyMMddHHmmssSSS_{32位无横线UUID}_`。
- 完整 key：`buildKey(fileName, temporary)` 返回
  - 临时文件：`tmp/{yyyyMMdd}/{前缀}{fileName}`
  - 永久文件：`{yyyyMMdd}/{前缀}{fileName}`

`fileName` 为空白时会抛出 `IllegalArgumentException`。临时文件仅通过 `tmp/` 前缀区分，模块本身不提供过期时间或自动清理机制，需要业务侧自行清理。

### 核心接口方法

| 方法 | 说明 |
| --- | --- |
| `FileService of(FileUploadProperties properties)` | 根据配置创建或配置当前实现 |
| `FileUploadType getFileUploadType()` | 返回实现对应的存储类型 |
| `FileUploadProperties getUploadProperties()` | 返回当前配置属性 |
| `String generateDateBasedDirectory()` | 默认方法，生成 `yyyyMMdd` 日期目录 |
| `String generateFileNamePrefix()` | 默认方法，生成时间戳 + UUID 前缀 |
| `String buildKey(String fileName, boolean temporary)` | 默认方法，按规则生成完整 key |
| `String uploadFile(InputStream in, String fileName)` | 默认方法，上传到默认 bucket，永久文件 |
| `String uploadFile(InputStream in, String fileName, String bucketName)` | 默认方法，上传到指定 bucket，永久文件 |
| `String uploadTemporaryFile(InputStream in, String fileName)` | 默认方法，上传到默认 bucket，临时文件 |
| `String uploadTemporaryFile(InputStream in, String fileName, String bucketName)` | 默认方法，上传到指定 bucket，临时文件 |
| `String uploadFile(InputStream in, String fileName, String bucketName, boolean temporary)` | 抽象方法，各实现必须提供 |
| `String copyFile(String oldKey, String fileName, String bucketName)` | 默认方法，下载后重新上传为永久文件，无默认 bucket 重载 |
| `void deleteFile(String key)` | 默认方法，从默认 bucket 删除 |
| `void deleteFile(String key, String bucketName)` | 抽象方法，从指定 bucket 删除 |
| `void deleteFiles(List<String> keys)` | 默认方法，从默认 bucket 批量删除 |
| `void deleteFiles(List<String> keys, String bucketName)` | 默认方法，逐个调用 `deleteFile` |
| `void renameFile(String oldKey, String newFileName)` | 默认方法，重命名默认 bucket 中的文件 |
| `void renameFile(String oldKey, String newFileName, String bucketName)` | 抽象方法，重命名指定 bucket 中的文件 |
| `InputStream downloadFile(String key)` | 默认方法，从默认 bucket 下载 |
| `InputStream downloadFile(String key, String bucketName)` | 抽象方法，从指定 bucket 下载 |
| `URL generatePreSignedDownloadUrl(String key, String bucketName, Duration duration)` | 默认抛出 `UnsupportedOperationException`，由实现覆盖 |
| `URL generatePreSignedUploadUrl(String key, String bucketName, Duration duration)` | 默认抛出 `UnsupportedOperationException`，由实现覆盖 |

所有带“默认 bucket”含义的重载都使用 `getUploadProperties().getBucketName()`。`copyFile` 的默认实现通过 `downloadFile` 读取源文件，使用 try-with-resources 关闭下载流，并将 `IOException` 包装为携带 `error.file.copy-failed-detail` 消息 Key 与 `FileErrorCode.FILE_COPY_FAILED` 的 `ServiceException`。

### 国际化（i18n）

本模块内置文件域消息包：

```text
i18n/omega/file/messages.properties
i18n/omega/file/messages_zh_CN.properties
```

提供 `error.file.upload-failed-detail`、`error.file.not-found-detail`、`error.file.copy-failed-detail` 等消息 Key。异常携带 `messageKey` 与 `messageArgs`，配合 `omega-i18n-spring-boot-starter` 与 Web/Gateway 异常处理器按请求 `Accept-Language` 解析；未启用 i18n 时异常处理器返回 messageKey。

## 配置项

`FileUploadProperties` 绑定前缀 `framework.file.upload`（常量 `FileUploadProperties.PREFIX`），使用 Spring Boot 宽松绑定，YAML 中使用 kebab-case。所有字段默认值均为 `null`，本模块不提供 `default-*.yml`。

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.file.upload.file-upload-type` | `FileUploadType` | 无 | 多实现时用于选择实现，可选值 `LOCAL`、`AWS_S3`、`ALIYUN_OSS`、`SFTP`；仅有一个实现时该配置被忽略 |
| `framework.file.upload.endpoint` | `String` | 无 | 云存储服务终端 URL 或 SFTP 主机地址 |
| `framework.file.upload.bucket-name` | `String` | 无 | 默认 bucket/容器名称；本地实现中作为根目录，SFTP 中作为远端基础目录 |
| `framework.file.upload.region` | `String` | 无 | 云存储区域标识，AWS S3 与阿里云 OSS 需要 |
| `framework.file.upload.access-key-id` | `String` | 无 | 访问密钥 ID；SFTP 中作为用户名 |
| `framework.file.upload.access-key-secret` | `String` | 无 | 访问密钥 Secret；SFTP 中作为密码 |
| `framework.file.upload.extra.public-bucket-name` | `String` | 无 | 预留的公共 bucket 名称，内置实现当前均未读取 |

## 自动配置与 SPI 机制

`FileAutoConfiguration` 通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 注册，并使用 `@EnableConfigurationProperties({FileUploadProperties.class})` 绑定配置。其 `fileService()` Bean 标注了 `@ConditionalOnMissingBean`，选择逻辑如下：

1. 使用 `ServiceLoader.load(FileService.class)` 读取所有 `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 中登记的实现并实例化（要求实现类有无参构造方法）。
2. 实现列表为空：抛出 `IllegalArgumentException("No FileService implementation available")`。
3. 仅有一个实现：直接返回 `impl.of(properties)`，不校验 `file-upload-type`。
4. 存在多个实现：要求 `file-upload-type` 非空（为空时 `Objects.requireNonNull` 抛出 `NullPointerException`），过滤 `getFileUploadType()` 匹配的实现并调用 `of(properties)`；无匹配时抛出 `IllegalArgumentException`。
5. 加载过程中出现 `ServiceConfigurationError` 时包装为 `IllegalStateException("Failed to load FileService implementations")`。

自动配置初始化完成时以 DEBUG 级别输出日志：`[Omega] - Auto Configuration 'File' completed initialization.`

## 扩展与自定义

自定义存储实现有以下两种方式：

1. **SPI 注册**（适用于与内置实现共存的场景）：实现 `FileService`，提供公开无参构造方法并在 `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 中写入全限定类名。`of(FileUploadProperties)` 返回配置好的实例，`getFileUploadType()` 返回 `FileUploadType` 中已有的枚举值之一，并在 `application.yml` 配置对应的 `framework.file.upload.file-upload-type`。
2. **声明 Bean 覆盖**：在 Spring 配置中自行声明 `FileService` Bean，由于自动配置 Bean 带有 `@ConditionalOnMissingBean`，将直接使用自定义 Bean，完全绕过 SPI 选择。

## 相关文档

- [项目根 README](../../README.md)
- [父模块 omega-file-spring-boot-starter](../README.md)
- [本地存储实现](../omega-file-local-spring-boot-starter/README.md)
- [AWS S3 存储实现](../omega-file-aws-spring-boot-starter/README.md)
- [阿里云 OSS 存储实现](../omega-file-aliyun-spring-boot-starter/README.md)
- [SFTP 存储实现](../omega-file-sftp-spring-boot-starter/README.md)
