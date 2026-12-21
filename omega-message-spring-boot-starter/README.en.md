# omega-message-spring-boot-starter

[简体中文](README.md) | English

> Aggregate module that groups the Omega mail and WebSocket messaging starters.

## Overview

`omega-message-spring-boot-starter` is the messaging aggregate module in the Omega Starter family. It uses `packaging=pom` and contains no Java code or auto-configuration. It groups the notification-related child modules and acts as their parent, sharing a dependency on `omega-core-spring-boot-starter` that child modules inherit.

Applications should depend directly on the concrete child module they need rather than on this aggregate.

## Modules

| Module | Packaging | Description |
| --- | --- | --- |
| [omega-message-mail-spring-boot-starter](./omega-message-mail-spring-boot-starter/README.en.md) | jar | Mail auto-configuration (`JavaMailSenderImpl`) and static `MailUtil` |
| [omega-message-websocket-spring-boot-starter](./omega-message-websocket-spring-boot-starter/README.en.md) | jar | WebSocket endpoint auto-configuration, session management, handshake interceptor, and `WebSocketUtil` |

## Requirements

- Java 21
- Maven 3.x
- Spring Boot 3.3.x (managed by `omega-dependencies`, currently built against 3.3.13)
- Mail child module: an available SMTP server
- WebSocket child module: a servlet web application (it brings in `spring-boot-starter-websocket`)

## Installation

Because the aggregate module is packaged as `pom`, it cannot be consumed as a jar dependency. Add the concrete child modules you need:

```xml
<!-- Mail -->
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

To manage Omega versions centrally, import `omega-bom-spring-boot-starter` (also version `1.0.0`) first.

## Quick Start

- **Mail**: Add `omega-message-mail-spring-boot-starter` and configure `framework.message.mail.host`, username, password, and related properties. `JavaMailSenderImpl` is auto-configured, and `MailUtil` sends text, HTML, and attachment mail. See the [mail module documentation](./omega-message-mail-spring-boot-starter/README.en.md).
- **WebSocket**: Add `omega-message-websocket-spring-boot-starter` to auto-register the `/websocket` endpoint. You must provide a `WebSocketClientService` bean so the handshake can resolve client IDs; after that, `WebSocketUtil` sends messages to selected clients or broadcasts to all. See the [WebSocket module documentation](./omega-message-websocket-spring-boot-starter/README.en.md).

## Related Documentation

- [Project root README](../README.en.md)
- [Mail messaging module](./omega-message-mail-spring-boot-starter/README.en.md)
- [WebSocket messaging module](./omega-message-websocket-spring-boot-starter/README.en.md)
