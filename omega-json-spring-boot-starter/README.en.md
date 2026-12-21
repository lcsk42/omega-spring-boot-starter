# omega-json-spring-boot-starter

[简体中文](README.md) | English

> Aggregator module for Omega JSON that manages the JSON core contract and Jackson implementation sub-modules.

## Overview

`omega-json-spring-boot-starter` is a `packaging=pom` aggregator module that organizes Omega's JSON capabilities. It contains no production code itself; the actual functionality is provided by the following two sub-modules:

- `omega-json-core-spring-boot-starter`: core contracts such as the big-number serialization mode enum and the JSON exception.
- `omega-json-jackson-spring-boot-starter`: Jackson-based Spring Boot auto-configuration, serializers, utilities, and default configuration.

The aggregator POM is only used for Maven module management. Business projects should depend directly on the concrete implementation module they need.

## Modules

| Sub-module | Packaging | Description |
| --- | --- | --- |
| [omega-json-core-spring-boot-starter](omega-json-core-spring-boot-starter/README.en.md) | `jar` | JSON core enum `BigNumberSerializeMode` and exception `JSONException` |
| [omega-json-jackson-spring-boot-starter](omega-json-jackson-spring-boot-starter/README.en.md) | `jar` | Jackson auto-configuration, `BaseEnum` conversion, big-number precision protection, `JacksonUtil` and `JSONBuilder` |

The aggregator POM declares an `omega-convention-spring-boot-starter` dependency that its child modules inherit.

## Features

- **Ready-to-use Jackson auto-configuration**: after adding `omega-json-jackson-spring-boot-starter`, a `Jackson2ObjectMapperBuilderCustomizer` is registered automatically; no manual enablement is required.
- **Unified enum contract**: enums implementing `BaseEnum<T>` are serialized to their value and deserialized from their value in JSON.
- **Big-number precision protection**: supports `FLEXIBLE`, `TO_STRING`, and `NO_OPERATION` modes for `Long`/`long`/`BigInteger` to avoid precision loss in JavaScript.
- **Common JSON utilities**: provides the static utility class `JacksonUtil` and the fluent JSON builder `JSONBuilder`.
- **Default Spring Boot configuration**: ships `default-json-jackson.yml` with defaults for date formats, time zone, unknown properties, and more.

## Requirements

- Java 21
- Spring Boot 3.3.x
- Maven 3.9+

## Installation

The aggregator coordinates are `com.lcsk42:omega-json-spring-boot-starter:1.0.0` (`packaging=pom`). For regular business usage of Jackson features, depend on the concrete sub-module:

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-json-jackson-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

If you only need core types such as `BigNumberSerializeMode` or `JSONException` without Jackson auto-configuration, depend on:

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-json-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

After adding `omega-json-jackson-spring-boot-starter`, the `ObjectMapper` in the Spring container automatically uses Omega's configuration. You can adjust the big-number serialization mode in `application.yml`:

```yaml
framework:
  json:
    jackson:
      big-number-serialize-mode: FLEXIBLE
```

Then inject `ObjectMapper` directly or use `JacksonUtil`:

```java
String json = JacksonUtil.toJSON(userDto);
UserDTO user = JacksonUtil.toBean(json, UserDTO.class);
```

For complete serialization rules, utility methods, defaults, and extension points, see the [omega-json-jackson-spring-boot-starter documentation](omega-json-jackson-spring-boot-starter/README.en.md).

## Related Documentation

- [omega-json-core-spring-boot-starter](omega-json-core-spring-boot-starter/README.en.md)
- [omega-json-jackson-spring-boot-starter](omega-json-jackson-spring-boot-starter/README.en.md)
- [Project root README](../README.en.md)
