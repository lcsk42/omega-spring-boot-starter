# omega-json-jackson-spring-boot-starter

[简体中文](README.md) | English

> Jackson implementation of Omega JSON, auto-configuring ObjectMapper, BaseEnum conversion, big-number precision protection, and JSON utilities.

## Overview

`omega-json-jackson-spring-boot-starter` is the Jackson implementation module of Omega JSON. Through Spring Boot auto-configuration, it registers Java Time, `BaseEnum`, and big-number serialization modules on the container's `ObjectMapper`, and provides utilities such as `JacksonUtil` and `JSONBuilder`.

`JacksonAutoConfiguration` is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, so it takes effect automatically once the dependency is added; no `@Enable*` annotation or manual bean declaration is required.

## Features

- **Automatic `ObjectMapper` customization**: registers a `Jackson2ObjectMapperBuilderCustomizer` that sets `TimeZone.getDefault()` and installs the Java Time, `BaseEnum`, and big-number modules.
- **Unified date/time formats**: `LocalDateTime`, `LocalDate`, and `LocalTime` use ISO formats; `Instant` and `Duration` use Jackson JSR-310 standard serializers/deserializers.
- **Automatic `BaseEnum` conversion**: enums serialize to `getValue()` and deserialize by matching `String.valueOf(getValue())`; works for fields, collection elements, and top-level enums, with unknown values deserializing to `null`.
- **Big-number precision protection**: supports `FLEXIBLE`, `TO_STRING`, and `NO_OPERATION` modes for `Long`/`long`/`BigInteger`.
- **Static utilities**: `JacksonUtil` wraps serialization, deserialization, validation, lookup, tree parsing, and object conversion; `JSONBuilder` provides fluent JSON construction.
- **Default configuration**: `default-json-jackson.yml` supplies Spring Boot defaults for date formats, time zone, unknown properties, `NON_NULL`, and more; user configuration can override them.

## Requirements

- Java 21
- Spring Boot 3.3.x
- Jackson dependencies are brought in transitively (`spring-boot-starter-json`, `jackson-databind`, `jackson-datatype-jsr310`)

## Installation

Maven coordinates: `com.lcsk42:omega-json-jackson-spring-boot-starter:1.0.0`.

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-json-jackson-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module also depends on `omega-json-core-spring-boot-starter` and `omega-design-pattern-spring-boot-starter`.

## Quick Start

The module activates automatically after it is added. To change the big-number serialization mode, configure `application.yml`:

```yaml
framework:
  json:
    jackson:
      big-number-serialize-mode: FLEXIBLE
```

`framework.json.jackson.big-number-serialize-mode` defaults to `FLEXIBLE`. You can then inject `ObjectMapper` or call `JacksonUtil`:

```java
ObjectMapper objectMapper = ...; // injected by Spring
String json = objectMapper.writeValueAsString(dto);
UserDTO parsed = objectMapper.readValue(json, UserDTO.class);
```

## Usage

### BaseEnum and big-number serialization

```java
public enum Status implements BaseEnum<Integer> {
    DISABLED(0, "Disabled"),
    ACTIVE(1, "Enabled");

    private final Integer value;
    private final String description;

    Status(Integer value, String description) {
        this.value = value;
        this.description = description;
    }

    @Override
    public Integer getValue() {
        return value;
    }

    @Override
    public String getDescription() {
        return description;
    }
}

public record UserDTO(Long id, Status status, LocalDateTime createdAt) {
}
```

```java
UserDTO dto = new UserDTO(42L, Status.ACTIVE,
        LocalDateTime.of(2024, 1, 2, 3, 4, 5));
String json = objectMapper.writeValueAsString(dto);
// {"id":42,"status":1,"createdAt":"2024-01-02T03:04:05"}

UserDTO parsed = objectMapper.readValue(json, UserDTO.class);
Status status = objectMapper.readValue("1", Status.class); // ACTIVE
Status unknown = objectMapper.readValue("9", Status.class); // null
```

In `FLEXIBLE` mode:

- `9007199254740991L` (`Number.MAX_SAFE_INTEGER`) is still written as a number.
- `9007199254740992L`, `Long.MAX_VALUE`, and out-of-range big integers are written as strings.
- `BigInteger.TEN` is written as the number `10`.

### JacksonUtil

```java
String json = JacksonUtil.toJSON(dto);
UserDTO user = JacksonUtil.toBean(json, UserDTO.class);
List<UserDTO> users = JacksonUtil.toBean(json,
        new TypeReference<List<UserDTO>>() {});

boolean valid = JacksonUtil.isJson(json);
boolean isArray = JacksonUtil.isJsonArray("[1,2]");
String pretty = JacksonUtil.toPrettyJson(json);
List<String> names = JacksonUtil.findText(json, "name");
String firstName = JacksonUtil.find(json, "name");
JsonNode node = JacksonUtil.toTree(json);
UserDTO converted = JacksonUtil.convert(Map.of("id", 1L), UserDTO.class);
```

`JacksonUtil` lazily obtains the container's `ObjectMapper` through `ApplicationContextHolder.getBean(ObjectMapper.class)`, so it should be used after the Spring context is ready. Its behavior is as follows:

- `toJSON`, `toBean`, `toPrettyJson`, `findText`/`find`, and `toTree` throw `JSONException` (a technical exception outside business i18n) when JSON processing fails.
- `toJSON(null)` returns `null`; `toJSON(String)` returns the input string unchanged.
- `toBean` returns `null` when the JSON is blank or the target type is `null`.
- `convert` returns `null` when the source object or target type is `null`.

| Method | Description |
| --- | --- |
| `getObjectMapper()` | Obtains `ObjectMapper` from the Spring container |
| `toJSON(T)` | Converts an object to a JSON string |
| `toBean(String, Class<T> / Type / TypeReference<T>)` | Converts JSON to an object, including generic types |
| `isJson(String)` / `isJsonArray(String)` | Checks whether the input is valid JSON / a JSON array |
| `toPrettyJson(T)` | Formats JSON from an object or a JSON string |
| `findText(String, String)` / `find(String, String)` | Finds all text values / the first text value for a field name |
| `toTree(String)` | Parses JSON into a `JsonNode`; blank input returns `null` |
| `convert(Object, Class<T> / Type / TypeReference<T>)` | Converts between object types using Jackson |

### JSONBuilder

```java
String payload = JSONBuilder.builder()
        .put("name", "omega")
        .put("count", 3)
        .put("enabled", true)
        .put("tags", List.of("a", "b"))
        .put("meta", Map.of("version", 1))
        .buildString();

JsonNode node = JSONBuilder.builder()
        .put("id", 1L)
        .build();
```

`JSONBuilder` implements `Builder<JsonNode>` and provides `put` overloads for `String`, `int`, `long`, `boolean`, `double`, `JsonNode`, `Object`, `List`, and `Map`. `null` values are ignored, while a `null` key throws `NullPointerException`. `build()` returns a `JsonNode`, and `buildString()` returns the compact JSON string. `JSONBuilder` also obtains `ObjectMapper` from the container through `JacksonUtil`, so it should be used after the Spring context is ready.

## Configuration Reference

### Module properties

| Property | Type and default | Description |
| --- | --- | --- |
| `framework.json.jackson.big-number-serialize-mode` | `BigNumberSerializeMode`, default `FLEXIBLE` | Big-number serialization mode for `Long`, `long`, and `BigInteger` |

Mode behavior:

| Mode | Behavior |
| --- | --- |
| `FLEXIBLE` | Writes numbers within `[-9007199254740991, 9007199254740991]` as numbers and out-of-range values as strings |
| `TO_STRING` | Writes all `Long`/`long`/`BigInteger` values as strings |
| `NO_OPERATION` | Registers no big-number serializer and logs a precision-loss warning when building `ObjectMapper` |

### Default Spring Boot configuration

`default-json-jackson.yml` is loaded through `@PropertySource` with `YamlPropertySourceFactory` and provides the following defaults, which user configuration can override:

| Property | Default | Description |
| --- | --- | --- |
| `spring.mvc.format.date-time` | `yyyy-MM-dd'T'HH:mm:ss` | Spring MVC date/time format |
| `spring.jackson.time-zone` | `GMT+8` | Jackson time zone |
| `spring.jackson.date-format` | `yyyy-MM-dd'T'HH:mm:ss` | `java.util.Date` format |
| `spring.jackson.serialization.write-dates-as-timestamps` | `false` | Disables timestamp output for dates |
| `spring.jackson.serialization.fail-on-empty-beans` | `false` | Allows serializing beans without properties |
| `spring.jackson.deserialization.fail-on-unknown-properties` | `false` | Ignores unknown properties |
| `spring.jackson.default-property-inclusion` | `NON_NULL` | Omits `null` fields |

> Note: the customizer in `JacksonAutoConfiguration` also calls `builder.timeZone(TimeZone.getDefault())`, while `default-json-jackson.yml` provides `spring.jackson.time-zone: GMT+8`. The effective time zone depends on Spring Boot configuration and the JVM default time zone.

## Extension and Customization

- Adjust Spring Boot's default Jackson behavior through `spring.jackson.*` in `application.yml`.
- Declare your own `Jackson2ObjectMapperBuilderCustomizer` bean or Jackson `Module` to further customize `ObjectMapper`.
- A serializer/deserializer registered for a concrete enum type takes precedence over the generic `BaseEnum` mapping; `SimpleDeserializersWrapper` checks the concrete enum type first and then the `BaseEnum` interface mapping.
- Reuse `BigNumberSerializer.INSTANCE`, `BaseEnumSerializer.INSTANCE`, `BaseEnumDeserializer`, and `SimpleDeserializersWrapper` to build custom modules.
- `JacksonUtil` obtains `ObjectMapper` from the container each time, so customizations to the container's `ObjectMapper` also apply to the utilities.

## Related Documentation

- [omega-json-core-spring-boot-starter](../omega-json-core-spring-boot-starter/README.en.md)
- [omega-json-spring-boot-starter (aggregator)](../README.en.md)
- [Project root README](../../README.en.md)
