# omega-security-spring-boot-starter

[简体中文](README.md) | English

> Aggregator for the Omega security module, organizing field masking and XSS filtering into two sub-modules.

## Overview

`omega-security-spring-boot-starter` uses `packaging=pom`. It contains no Java source and produces no directly consumable jar. It splits security capabilities into masking and XSS filtering, which can be used independently; add the concrete child artifact you need.

The aggregator POM declares a dependency on `omega-core-spring-boot-starter` that both child modules inherit through their parent POM; it does not bring the child modules in as dependencies.

## Modules

| Module | Description | Documentation |
| --- | --- | --- |
| `omega-security-mask-spring-boot-starter` | JSON field masking: provides the `@JsonMask` annotation, built-in `MaskType` values, the `MaskStrategy` extension interface, and a Jackson serializer. No auto-configuration class; works through the annotation. | [中文](omega-security-mask-spring-boot-starter/README.md) / [English](omega-security-mask-spring-boot-starter/README.en.md) |
| `omega-security-xss-spring-boot-starter` | XSS filtering: provides `XssFilter`, `XssServletRequestWrapper`, `XssProperties`, and auto-configuration with clean/escape modes and include/exclude route patterns. Enabled by default. | [中文](omega-security-xss-spring-boot-starter/README.md) / [English](omega-security-xss-spring-boot-starter/README.en.md) |

### Choosing an artifact

- To mask sensitive fields (phone numbers, emails, ID cards, bank cards, etc.) in JSON responses: use `omega-security-mask-spring-boot-starter`.
- To strip or escape HTML tags in request parameters, query strings, and request bodies against XSS: use `omega-security-xss-spring-boot-starter`.
- Both can be used together and neither depends on the other. Note that XSS auto-configuration is enabled by default once added; set `framework.security.xss.enabled=false` to disable it.

## Requirements

- Java 21 (the root POM sets `java.version=21`).
- Spring Boot 3.3.x (this repository is built against 3.3.13).
- The masking module depends on Jackson (transitively through `omega-json-jackson-spring-boot-starter`); custom strategy beans rely on the Spring container and `ApplicationContextHolder` (provided by `omega-core` auto-configuration).
- The XSS module depends on `omega-web-spring-boot-starter` and targets Servlet web applications.

## Installation

All Maven coordinates use `groupId=com.lcsk42` and version `${revision}` (currently `1.0.0`). Add the child artifacts you need:

```xml
<!-- Field masking -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-security-mask-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- XSS filtering -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-security-xss-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

If the project already imports `omega-bom-spring-boot-starter`, omit `<version>`.

## Quick Start

### Field masking

Add `@JsonMask` to `String` fields that need masking. When an endpoint returns the object, Jackson automatically masks the fields during serialization:

```java
@Getter
@Setter
public class UserView {

    @JsonMask(MaskType.MOBILE_PHONE)
    private String phone;

    @JsonMask(MaskType.EMAIL)
    private String email;

    @JsonMask(value = MaskType.CUSTOM, left = 2, right = 2, character = '#')
    private String code;
}
```

`phone = "13512342210"` is serialized as `"135****2210"`, and `email = "alice@example.com"` as `"a****@example.com"`.

### XSS filtering

After adding `omega-security-xss-spring-boot-starter`, auto-configuration is enabled by default with no manual setup. To adjust the mode or routes:

```yaml
framework:
  security:
    xss:
      enabled: true
      mode: CLEAN
      include-patterns:
        - /api/**
      exclude-patterns:
        - /api/public/**
```

## Configuration Reference

This aggregator defines no properties of its own. The masking module has no configuration properties and no auto-configuration class. XSS properties use the `framework.security.xss` prefix:

| Property | Type / Default | Description |
| --- | --- | --- |
| `framework.security.xss.enabled` | `boolean` / `true` | Whether to enable the XSS filter. |
| `framework.security.xss.include-patterns` | `List<String>` / empty list | Routes to filter; when non-empty, only matching routes are filtered. |
| `framework.security.xss.exclude-patterns` | `List<String>` / empty list | Routes to exclude; takes precedence over include patterns. |
| `framework.security.xss.mode` | `XssMode` / `CLEAN` | Processing mode: `CLEAN` removes HTML tags, `ESCAPE` escapes HTML tags. |

See each child module's documentation for complete behavior.

## Extension and Customization

- **Mask strategy**: implement `MaskStrategy`, register it as a Spring bean, and reference it via `@JsonMask(strategy = YourStrategy.class)`. A non-default `strategy` takes precedence over the `MaskType` given by `value`.
- **Built-in mask types**: `MaskType` provides `CUSTOM`, `MOBILE_PHONE`, `EMAIL`, `ID_CARD`, `CAR_LICENSE`, `BANK_CARD`, `CHINESE_NAME`, and `PASSWORD`.
- **XSS extension**: you can wrap requests manually with `XssServletRequestWrapper`. To replace the filter completely, set `framework.security.xss.enabled=false` and register your own `FilterRegistrationBean` to avoid double filtering.

## Related Documentation

- [Project overview](../README.en.md)
- [omega-security-mask-spring-boot-starter (English)](omega-security-mask-spring-boot-starter/README.en.md)
- [omega-security-xss-spring-boot-starter (English)](omega-security-xss-spring-boot-starter/README.en.md)
