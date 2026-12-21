# omega-json-core-spring-boot-starter

[简体中文](README.md) | English

> Core contract module for Omega JSON, defining the big-number serialization mode enum and the JSON exception.

## Overview

`omega-json-core-spring-boot-starter` is the lightweight core module of Omega JSON. It only contains JSON-related enums and exceptions, with no auto-configuration, beans, or resource files. It is depended on by `omega-json-jackson-spring-boot-starter` to decouple core contracts from the Jackson implementation.

The module inherits the `omega-convention-spring-boot-starter` dependency from its parent aggregator POM, so `BaseEnum`, `ErrorCode`, and other conventions are available directly.

## Features

### BigNumberSerializeMode

`com.lcsk42.frameworks.starter.json.core.enums.BigNumberSerializeMode` implements `BaseEnum<String>` and selects the Jackson serialization strategy for `Long`, `long`, and `BigInteger`:

| Constant | Value | Description |
| --- | --- | --- |
| `FLEXIBLE` | `flexible` | Detects whether the number is within JavaScript's safe integer range; outputs a number when safe and a string otherwise |
| `TO_STRING` | `toString` | Forces all numbers to be written as strings |
| `NO_OPERATION` | `noOperation` | Registers no big-number serializer and keeps Jackson's original output behavior |

This enum is applied by the Jackson implementation module after reading its property; see [omega-json-jackson-spring-boot-starter](../omega-json-jackson-spring-boot-starter/README.en.md) for the exact serialization rules.

### JSONException

`com.lcsk42.frameworks.starter.json.core.exception.JSONException` is a technical `RuntimeException` with a `JSONException(String message)` constructor. `JacksonUtil` throws it when serialization or deserialization fails; it does not participate in business error-code i18n, and its message is intended for developer logs only.

## Requirements

- Java 21
- Spring Boot 3.3.x

## Installation

Maven coordinates: `com.lcsk42:omega-json-core-spring-boot-starter:1.0.0`.

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-json-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module has no auto-configuration and registers no beans when added.

## Usage

### Using the serialization mode enum

```java
BigNumberSerializeMode mode = BigNumberSerializeMode.FLEXIBLE;
BigNumberSerializeMode parsed = BaseEnum.fromValue("toString", BigNumberSerializeMode.class);
BigNumberSerializeMode byDescription = BaseEnum.fromDescription(
        "Force convert numbers to string (safe for precision)",
        BigNumberSerializeMode.class);
```

### Catching JSON exceptions

```java
try {
    UserDTO user = JacksonUtil.toBean(json, UserDTO.class);
} catch (JSONException e) {
    log.warn("JSON parsing failed: {}", e.getMessage(), e);
}
```

`JacksonUtil` lives in `omega-json-jackson-spring-boot-starter`; add the Jackson implementation module to use this example.

## Configuration Reference

This module has no configuration properties of its own. The configuration key for `BigNumberSerializeMode`, `framework.json.jackson.big-number-serialize-mode`, is defined and applied by `omega-json-jackson-spring-boot-starter`.

## Extension and Customization

- Business code can implement `BaseEnum<T>` directly and follow the same enum contract as `BigNumberSerializeMode`.
- Business exceptions can extend `ClientException`/`ServiceException`/`RemoteException` with `ErrorCode`/`I18nMessage`; `JSONException` is only a technical exception for JSON processing failures.
- This module provides no SPI or auto-configuration extension points. For custom serialization behavior, see the configuration and extension sections of the Jackson implementation module.

## Related Documentation

- [omega-json-spring-boot-starter (aggregator)](../README.en.md)
- [omega-json-jackson-spring-boot-starter](../omega-json-jackson-spring-boot-starter/README.en.md)
- [Project root README](../../README.en.md)
