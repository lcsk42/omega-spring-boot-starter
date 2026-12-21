# omega-message-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 消息模块聚合模块，统一管理邮件与 WebSocket 消息能力子模块。

## 简介

`omega-message-spring-boot-starter` 是 Omega Starter 体系中的消息模块聚合模块，打包方式为 `pom`，本身不包含 Java 代码或自动配置，仅用于聚合消息通知相关子模块，并作为它们的父模块共享基础依赖（父模块声明了对 `omega-core-spring-boot-starter` 的依赖，子模块会继承）。

业务项目应按实际场景直接引入具体的子模块，而不是将本聚合模块作为依赖引入。

## 模块组成

| 模块 | 打包方式 | 说明 |
| --- | --- | --- |
| [omega-message-mail-spring-boot-starter](./omega-message-mail-spring-boot-starter/README.md) | jar | 邮件发送自动配置（`JavaMailSenderImpl`）与静态工具 `MailUtil` |
| [omega-message-websocket-spring-boot-starter](./omega-message-websocket-spring-boot-starter/README.md) | jar | WebSocket 端点自动配置、会话管理、握手拦截器与发送工具 `WebSocketUtil` |

## 环境要求

- Java 21
- Maven 3.x
- Spring Boot 3.3.x（由 `omega-dependencies` 统一管理，当前构建版本为 3.3.13）
- 邮件子模块：可用的 SMTP 邮件服务器
- WebSocket 子模块：Servlet Web 应用环境（依赖 `spring-boot-starter-websocket`）

## 引入依赖

由于本模块的 `packaging` 为 `pom`，不能直接作为 jar 依赖引入。请按需引入具体子模块：

```xml
<!-- 邮件发送 -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-message-mail-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- WebSocket -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-message-websocket-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如需统一管理 Omega 模块版本，也可以先导入 `omega-bom-spring-boot-starter`（版本同为 `1.0.0`）。

## 快速开始

- **邮件**：引入 `omega-message-mail-spring-boot-starter` 后，配置 `framework.message.mail.host` 及用户名、密码等属性即可自动装配 `JavaMailSenderImpl`，随后通过 `MailUtil` 发送文本、HTML 与带附件的邮件。详见 [邮件子模块文档](./omega-message-mail-spring-boot-starter/README.md)。
- **WebSocket**：引入 `omega-message-websocket-spring-boot-starter` 后会自动注册 `/websocket` 端点；必须提供一个 `WebSocketClientService` Bean 用于握手时识别客户端 ID，之后可通过 `WebSocketUtil` 向指定客户端或全部客户端发送消息。详见 [WebSocket 子模块文档](./omega-message-websocket-spring-boot-starter/README.md)。

## 相关文档

- [项目根 README](../README.md)
- [邮件消息模块](./omega-message-mail-spring-boot-starter/README.md)
- [WebSocket 消息模块](./omega-message-websocket-spring-boot-starter/README.md)
