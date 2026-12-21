# omega-message-mail-spring-boot-starter

[简体中文](README.md) | English

> Spring Mail auto-configuration plus the static `MailUtil` helper for text, HTML, CC, BCC, and attachment mail.

## Overview

`omega-message-mail-spring-boot-starter` builds on `spring-boot-starter-mail` to simplify email delivery:

- Registers a `JavaMailSenderImpl` automatically when `framework.message.mail.host` is configured;
- Provides static `MailUtil` methods for plain-text and HTML mail with multiple recipients, CC, BCC, and attachments.

`MailAutoConfiguration` is listed in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, so it activates automatically on the classpath when the `host` condition is satisfied. No manual enabling is required.

## Features

- Creates `JavaMailSenderImpl` from `framework.message.mail.*` properties, with defaults from `default-messaging-mail.yml`.
- Always enables SMTP authentication (`mail.smtp.auth=true`) and enables SSL or disables SSL/STARTTLS according to `ssl-enabled`.
- Validates `host`, `port`, `username`, and `password` during startup and fails fast when required values are missing.
- `MailUtil` supports text/HTML content, to/CC/BCC recipients, file attachments, and comma- or semicolon-separated address strings.
- Uses `mail.from` when configured and otherwise falls back to `username`.

## Requirements

- Java 21
- Maven 3.x
- Spring Boot 3.3.x (managed by `omega-dependencies`, currently built against 3.3.13)
- An available SMTP server

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-message-mail-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This transitively brings in `omega-common-spring-boot-starter` and `org.springframework.boot:spring-boot-starter-mail`.

## Quick Start

### 1. Auto-configuration

- Auto-configuration class: `com.lcsk42.frameworks.starter.message.mail.config.MailAutoConfiguration`.
- Activation condition: the `framework.message.mail.host` property is present. There is no `enabled` flag. Without `host`, no `JavaMailSenderImpl` bean is registered.
- When creating `JavaMailSenderImpl` (bean name `mailSender`), `host`, `username`, and `password` must be non-blank and `port` must be non-null; otherwise an `IllegalArgumentException` is thrown and startup fails.
- The bundled `classpath:default-messaging-mail.yml` supplies `protocol=smtp`, `port=25`, `ssl-enabled=true`, and `default-encoding=UTF-8`; user properties override these defaults.

### 2. Configure application.yml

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

### 3. Send mail

```java
import com.lcsk42.frameworks.starter.message.mail.util.MailUtil;

MailUtil.sendText("user@example.com", "Welcome", "This is a plain-text email");
MailUtil.sendHtml("user@example.com", "Welcome", "<h1>Hello Omega</h1>");
```

## Usage

### Multiple recipients, CC, BCC, and attachments

```java
import com.lcsk42.frameworks.starter.message.mail.util.MailUtil;

import java.io.File;
import java.util.List;

// Single-string recipients may be separated by commas or semicolons
MailUtil.sendText("a@example.com,b@example.com", "Service notice", "The service has recovered");

// HTML mail with CC and an attachment
MailUtil.sendHtml(
        List.of("a@example.com", "b@example.com"),
        List.of("manager@example.com"),
        null,
        "Monthly report",
        "<p>Please find the report attached.</p>",
        new File("/tmp/report.pdf"));

// General send method with explicit HTML flag, BCC, and attachments
MailUtil.send(
        List.of("a@example.com"),
        null,
        List.of("audit@example.com"),
        "Audit notice",
        "Please see the attached notice.",
        false,
        new File("/tmp/notice.txt"));
```

### MailUtil methods

| Method | Description |
| --- | --- |
| `sendText(String to, String subject, String content)` | Plain-text mail to one address string (may contain `,` or `;` separators) |
| `sendText(Collection<String> tos, String subject, String content)` | Plain-text mail to multiple recipients |
| `sendText(Collection<String> tos, Collection<String> ccs, String subject, String content)` | Plain-text mail with CC |
| `sendText(Collection<String> tos, Collection<String> ccs, Collection<String> bccs, String subject, String content)` | Plain-text mail with CC and BCC |
| `sendHtml(String to, String subject, String content)` | HTML mail to one address string |
| `sendHtml(String to, String subject, String content, File... files)` | HTML mail with attachments |
| `sendHtml(Collection<String> tos, String subject, String content, File... files)` | HTML mail to multiple recipients with attachments |
| `sendHtml(Collection<String> tos, Collection<String> ccs, String subject, String content, File... files)` | HTML mail with CC and attachments |
| `sendHtml(Collection<String> tos, Collection<String> ccs, Collection<String> bccs, String subject, String content, File... files)` | HTML mail with CC, BCC, and attachments |
| `send(Collection<String> tos, Collection<String> ccs, Collection<String> bccs, String subject, String content, boolean html, File... files)` | General send method with HTML flag, all recipient types, and attachments |

Behavior details:

- The recipient collection must not be empty; otherwise an `IllegalArgumentException` is thrown with the message "请至少指定一名收件人" (please specify at least one recipient).
- Every send method declares `jakarta.mail.MessagingException`.
- Messages are built with a UTF-8, multipart `MimeMessageHelper`; attachments are added under `file.getName()`.
- A blank address string yields an empty list; strings containing commas are split on commas, otherwise strings containing semicolons are split on semicolons, and a single address is trimmed.
- The sender is taken from the `mail.from` property, falling back to `username` when unset.

## Configuration Reference

Prefix: `framework.message.mail`

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.message.mail.protocol` | `String` | `smtp` | Mail protocol |
| `framework.message.mail.host` | `String` | none | Mail server host; must be configured and non-blank, and acts as the auto-configuration activation condition |
| `framework.message.mail.port` | `Integer` | `25` | Mail server port; must not be null |
| `framework.message.mail.username` | `String` | none | Username; must be non-blank |
| `framework.message.mail.password` | `String` | none | Password/authorization code; must be non-blank |
| `framework.message.mail.from` | `String` | none | Sender address; written to `mail.from` when non-blank, and used as the fallback sender in `MailUtil` |
| `framework.message.mail.ssl-enabled` | `Boolean` | `true` | Enables SSL. When `true`, sets `mail.smtp.ssl.enable=true`, `mail.smtp.ssl.protocols=TLSv1.2`, and `mail.smtp.ssl.trust=<host>`; when `false`, disables `mail.smtp.ssl.enable` and `mail.smtp.starttls.enable` |
| `framework.message.mail.default-encoding` | `Charset` | `UTF-8` | Default encoding passed to `JavaMailSenderImpl#setDefaultEncoding` |
| `framework.message.mail.java-mail-properties` | `Properties` | empty `Properties` | Additional JavaMail properties combined with `mail.from`, `mail.smtp.auth`, and the SSL-related properties on the sender |

Note: the auto-configuration always sets `mail.smtp.auth=true` and adds `mail.from` when `from` is non-blank.

## Extension and Customization

- When the `host` condition matches, `MailAutoConfiguration` declares `JavaMailSenderImpl` without `@ConditionalOnMissingBean`. To use a fully custom sender, omit `framework.message.mail.host` so auto-configuration backs off, then declare your own `JavaMailSenderImpl` bean. `MailUtil` looks up that bean by type through `ApplicationContextHolder`.
- `MailUtil` resolves the sender lazily on first use, so call it after application startup. You can also inject `JavaMailSenderImpl` directly and use `MimeMessageHelper` for richer message construction.
- Supply extra JavaMail settings (for example connection timeouts or proxy settings) through `framework.message.mail.java-mail-properties`.

## Related Documentation

- [Project root README](../../README.en.md)
- [Messaging aggregate module](../README.en.md)
- [WebSocket messaging module](../omega-message-websocket-spring-boot-starter/README.en.md)
