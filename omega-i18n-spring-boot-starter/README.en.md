# omega-i18n-spring-boot-starter

[简体中文](README.md) | English

> Omega i18n infrastructure: a unified Spring `MessageSource`, locale resolution and context propagation, message-key lookup for errors, and modular message bundle management.

## Overview

`omega-i18n-spring-boot-starter` is the internationalization foundation of the Omega starter collection. It follows Spring Boot and HTTP standards and provides:

- A unified Spring `MessageSource` that merges **application bundles** with **framework module bundles**.
- Locale resolution based on `Accept-Language`, including quality weights, language fallback, and a configured default locale.
- `I18nMessageResolver`, `I18nUtil`, `I18nContext`, and `I18nTaskDecorator` for Servlet, WebFlux, async, and MQ scenarios.
- Integration with `omega-convention` (`ErrorCode.getMessageKey()`, `I18nMessage`, and `AbstractException`) so exceptions are localized at the response boundary using the request locale.
- Module-owned message bundles under `i18n/omega/<module>/messages*.properties`, avoiding classpath collisions between starters.

## Features

- **Standard message source**: `OmegaMessageSource` extends Spring's `ResourceBundleMessageSource` with UTF-8, `MessageFormat` arguments, caching, and standard `spring.messages.*` properties.
- **Automatic bundle discovery**: scans `classpath*:i18n/omega/*/messages.properties`; additional bundles can be declared with `framework.i18n.basenames`.
- **Application overrides**: application bundles configured through `spring.messages.basename` take precedence, allowing applications to override framework messages.
- **Locale fallback chain**: requested locale -> framework default locale -> base `messages.properties` -> caller `defaultMessage` / key. Missing keys never cause a 500 response. Exception text lives only in properties; enums and exceptions contain no literal messages.
- **Context propagation**: `I18nContext` uses `TransmittableThreadLocal`; `I18nTaskDecorator` propagates the locale to async executors.
- **Extensible and disableable**: applications can provide a custom `MessageSource` or `I18nMessageResolver`; auto-configuration can be disabled with `framework.i18n.enabled=false`.
- **Safe defaults**: unexpected exception messages are hidden from clients by default.

## Requirements

- Java 21
- Spring Boot 3.3.x
- Maven 3.8+

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-i18n-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

Omit `<version>` when importing `omega-bom-spring-boot-starter`.

`omega-web-spring-boot-starter` and `omega-gateway-spring-boot-starter` depend on this module transitively and provide Servlet and WebFlux integration respectively.

## Quick Start

Auto-configuration activates automatically after adding the dependency. Defaults:

```yaml
framework:
  i18n:
    enabled: true
    default-locale: zh_CN
    supported-locales:
      - zh_CN
      - en_US
    scan-modules: true
    expose-internal-message: false
```

Additional application bundles and standard Spring message settings can be configured as follows:

```yaml
spring:
  messages:
    basename: messages
    encoding: UTF-8
    fallback-to-system-locale: false
    cache-duration: 30s

framework:
  i18n:
    basenames:
      - i18n/omega/custom/messages
```

## Usage

### Define ErrorCode message keys

`ErrorCode` declares only error metadata and a stable i18n message key, never message text:

```java
@Getter
@AllArgsConstructor
public enum OrderErrorCode implements ErrorCode {
    ORDER_NOT_FOUND(ErrorSourceEnum.CLIENT, BusinessDomainEnum.COMMON,
            ErrorNumber.of(101), "error.order.not-found");

    private final ErrorSourceEnum errorSourceEnum;
    private final BusinessDomainEnum businessDomainEnum;
    private final ErrorNumber errorNumber;
    private final String messageKey;
}
```

Provide the messages:

```properties
# i18n/omega/order/messages.properties
error.order.not-found=Order not found

# i18n/omega/order/messages_zh_CN.properties
error.order.not-found=订单不存在
```

### Throw localized business exceptions

```java
// Uses the error code's own message key
throw OrderErrorCode.ORDER_NOT_FOUND.toException();

// Error code key + runtime arguments
throw ServiceException.of(FileErrorCode.FILE_UPLOAD_FAILED, "avatar.png");

// Custom key + arguments
throw ClientException.of("error.file.not-found-detail", new Object[] {"a.txt"},
        BaseErrorCode.CLIENT_ERROR);

// Custom key with a specific ErrorCode
throw new ClientException(I18nMessage.of("error.order.not-found"),
        OrderErrorCode.ORDER_NOT_FOUND);
```

### Resolve messages programmatically

```java
String message = I18nUtil.getMessage("error.order.not-found", new Object[] {orderId});
String localized = I18nUtil.getMessage("error.order.not-found", new Object[] {orderId},
        Locale.US);
```

### Async context propagation

```java
I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
try {
    I18nUtil.getMessage("error.order.not-found");
} finally {
    I18nContext.clear();
}

// Scoped execution with automatic restore/cleanup
I18nContext.runWithLocale(Locale.US, () -> {
    // ...
});

// Thread pool integration
ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
executor.setTaskDecorator(new I18nTaskDecorator());
```

## Message Resource Conventions

### Directory and file naming

```text
src/main/resources/i18n/omega/<module>/messages.properties
src/main/resources/i18n/omega/<module>/messages_zh_CN.properties
```

- `messages.properties`: base/English fallback and must contain every key.
- `messages_zh_CN.properties`: Simplified Chinese.
- Framework jars must not use root-level `messages.properties`, which would collide with applications.
- Keep the key sets of both files identical.

### Key conventions

- Errors: `error.<domain>.<subject>.<reason>`, for example `error.file.upload-failed-detail`.
- Validation: `validation.<constraint>.<reason>`, for example `validation.enum.invalid`.
- General messages: `message.<domain>.<meaning>`.
- Use `MessageFormat` placeholders such as `{0}` and `{1}`; never build keys dynamically.

## Configuration Reference

| Property | Type / Default | Description |
| --- | --- | --- |
| `framework.i18n.enabled` | `boolean` / `true` | Enables Omega i18n auto-configuration |
| `framework.i18n.default-locale` | `String` / `zh_CN` | Default locale; accepts `zh_CN`, `zh-CN`, `en_US`, etc. |
| `framework.i18n.supported-locales` | `List<String>` / `[zh_CN, en_US]` | Supported locales; unmatched requests fall back to the default locale |
| `framework.i18n.basenames` | `List<String>` / empty | Additional message bundle basenames |
| `framework.i18n.scan-modules` | `boolean` / `true` | Scans `classpath*:i18n/omega/*/messages.properties` |
| `framework.i18n.expose-internal-message` | `boolean` / `false` | Exposes unexpected exception messages directly when enabled |
| `spring.messages.basename` | `String` / `messages` | Application bundle basename, taking precedence over framework bundles |
| `spring.messages.encoding` | `Charset` / `UTF-8` | Message file encoding |
| `spring.messages.fallback-to-system-locale` | `boolean` / `false` | Falls back to the system locale when enabled |
| `spring.messages.cache-duration` | `Duration` / none | Message bundle cache duration |

## Extension and Customization

- **Custom `MessageSource`**: when an application defines a bean named `messageSource`, this module backs off and `I18nMessageResolver` uses the application source.
- **Custom resolver**: declare a custom `I18nMessageResolver` bean to replace the default implementation.
- **Custom locale resolution**: override the `localeResolver` bean in `omega-web` or the `LocaleContextResolver` bean in `omega-gateway`.
- **Disable auto-configuration**: set `framework.i18n.enabled=false` or exclude `OmegaI18nAutoConfiguration`.
- **Missing keys**: tries the requested locale and default locale first, then the caller's `defaultMessage`; if still missing, returns the key and logs one WARN message.

## Related Documentation

- [Root README](../README.en.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
- [omega-web-spring-boot-starter](../omega-web-spring-boot-starter/README.en.md)
- [omega-gateway-spring-boot-starter](../omega-gateway-spring-boot-starter/README.en.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.en.md)
