# omega-json-jackson-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Jackson 的 Omega JSON 实现，自动配置 ObjectMapper、BaseEnum 枚举转换、大数值精度保护与 JSON 工具类。

## 简介

`omega-json-jackson-spring-boot-starter` 是 Omega JSON 的 Jackson 实现模块。它通过 Spring Boot 自动配置为容器中的 `ObjectMapper` 注册日期时间模块、`BaseEnum` 枚举转换模块与大数值序列化模块，并提供 `JacksonUtil`、`JSONBuilder` 等常用工具。

`JacksonAutoConfiguration` 已注册在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中，引入依赖后自动生效，无需添加 `@Enable*` 注解或手动声明 Bean。

## 功能特性

- **自动定制 `ObjectMapper`**：注册 `Jackson2ObjectMapperBuilderCustomizer`，设置 `TimeZone.getDefault()` 并装配 Java Time、`BaseEnum`、大数值三个模块。
- **日期时间统一格式**：`LocalDateTime`、`LocalDate`、`LocalTime` 使用 ISO 格式；`Instant` 与 `Duration` 使用 Jackson JSR-310 标准序列化/反序列化器。
- **`BaseEnum` 自动转换**：枚举序列化为 `getValue()`，反序列化时按 `String.valueOf(getValue())` 匹配；支持普通字段、集合元素与顶层枚举，未知值反序列化为 `null`。
- **大数值精度保护**：支持 `FLEXIBLE`、`TO_STRING`、`NO_OPERATION` 三种模式，作用于 `Long`/`long`/`BigInteger`。
- **静态工具类**：`JacksonUtil` 封装序列化、反序列化、校验、查找、树解析与对象转换；`JSONBuilder` 提供流式 JSON 构建。
- **默认配置**：`default-json-jackson.yml` 提供日期格式、时区、未知字段、`NON_NULL` 等 Spring Boot 默认配置，可被用户配置覆盖。

## 环境要求

- Java 21
- Spring Boot 3.3.x
- Jackson 依赖由本模块传递引入（`spring-boot-starter-json`、`jackson-databind`、`jackson-datatype-jsr310`）

## 引入依赖

Maven 坐标：`com.lcsk42:omega-json-jackson-spring-boot-starter:1.0.0`。

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-json-jackson-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

本模块同时依赖 `omega-json-core-spring-boot-starter` 与 `omega-design-pattern-spring-boot-starter`。

## 快速开始

引入依赖后自动生效。如果需要修改大数值序列化模式，在 `application.yml` 中配置：

```yaml
framework:
  json:
    jackson:
      big-number-serialize-mode: FLEXIBLE
```

`framework.json.jackson.big-number-serialize-mode` 默认为 `FLEXIBLE`。之后可以直接注入 `ObjectMapper`，或调用 `JacksonUtil`：

```java
ObjectMapper objectMapper = ...; // 由 Spring 容器注入
String json = objectMapper.writeValueAsString(dto);
UserDTO parsed = objectMapper.readValue(json, UserDTO.class);
```

## 使用示例

### BaseEnum 与大数值序列化

```java
public enum Status implements BaseEnum<Integer> {
    DISABLED(0, "禁用"),
    ACTIVE(1, "启用");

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

在 `FLEXIBLE` 模式下：

- `9007199254740991L`（`Number.MAX_SAFE_INTEGER`）仍输出为数字。
- `9007199254740992L`、`Long.MAX_VALUE`、超出范围的大整数输出为字符串。
- `BigInteger.TEN` 输出为数字 `10`。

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

`JacksonUtil` 通过 `ApplicationContextHolder.getBean(ObjectMapper.class)` 延迟获取容器中的 `ObjectMapper`，因此需在 Spring 容器启动完成后使用。其行为约定如下：

- `toJSON`、`toBean`、`toPrettyJson`、`findText`/`find`、`toTree` 在 JSON 处理失败时抛出 `JSONException`（继承自 `ServiceException`）。
- `toJSON(null)` 返回 `null`；`toJSON(String)` 原样返回字符串。
- `toBean` 的 JSON 为空白或目标类型为 `null` 时返回 `null`。
- `convert` 的源对象或目标类型为 `null` 时返回 `null`。

| 方法 | 说明 |
| --- | --- |
| `getObjectMapper()` | 从 Spring 容器获取 `ObjectMapper` |
| `toJSON(T)` | 对象转 JSON 字符串 |
| `toBean(String, Class<T> / Type / TypeReference<T>)` | JSON 转对象，支持复杂泛型 |
| `isJson(String)` / `isJsonArray(String)` | 判断是否为合法 JSON / JSON 数组 |
| `toPrettyJson(T)` | 输出格式化 JSON，支持对象或 JSON 字符串 |
| `findText(String, String)` / `find(String, String)` | 按字段名查找所有文本值 / 第一个文本值 |
| `toTree(String)` | 解析为 `JsonNode`，空白输入返回 `null` |
| `convert(Object, Class<T> / Type / TypeReference<T>)` | 使用 Jackson 在对象类型间转换 |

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

`JSONBuilder` 实现 `Builder<JsonNode>`，支持 `String`、`int`、`long`、`boolean`、`double`、`JsonNode`、`Object`、`List`、`Map` 等 `put` 重载；值为 `null` 时忽略该字段，键为 `null` 时抛出 `NullPointerException`。`build()` 返回 `JsonNode`，`buildString()` 返回紧凑 JSON 字符串。`JSONBuilder` 内部同样通过 `JacksonUtil` 获取容器中的 `ObjectMapper`，需在 Spring 上下文就绪后使用。

## 配置项

### 模块配置

| 配置项 | 类型与默认值 | 说明 |
| --- | --- | --- |
| `framework.json.jackson.big-number-serialize-mode` | `BigNumberSerializeMode`，默认 `FLEXIBLE` | 大数值序列化模式，作用于 `Long`、`long`、`BigInteger` |

各模式行为：

| 模式 | 行为 |
| --- | --- |
| `FLEXIBLE` | 安全整数范围 `[-9007199254740991, 9007199254740991]` 内输出数字，超出范围输出字符串 |
| `TO_STRING` | 所有 `Long`/`long`/`BigInteger` 输出为字符串 |
| `NO_OPERATION` | 不注册大数值序列化器，构建 `ObjectMapper` 时输出精度丢失告警 |

### 默认 Spring Boot 配置

`default-json-jackson.yml` 通过 `@PropertySource` 与 `YamlPropertySourceFactory` 加载，提供以下默认值；用户配置可覆盖：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `spring.mvc.format.date-time` | `yyyy-MM-dd'T'HH:mm:ss` | Spring MVC 日期时间格式 |
| `spring.jackson.time-zone` | `GMT+8` | Jackson 时区 |
| `spring.jackson.date-format` | `yyyy-MM-dd'T'HH:mm:ss` | `java.util.Date` 日期格式 |
| `spring.jackson.serialization.write-dates-as-timestamps` | `false` | 禁止以时间戳输出日期 |
| `spring.jackson.serialization.fail-on-empty-beans` | `false` | 允许序列化无属性 Bean |
| `spring.jackson.deserialization.fail-on-unknown-properties` | `false` | 忽略未知属性 |
| `spring.jackson.default-property-inclusion` | `NON_NULL` | 忽略 `null` 字段 |

> 说明：`JacksonAutoConfiguration` 在自定义器中还会调用 `builder.timeZone(TimeZone.getDefault())`，同时 `default-json-jackson.yml` 提供 `spring.jackson.time-zone: GMT+8`；实际时区行为受 Spring Boot 配置及 JVM 默认时区共同影响。

## 扩展与自定义

- 可通过 `application.yml` 中的 `spring.jackson.*` 调整 Spring Boot Jackson 默认行为。
- 可声明自己的 `Jackson2ObjectMapperBuilderCustomizer` Bean 或 Jackson `Module` 继续定制 `ObjectMapper`。
- 针对具体枚举类型注册的自定义序列化器/反序列化器优先于通用 `BaseEnum` 映射；`SimpleDeserializersWrapper` 会先查找具体枚举类型，再查找 `BaseEnum` 接口的映射。
- 可复用 `BigNumberSerializer.INSTANCE`、`BaseEnumSerializer.INSTANCE`、`BaseEnumDeserializer` 与 `SimpleDeserializersWrapper` 构建自定义模块。
- `JacksonUtil` 每次从容器获取 `ObjectMapper`，因此对容器中 `ObjectMapper` 的自定义同样会作用于工具类。

## 相关文档

- [omega-json-core-spring-boot-starter](../omega-json-core-spring-boot-starter/README.md)
- [omega-json-spring-boot-starter（聚合模块）](../README.md)
- [项目根 README](../../README.md)
