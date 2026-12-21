# omega-security-mask-spring-boot-starter

[简体中文](README.md) | English

> Jackson-based JSON field masking that masks sensitive string fields through `@JsonMask` and `MaskType` / `MaskStrategy`.

## Overview

`omega-security-mask-spring-boot-starter` provides the `@JsonMask` annotation, built-in masking types in `MaskType`, the `MaskStrategy` extension interface, and the contextual serializer `JsonMaskSerializer`. The annotation combines `@JacksonAnnotationsInside` with `@JsonSerialize(using = JsonMaskSerializer.class)`, so Jackson automatically masks annotated fields during serialization.

This module **provides no auto-configuration class** and no `framework.security.*` properties; once the dependency is added you can use `@JsonMask` on entity or VO fields. The module depends on `omega-json-jackson-spring-boot-starter`, bringing Jackson in transitively.

## Features

- `@JsonMask` applies only to `String` fields; non-string fields fall back to default serialization even if annotated.
- Eight built-in masking types: custom, mobile phone, email, ID card, car license, bank card, Chinese name, and password.
- Supports `left` and `right` visible lengths and a custom masking `character`.
- Supports custom `MaskStrategy` implementations via `strategy`; `strategy` takes precedence over `value`.
- When serialized through `@JsonMask`, blank strings are written as empty strings; if `left + right` is greater than or equal to the original length, the original string is returned.
- Custom strategies are resolved from the Spring container (`ApplicationContextHolder`), so they can be beans with dependencies.

## Requirements

- Java 21.
- Spring Boot 3.3.x.
- Jackson (brought in transitively by `omega-json-jackson-spring-boot-starter`).
- A Spring container with `ApplicationContextHolder` (provided by `omega-core`) is needed when using custom `MaskStrategy` beans.

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-security-mask-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

The version comes from `${revision}` (currently `1.0.0`). Omit it when using `omega-bom-spring-boot-starter`.

## Quick Start

Annotate `String` fields with `@JsonMask`:

```java
@Getter
@Setter
public class UserView {

    @JsonMask(MaskType.MOBILE_PHONE)
    private String phone;

    @JsonMask(MaskType.EMAIL)
    private String email;

    @JsonMask(MaskType.ID_CARD)
    private String idCard;

    @JsonMask(MaskType.PASSWORD)
    private String password;

    @JsonMask(value = MaskType.CUSTOM, left = 2, right = 2, character = '#')
    private String code;

    private String plain;
}
```

When a controller returns the object, Spring MVC serializes it with Jackson and produces masked values:

```json
{
  "phone": "135****2210",
  "email": "a****@example.com",
  "idCard": "1***************34",
  "password": "******",
  "code": "12#45",
  "plain": "visible"
}
```

## Usage

### `@JsonMask` attributes

| Attribute | Type / Default | Description |
| --- | --- | --- |
| `value` | `MaskType` / `CUSTOM` | Masking type. |
| `strategy` | `Class<? extends MaskStrategy>` / `MaskStrategy.class` | Custom masking strategy; a non-default value takes precedence over `value`. |
| `left` | `int` / `0` | Number of visible characters on the left; passed to `MaskType.CUSTOM` and custom strategies. |
| `right` | `int` / `0` | Number of visible characters on the right; passed to `MaskType.CUSTOM` and custom strategies. |
| `character` | `char` / `*` | Replacement character. |

### Built-in types `MaskType`

`MaskType` implements `MaskStrategy`; the exact rules of each value are:

| Type | Rule | Example |
| --- | --- | --- |
| `CUSTOM` | Keep `left` and `right` characters from the annotation and replace the middle with `character`. | `12345` (left=2, right=2, character=`#`) → `12#45` |
| `MOBILE_PHONE` | Keep the first 3 and last 4 characters. | `13512342210` → `135****2210` |
| `EMAIL` | Mask the local part before `@`, keeping its first character; the domain is unchanged. Returns the input unchanged when empty or lacking `@`. | `alice@example.com` → `a****@example.com` |
| `ID_CARD` | Keep the first 1 and last 2 characters. | 18-digit ID `110101199001011234` → `1***************34` |
| `CAR_LICENSE` | Keep the first 3 and last 1 characters. | `苏D40000` → `苏D4***0` |
| `BANK_CARD` | Remove whitespace, keep the first 4 characters; the number of trailing visible characters is the cleaned length mod 4 (4 when the remainder is 0), and a space is inserted every 4 characters. | `12342222333344446789` → `1234 **** **** **** 6789` |
| `CHINESE_NAME` | Keep only the first character. | `张三丰` → `张**` |
| `PASSWORD` | Always returns the fixed string `******`, ignoring input and `character`/`left`/`right`. | `secret` → `******` |

General rules (when calling `MaskType` methods directly): an empty string is returned as-is; negative `left` or `right` throws `IllegalArgumentException`; when `left + right >= original length`, the original string is returned (`PASSWORD` excepted — it always returns `******`).

### Custom masking strategy

Implement `MaskStrategy` and register it as a Spring bean:

```java
@Component
public class ReverseMaskStrategy implements MaskStrategy {

    @Override
    public String mask(String originalString, char maskingChar, int leftVisibleLen,
            int rightVisibleLen) {
        return new StringBuilder(originalString).reverse().toString();
    }
}
```

Reference it through `strategy` on the field:

```java
@JsonMask(strategy = ReverseMaskStrategy.class, left = 1, right = 1, character = '#')
private String value;
```

During serialization `JsonMaskSerializer` obtains the `ReverseMaskStrategy` bean from `ApplicationContextHolder` and passes the annotation's `character`, `left`, and `right`. `MaskStrategy` also offers a three-argument `mask` default method using `*` and a `handler` helper method for reuse.

### Serializer behavior

- `JsonMaskSerializer` extends `JsonSerializer<String>` and implements `ContextualSerializer`, creating a contextual serializer from the field's `@JsonMask` annotation (or a context annotation).
- A `null` field is handled by Jackson's null handling; when `StringUtils.isBlank` is `true`, an empty string `""` is written.
- Non-`String` fields fall back to Jackson's default value serializer.
- Besides Spring Boot's auto-configured `ObjectMapper`, a plain `ObjectMapper` also honors `@JsonMask` during serialization.

## Configuration Reference

This module has **no configuration properties** and **no auto-configuration class** (there is no `AutoConfiguration.imports` under `resources`). All behavior is controlled by the `@JsonMask` annotation and its attributes on fields.

## Extension and Customization

- **Custom strategies**: implement `MaskStrategy`, register it as a Spring bean, and reference it via `@JsonMask(strategy = ...)`; useful for company-wide masking rules or external masking services.
- **Reusing built-in rules**: call enum methods such as `MaskType.MOBILE_PHONE.mask(value, '*', 0, 0)` directly for non-JSON masking.
- **Notes**: `@JsonMask` targets `ElementType.FIELD` only, and only `String` fields are masked.

## Related Documentation

- [Project overview](../../README.en.md)
- [omega-security-spring-boot-starter (aggregator)](../README.en.md)
- [omega-security-xss-spring-boot-starter (XSS filtering)](../omega-security-xss-spring-boot-starter/README.en.md)
