# omega-file-sftp-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 文件模块的 SFTP 存储实现，基于 JSch 连接远端服务器并在 `bucket-name` 指定目录下管理文件。

## 简介

`omega-file-sftp-spring-boot-starter` 提供 `SftpFileService`，基于 `com.github.mwiede:jsch` 实现 `FileService`，存储类型为 `FileUploadType.SFTP`。实现复用核心配置属性：`endpoint` 表示 SFTP 服务器地址，`access-key-id` 作为登录用户名，`access-key-secret` 作为登录密码，`bucket-name` 作为远端基础目录。

实现通过 `META-INF/services/com.lcsk42.frameworks.starter.file.core.service.FileService` 注册为 SPI 实现，由核心模块的 `FileAutoConfiguration` 自动装配。

## 功能特性

- 支持 `host` 与 `host:port` 两种 `endpoint` 格式，端口缺省或非数字时回退为 `22`。
- 延迟建立连接：构造阶段仅保存配置，首次文件操作时创建 SFTP 会话与通道；已连接时复用缓存的 `ChannelSftp`，断开后自动重连。
- 上传时逐级检查并创建远端目录（`lstat` / `mkdir` / `cd`）。
- 支持下载、删除、重命名以及继承自接口的复制与批量删除。
- 空白端点会在建连时抛出 `ServiceException`。
- 自动注册为 `FileService` Bean，无需手动启用自动配置。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- 需要 `omega-file-core-spring-boot-starter` 与 `omega-i18n-spring-boot-starter`（由本模块传递引入）
- 传递引入 `com.github.mwiede:jsch`
- 可访问的 SFTP 服务器、有效账号密码以及对目标目录的读写权限

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-file-sftp-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

本模块通过核心模块的 `FileAutoConfiguration` 自动装配，无需额外注解。在 `application.yml` 中配置 SFTP 参数：

```yaml
framework:
  file:
    upload:
      # 存在多个实现时必须配置；唯一实现时可省略
      file-upload-type: SFTP
      endpoint: sftp.example.com:2222
      bucket-name: /data/omega/upload
      access-key-id: sftp-user
      access-key-secret: sftp-password
```

`endpoint` 可写为 `sftp.example.com`（默认端口 22）或 `sftp.example.com:2222`。若端口部分不是数字（例如 `sftp.example.com:invalid`），实现会回退使用端口 `22`。

## 使用示例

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
        // 在 bucket-name 对应的远端目录下创建日期目录并上传
        return fileService.uploadFile(in, fileName);
    }

    public String uploadTemporary(InputStream in, String fileName) {
        // 存储在远端 bucket-name/tmp/{yyyyMMdd}/ 下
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

非 Spring 环境可直接构造：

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

## 配置项

本实现复用 `FileUploadProperties`，前缀 `framework.file.upload`。

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.file.upload.endpoint` | `String` | 无 | SFTP 服务器地址，格式为 `host` 或 `host:port`，端口默认 22；空白时建连抛出 `ServiceException` |
| `framework.file.upload.access-key-id` | `String` | 无 | SFTP 登录用户名 |
| `framework.file.upload.access-key-secret` | `String` | 无 | SFTP 登录密码 |
| `framework.file.upload.bucket-name` | `String` | 无 | 远端基础目录 |
| `framework.file.upload.file-upload-type` | `FileUploadType` | 无 | 仅多实现时需要，值为 `SFTP` |

`framework.file.upload.region` 与 `framework.file.upload.extra.public-bucket-name` 在本实现中未被读取。

## 实现细节与注意事项

- **连接管理**：`getFtpClient()` 在 `channelSftp` 已连接时直接复用，否则使用 `JSch.getSession(username, hostname, port)` 登录，设置密码、`StrictHostKeyChecking=no` 与会话超时 `60_000` 毫秒，再打开 `sftp` 通道。连接失败时断开已创建的通道与会话，抛出携带 `error.file.connection-failed` 与 `FileErrorCode.SFTP_OPERATION_FAILED` 的 `ServiceException`。
- **上传**：生成 key 后按最后一个 `/` 拆出目录与文件名，调用 `createDirectoryAndChangeToIt(bucketName + "/" + 目录)` 逐级检查目录存在性（`lstat`）并按需 `mkdir`、`cd`，最后 `channelSftp.put(inputStream, filename)`。目录遍历按 `/` 分段并跳过空段；失败时抛出携带 `error.file.upload-failed-detail` 的 `ServiceException`。
- **删除**：若 key 不以 `bucketName` 开头，先 `cd(bucketName)`；随后执行 `channelSftp.rm(key)`；失败抛出携带 `error.file.delete-failed-detail` 的 `ServiceException`（文件不存在也会失败）。
- **重命名**：使用 `StringUtils.replace(oldKey, FilenameUtils.getName(oldKey), newFileName)` 将旧路径中的文件名替换为 `newFileName` 得到同目录下的新路径，再执行 `channelSftp.rename(oldKey, newPath)`；不重新生成日期目录和 UUID 前缀，方法返回 `void`。失败抛出携带 `error.file.rename-failed-detail` 的 `ServiceException`。
- **下载**：若 key 不以 `bucketName` 开头，先 `cd(bucketName)`，再返回 `channelSftp.get(key)` 得到的 `InputStream`；失败抛出携带 `error.file.download-failed-detail` 的 `ServiceException`。
- **复制与批量删除**：未覆盖默认实现。`copyFile` 通过下载后重新上传生成永久 key；`deleteFiles` 逐个调用 `deleteFile`。
- **预签名 URL**：未实现，调用 `generatePreSignedDownloadUrl` / `generatePreSignedUploadUrl` 会抛出 `UnsupportedOperationException`。
- **并发与状态**：服务实例内部持有单个可变的 `ChannelSftp` 字段，并在每次操作时复用或重连；在多线程环境下共享同一实例时需注意连接的并发使用问题。
- **主机密钥校验**：连接配置关闭了 `StrictHostKeyChecking`，不会校验服务器主机密钥，请仅在可信网络或测试环境中使用，生产环境建议评估中间人风险。
- **临时文件**：仍遵循 `tmp/` key 前缀，模块不提供过期清理。

## 相关文档

- [项目根 README](../../README.md)
- [父模块 omega-file-spring-boot-starter](../README.md)
- [核心模块 omega-file-core-spring-boot-starter](../omega-file-core-spring-boot-starter/README.md)
- [本地存储实现](../omega-file-local-spring-boot-starter/README.md)
- [AWS S3 存储实现](../omega-file-aws-spring-boot-starter/README.md)
- [阿里云 OSS 存储实现](../omega-file-aliyun-spring-boot-starter/README.md)
