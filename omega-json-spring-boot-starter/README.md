# omega-json-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega JSON 模块聚合入口，统一管理 JSON 核心契约与 Jackson 实现子模块。

## 简介

`omega-json-spring-boot-starter` 是一个 `packaging=pom` 的聚合模块，用于组织 Omega 的 JSON 能力。它本身不包含业务代码，实际能力由以下两个子模块提供：

- `omega-json-core-spring-boot-starter`：定义大数值序列化模式枚举与 JSON 异常等核心契约。
- `omega-json-jackson-spring-boot-starter`：基于 Jackson 的 Spring Boot 自动配置、序列化器、工具类与默认配置。

聚合 POM 仅用于 Maven 模块管理，业务项目应直接依赖需要的具体实现模块。

## 模块组成

| 子模块 | 打包方式 | 说明 |
| --- | --- | --- |
| [omega-json-core-spring-boot-starter](omega-json-core-spring-boot-starter/README.md) | `jar` | JSON 核心枚举 `BigNumberSerializeMode`、异常 `JSONException` |
| [omega-json-jackson-spring-boot-starter](omega-json-jackson-spring-boot-starter/README.md) | `jar` | Jackson 自动配置、`BaseEnum` 转换、大数值精度保护、`JacksonUtil` 与 `JSONBuilder` |

聚合 POM 声明了 `omega-convention-spring-boot-starter` 依赖，并传递给子模块继承。

## 功能特性

- **开箱即用的 Jackson 自动配置**：引入 `omega-json-jackson-spring-boot-starter` 后自动注册 `Jackson2ObjectMapperBuilderCustomizer`，无需手动开启。
- **统一的枚举协议**：实现 `BaseEnum<T>` 的枚举在 JSON 中序列化为枚举值，并从枚举值反序列化。
- **大数值精度保护**：支持 `FLEXIBLE`、`TO_STRING`、`NO_OPERATION` 三种 `Long`/`long`/`BigInteger` 序列化模式，避免 JavaScript 精度丢失。
- **常用 JSON 工具**：提供静态工具类 `JacksonUtil` 以及流式 JSON 构建器 `JSONBuilder`。
- **默认 Spring Boot 配置**：附带 `default-json-jackson.yml`，提供日期格式、时区、未知字段处理等默认配置。

## 环境要求

- Java 21
- Spring Boot 3.3.x
- Maven 3.9+

## 引入依赖

聚合模块坐标为 `com.lcsk42:omega-json-spring-boot-starter:1.0.0`（`packaging=pom`）。常规业务使用 Jackson 能力时，请依赖具体子模块：

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-json-jackson-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如果只需要 `BigNumberSerializeMode` 或 `JSONException` 等核心类型，而不需要 Jackson 自动配置，可单独依赖：

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-json-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

引入 `omega-json-jackson-spring-boot-starter` 后，Spring 容器中的 `ObjectMapper` 会自动应用 Omega 的配置。可通过 `application.yml` 调整大数值序列化模式：

```yaml
framework:
  json:
    jackson:
      big-number-serialize-mode: FLEXIBLE
```

随后可直接注入 `ObjectMapper`，或使用 `JacksonUtil`：

```java
String json = JacksonUtil.toJSON(userDto);
UserDTO user = JacksonUtil.toBean(json, UserDTO.class);
```

更完整的序列化规则、工具类方法、默认配置及扩展方式请参阅 [omega-json-jackson-spring-boot-starter 文档](omega-json-jackson-spring-boot-starter/README.md)。

## 相关文档

- [omega-json-core-spring-boot-starter](omega-json-core-spring-boot-starter/README.md)
- [omega-json-jackson-spring-boot-starter](omega-json-jackson-spring-boot-starter/README.md)
- [项目根 README](../README.md)
