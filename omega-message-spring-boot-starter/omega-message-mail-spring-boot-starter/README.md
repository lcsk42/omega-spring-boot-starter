# omega-message-mail-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Spring Mail 的邮件自动配置与 `MailUtil` 静态发送工具，支持文本、HTML、抄送、密送与附件。

## 简介

`omega-message-mail-spring-boot-starter` 基于 `spring-boot-starter-mail` 封装邮件发送能力：

- 当配置了 `framework.message.mail.host` 时，自动装配 `JavaMailSenderImpl`；
- 通过 `MailUtil` 提供静态方法发送纯文本邮件、HTML 邮件，支持多收件人、抄送、密送和附件。

本模块的自动配置类 `MailAutoConfiguration` 已注册在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中，只要在类路径上并满足 `host` 配置条件即自动生效，无需手动启用。

## 功能特性

- 按 `framework.message.mail.*` 属性自动创建 `JavaMailSenderImpl`，包含默认 YAML（`default-messaging-mail.yml`）。
- 强制开启 SMTP 认证（`mail.smtp.auth=true`），并根据 `ssl-enabled` 设置 SSL 或关闭 SSL/STARTTLS。
- 启动时校验 `host`、`port`、`username`、`password` 不为空，配置缺失时快速失败。
- `MailUtil` 支持文本/HTML 内容、收件人/抄送/密送、文件附件，以及逗号或分号分隔的收件人字符串。
- 发件人优先取 `mail.from` 属性，未配置时回退到 `username`。

## 环境要求

- Java 21
- Maven 3.x
- Spring Boot 3.3.x（由 `omega-dependencies` 统一管理，当前构建版本为 3.3.13）
- 可用的 SMTP 邮件服务器

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-message-mail-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

该依赖会传递引入 `omega-common-spring-boot-starter` 与 `org.springframework.boot:spring-boot-starter-mail`。

## 快速开始

### 1. 自动配置说明

- 自动配置类：`com.lcsk42.frameworks.starter.message.mail.config.MailAutoConfiguration`。
- 生效条件：`framework.message.mail.host` 属性存在；模块没有 `enabled` 开关。未配置 `host` 时不会注册 `JavaMailSenderImpl` Bean。
- 创建 `JavaMailSenderImpl`（Bean 名称 `mailSender`）时要求 `host`、`username`、`password` 非空且 `port` 非空，否则抛出 `IllegalArgumentException`，应用启动失败。
- 模块自带默认配置文件 `classpath:default-messaging-mail.yml`：`protocol=smtp`、`port=25`、`ssl-enabled=true`、`default-encoding=UTF-8`，用户配置可覆盖这些默认值。

### 2. 配置 application.yml

```yaml
framework:
  message:
    mail:
      protocol: smtp
      host: smtp.example.com
      port: 465
      username: noreply@example.com
      password: your-smtp-authorization-code
      from: noreply@example.com
      ssl-enabled: true
      default-encoding: UTF-8
```

### 3. 发送邮件

```java
import com.lcsk42.frameworks.starter.message.mail.util.MailUtil;

MailUtil.sendText("user@example.com", "欢迎邮件", "这是一封纯文本邮件");
MailUtil.sendHtml("user@example.com", "欢迎邮件", "<h1>Hello Omega</h1>");
```

## 使用示例

### 多收件人、抄送、密送与附件

```java
import com.lcsk42.frameworks.starter.message.mail.util.MailUtil;

import java.io.File;
import java.util.List;

// 单发：收件人字符串支持逗号或分号分隔
MailUtil.sendText("a@example.com,b@example.com", "系统通知", "服务已恢复");

// HTML 邮件 + 抄送 + 附件
MailUtil.sendHtml(
        List.of("a@example.com", "b@example.com"),
        List.of("manager@example.com"),
        null,
        "月报（含附件）",
        "<p>请查收本月报表。</p>",
        new File("/tmp/report.pdf"));

// 普通发送方法，可显式指定是否为 HTML、密送与附件
MailUtil.send(
        List.of("a@example.com"),
        null,
        List.of("audit@example.com"),
        "审计通知",
        "请查收通知文件。",
        false,
        new File("/tmp/notice.txt"));
```

### MailUtil 常用方法

| 方法 | 说明 |
| --- | --- |
| `sendText(String to, String subject, String content)` | 发送文本邮件给单个地址字符串（支持 `,` 或 `;` 分隔多个地址） |
| `sendText(Collection<String> tos, String subject, String content)` | 发送文本邮件给多个收件人 |
| `sendText(Collection<String> tos, Collection<String> ccs, String subject, String content)` | 文本邮件 + 抄送 |
| `sendText(Collection<String> tos, Collection<String> ccs, Collection<String> bccs, String subject, String content)` | 文本邮件 + 抄送 + 密送 |
| `sendHtml(String to, String subject, String content)` | 发送 HTML 邮件给单个地址字符串 |
| `sendHtml(String to, String subject, String content, File... files)` | HTML 邮件 + 附件 |
| `sendHtml(Collection<String> tos, String subject, String content, File... files)` | HTML 邮件给多个收件人 + 附件 |
| `sendHtml(Collection<String> tos, Collection<String> ccs, String subject, String content, File... files)` | HTML 邮件 + 抄送 + 附件 |
| `sendHtml(Collection<String> tos, Collection<String> ccs, Collection<String> bccs, String subject, String content, File... files)` | HTML 邮件 + 抄送 + 密送 + 附件 |
| `send(Collection<String> tos, Collection<String> ccs, Collection<String> bccs, String subject, String content, boolean html, File... files)` | 通用发送方法，可指定 HTML 标记与全部收件人、附件 |

发送细节：

- 收件人集合不能为空，否则抛出 `IllegalArgumentException`（提示“请至少指定一名收件人”）。
- 所有发送方法均声明抛出 `jakarta.mail.MessagingException`。
- 邮件正文使用 `MimeMessageHelper` 以 UTF-8 编码、多部分模式构建；附件以文件名（`file.getName()`）添加到邮件中。
- 收件人字符串为空白时返回空列表；包含逗号时按逗号拆分，否则包含分号时按分号拆分；单个地址会去除首尾空白。
- 发件人取自 `mail.from` 属性，未配置时使用 `username`。

## 配置项

前缀：`framework.message.mail`

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.message.mail.protocol` | `String` | `smtp` | 邮件协议 |
| `framework.message.mail.host` | `String` | 无 | 邮件服务器地址；必须配置且非空，同时作为自动配置的生效条件 |
| `framework.message.mail.port` | `Integer` | `25` | 邮件服务器端口，不能为空 |
| `framework.message.mail.username` | `String` | 无 | 用户名，必须非空 |
| `framework.message.mail.password` | `String` | 无 | 密码/授权码，必须非空 |
| `framework.message.mail.from` | `String` | 无 | 发件人地址；非空时写入 `mail.from`，未配置时发送使用 `username` |
| `framework.message.mail.ssl-enabled` | `Boolean` | `true` | 是否启用 SSL。为 `true` 时设置 `mail.smtp.ssl.enable=true`、`mail.smtp.ssl.protocols=TLSv1.2`、`mail.smtp.ssl.trust=<host>`；为 `false` 时关闭 `mail.smtp.ssl.enable` 与 `mail.smtp.starttls.enable` |
| `framework.message.mail.default-encoding` | `Charset` | `UTF-8` | 默认编码，设置到 `JavaMailSenderImpl#setDefaultEncoding` |
| `framework.message.mail.java-mail-properties` | `Properties` | 空 `Properties` | 附加的 JavaMail 属性，会与 `mail.from`、`mail.smtp.auth`、SSL 相关属性一并设置到发送器 |

补充说明：自动配置始终写入 `mail.smtp.auth=true`；若 `from` 非空还会写入 `mail.from`。

## 扩展与自定义

- `MailAutoConfiguration` 在满足 `host` 条件时无条件声明 `JavaMailSenderImpl`，并未使用 `@ConditionalOnMissingBean`。如需完全自定义发送器，请不要配置 `framework.message.mail.host` 以跳过自动配置，再自行声明 `JavaMailSenderImpl` Bean；`MailUtil` 会通过 `ApplicationContextHolder` 按类型查找该 Bean。
- `MailUtil` 的发送器在首次调用时从 Spring 容器懒加载，因此请在应用启动完成后再调用；也可以直接注入 `JavaMailSenderImpl` 自行使用 `MimeMessageHelper` 实现更复杂的邮件内容。
- 如 SMTP 服务器需要额外的 JavaMail 参数（如超时、代理等），可通过 `framework.message.mail.java-mail-properties` 提供。

## 相关文档

- [项目根 README](../../README.md)
- [消息模块聚合文档](../README.md)
- [WebSocket 消息模块](../omega-message-websocket-spring-boot-starter/README.md)
