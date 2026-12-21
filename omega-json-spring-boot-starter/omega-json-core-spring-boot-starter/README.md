# omega-json-core-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega JSON 核心契约模块，定义大数值序列化模式枚举与 JSON 异常。

## 简介

`omega-json-core-spring-boot-starter` 是 Omega JSON 的轻量核心模块，仅包含 JSON 相关的枚举与异常定义，不提供自动配置、Bean 或资源配置文件。它被 `omega-json-jackson-spring-boot-starter` 依赖，用于在核心契约与 Jackson 实现之间解耦。

模块通过父聚合 POM 继承 `omega-convention-spring-boot-starter` 依赖，因此可以直接使用 `BaseEnum` 与 `ServiceException`。

## 功能特性

### BigNumberSerializeMode

`com.lcsk42.frameworks.starter.json.core.enums.BigNumberSerializeMode` 实现 `BaseEnum<String>`，用于选择 `Long`、`long`、`BigInteger` 的 Jackson 序列化策略：

| 枚举常量 | 值 | 描述 |
| --- | --- | --- |
| `FLEXIBLE` | `flexible` | 自动检测数值是否在 JavaScript 安全整数范围内，安全时输出数字，超出范围时输出字符串 |
| `TO_STRING` | `toString` | 强制将所有数值输出为字符串 |
| `NO_OPERATION` | `noOperation` | 不注册大数值序列化器，保持 Jackson 原始输出行为 |

该枚举由 Jackson 实现模块读取属性后应用；具体序列化规则见 [omega-json-jackson-spring-boot-starter](../omega-json-jackson-spring-boot-starter/README.md)。

### JSONException

`com.lcsk42.frameworks.starter.json.core.exception.JSONException` 继承自 `com.lcsk42.frameworks.starter.convention.exception.ServiceException`，提供 `JSONException(String message)` 构造方法。`JacksonUtil` 在序列化或反序列化失败时会抛出该异常，可通过 `getErrorMessage()`、`getErrorCode()` 获取错误信息。

## 环境要求

- Java 21
- Spring Boot 3.3.x

## 引入依赖

Maven 坐标：`com.lcsk42:omega-json-core-spring-boot-starter:1.0.0`。

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-json-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

该模块不包含自动配置，引入后不会注册任何 Bean。

## 使用示例

### 使用序列化模式枚举

```java
BigNumberSerializeMode mode = BigNumberSerializeMode.FLEXIBLE;
BigNumberSerializeMode parsed = BaseEnum.fromValue("toString", BigNumberSerializeMode.class);
BigNumberSerializeMode byDescription = BaseEnum.fromDescription(
        "Force convert numbers to string (safe for precision)",
        BigNumberSerializeMode.class);
```

### 捕获 JSON 异常

```java
try {
    UserDTO user = JacksonUtil.toBean(json, UserDTO.class);
} catch (JSONException e) {
    log.warn("JSON 解析失败: {}, 错误码: {}", e.getErrorMessage(), e.getErrorCode());
}
```

`JacksonUtil` 位于 `omega-json-jackson-spring-boot-starter`，使用该示例时需同时引入 Jackson 实现模块。

## 配置项

本模块没有自有配置项。`BigNumberSerializeMode` 对应的配置键 `framework.json.jackson.big-number-serialize-mode` 由 `omega-json-jackson-spring-boot-starter` 定义并生效。

## 扩展与自定义

- 可直接在业务代码中实现 `BaseEnum<T>`，与 `BigNumberSerializeMode` 使用同一枚举协议。
- 自定义异常可继承 `ServiceException`，或复用 `JSONException` 作为 JSON 处理失败的统一异常类型。
- 本模块不提供 SPI 或自动配置扩展点；如需自定义序列化行为，请参考 Jackson 实现模块的配置项与扩展说明。

## 相关文档

- [omega-json-spring-boot-starter（聚合模块）](../README.md)
- [omega-json-jackson-spring-boot-starter](../omega-json-jackson-spring-boot-starter/README.md)
- [项目根 README](../../README.md)
