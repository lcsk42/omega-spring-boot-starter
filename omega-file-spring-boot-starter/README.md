# omega-file-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 文件模块聚合工程，统一组织文件存储核心契约与本地、AWS S3、阿里云 OSS、SFTP 四种存储实现。

## 简介

`omega-file-spring-boot-starter` 是 `omega-file` 模块的 Maven 聚合工程（`packaging=pom`），本身不包含业务代码，也不声明子模块依赖，仅负责统一构建与管理下列子模块。实际使用时请直接引入核心模块与至少一个存储实现模块。

核心模块通过 `FileService` 接口屏蔽底层存储差异，并在 Spring Boot 自动配置中使用 Java `ServiceLoader`（SPI）机制自动发现类路径上的存储实现，按“唯一实现自动选中、多个实现按配置选择”的规则装配 `FileService` Bean。

文件域错误消息由 `omega-file-core-spring-boot-starter` 提供 `i18n/omega/file/messages.properties` 与 `messages_zh_CN.properties` 消息包；各存储实现通过 `ServiceException.of(messageKey, args, FileErrorCode)` 抛出可国际化异常，配合 `omega-i18n-spring-boot-starter` 与 Web/Gateway 全局异常处理器按请求语言返回。

## 模块组成

| 模块 | 说明 |
| --- | --- |
| [omega-file-core-spring-boot-starter](omega-file-core-spring-boot-starter/README.md) | 核心模块：`FileService` 接口、`FileUploadProperties` 配置属性、`FileUploadType` 枚举与自动配置 |
| [omega-file-local-spring-boot-starter](omega-file-local-spring-boot-starter/README.md) | 本地文件系统存储实现 `LocalFileService` |
| [omega-file-aws-spring-boot-starter](omega-file-aws-spring-boot-starter/README.md) | AWS S3 存储实现 `AwsS3FileService`（支持预签名 URL） |
| [omega-file-aliyun-spring-boot-starter](omega-file-aliyun-spring-boot-starter/README.md) | 阿里云 OSS 存储实现 `AliyunOssFileService`（支持预签名 URL） |
| [omega-file-sftp-spring-boot-starter](omega-file-sftp-spring-boot-starter/README.md) | SFTP 存储实现 `SftpFileService` |

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- Maven 多模块构建

## 引入依赖

聚合工程自身的 Maven 坐标为 `com.lcsk42:omega-file-spring-boot-starter:1.0.0`，它只用于聚合构建，**依赖该 POM 不会自动引入任何实现模块**。请在项目中引入核心模块，再按需引入一个或多个实现模块：

```xml
<!-- 核心模块：接口、配置属性与自动配置 -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- 选择一个存储实现，例如本地存储 -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-local-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

各实现模块已传递依赖 `omega-file-core-spring-boot-starter`，但显式声明核心模块可让依赖关系更清晰。所有 `omega-file-*` 构件同样已登记在 `omega-bom-spring-boot-starter` 中，导入 BOM 后可以省略 `<version>`。

## 快速开始

1. 引入核心模块和所需实现模块。
2. 在 `application.yml` 中配置存储参数（属性前缀为 `framework.file.upload`）：

```yaml
framework:
  file:
    upload:
      # 仅当类路径存在多个实现时才需要，唯一实现时会自动选中
      file-upload-type: LOCAL
      bucket-name: /data/upload
```

3. 直接注入 `FileService` 使用，无需手动开启任何自动配置：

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
            // 默认存入 framework.file.upload.bucket-name 指定的默认存储桶
            return fileService.uploadFile(in, file.getOriginalFilename());
        }
    }
}
```

## 配置项

全部配置项定义在 `FileUploadProperties`（前缀 `framework.file.upload`）中，所有字段均无内置默认值；不同实现所需字段不同，详见各实现模块文档与 [核心模块文档](omega-file-core-spring-boot-starter/README.md)。

| 配置项 | 类型 | 说明 |
| --- | --- | --- |
| `framework.file.upload.file-upload-type` | `FileUploadType` | 存在多个实现时用于选择实现的存储类型，可选值：`LOCAL`、`AWS_S3`、`ALIYUN_OSS`、`SFTP` |
| `framework.file.upload.endpoint` | `String` | 存储服务终端地址，云存储与 SFTP 使用 |
| `framework.file.upload.bucket-name` | `String` | 默认 bucket/目录名称 |
| `framework.file.upload.region` | `String` | 区域标识，AWS S3 与阿里云 OSS 使用 |
| `framework.file.upload.access-key-id` | `String` | 访问密钥 ID，云存储与 SFTP 用户名使用 |
| `framework.file.upload.access-key-secret` | `String` | 访问密钥 Secret，云存储与 SFTP 密码使用 |
| `framework.file.upload.extra.public-bucket-name` | `String` | 预留的公共 bucket 名称，内置实现当前未读取该字段 |

## 实现选择与 SPI 机制

核心模块的 `FileAutoConfiguration` 已通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 自动注册，启动时执行如下选择逻辑：

1. 使用 `ServiceLoader.load(FileService.class)` 加载类路径下所有通过 `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 注册的实现。
2. 未发现任何实现时抛出 `IllegalArgumentException("No FileService implementation available")`。
3. 仅发现一个实现时直接调用其 `of(properties)` 返回实例，此时即使配置了 `file-upload-type` 也不会生效。
4. 发现多个实现时，读取 `framework.file.upload.file-upload-type`，选择 `getFileUploadType()` 与之匹配的实现；未配置或没有匹配项会抛出异常。
5. 若应用中自行声明了 `FileService` Bean，由于 `@Bean` 方法带有 `@ConditionalOnMissingBean`，自动配置的 Bean 会被跳过。

因此，日常使用只需引入“核心 + 一个实现”，或“核心 + 多个实现 + `file-upload-type`”。若同时引入多个实现而未配置类型，启动会失败。

## 扩展与自定义

- 自定义存储：实现 `FileService` 接口，提供公开无参构造方法并实现 `FileService of(FileUploadProperties properties)`，在 `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 中登记实现类的全限定名。
- 若类路径只注册自定义实现，会直接被自动选中；若与其他实现共存，需要其在 `getFileUploadType()` 中返回 `FileUploadType` 已定义的枚举值（`LOCAL`、`AWS_S3`、`ALIYUN_OSS`、`SFTP`）之一，并配置对应的 `file-upload-type`。
- 也可以直接声明自己的 `FileService` Bean，覆盖自动配置。
- 公共的键名生成、临时文件路径、默认桶重载、拷贝与批量删除默认逻辑均在 `FileService` 中以默认方法提供，可参考 [核心模块文档](omega-file-core-spring-boot-starter/README.md)。

## 相关文档

- [项目根 README](../README.md)
- [核心模块 omega-file-core-spring-boot-starter](omega-file-core-spring-boot-starter/README.md)
- [本地存储 omega-file-local-spring-boot-starter](omega-file-local-spring-boot-starter/README.md)
- [AWS S3 存储 omega-file-aws-spring-boot-starter](omega-file-aws-spring-boot-starter/README.md)
- [阿里云 OSS 存储 omega-file-aliyun-spring-boot-starter](omega-file-aliyun-spring-boot-starter/README.md)
- [SFTP 存储 omega-file-sftp-spring-boot-starter](omega-file-sftp-spring-boot-starter/README.md)
