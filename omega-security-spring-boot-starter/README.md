# omega-security-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 安全模块聚合器：统一组织字段脱敏与 XSS 过滤两个子模块。

## 简介

`omega-security-spring-boot-starter` 的打包方式为 `pom`，本身不包含 Java 源码，也不产出可直接依赖的 jar。它将安全能力拆分为脱敏与 XSS 过滤两个可独立使用的子模块，业务项目按需引入具体子模块即可。

聚合器 POM 声明了 `omega-core-spring-boot-starter` 依赖供两个子模块通过父 POM 继承，并不会把子模块作为依赖一起引入。

## 模块组成

| 子模块 | 说明 | 文档 |
| --- | --- | --- |
| `omega-security-mask-spring-boot-starter` | JSON 字段脱敏：提供 `@JsonMask` 注解、`MaskType` 内置脱敏类型、`MaskStrategy` 扩展接口与 Jackson 序列化器。无自动配置类，通过注解生效。 | [中文](omega-security-mask-spring-boot-starter/README.md) / [English](omega-security-mask-spring-boot-starter/README.en.md) |
| `omega-security-xss-spring-boot-starter` | XSS 过滤：提供 `XssFilter`、`XssServletRequestWrapper`、`XssProperties` 与自动配置，支持清理/转义两种模式以及包含/排除路由。默认启用。 | [中文](omega-security-xss-spring-boot-starter/README.md) / [English](omega-security-xss-spring-boot-starter/README.en.md) |

### 如何选择

- 需要对接口返回的敏感字段（手机号、邮箱、身份证号、银行卡等）做 JSON 脱敏：依赖 `omega-security-mask-spring-boot-starter`。
- 需要过滤请求参数、查询字符串与请求体中的 HTML 标签以防 XSS：依赖 `omega-security-xss-spring-boot-starter`。
- 两者可同时使用，互不依赖。注意：XSS 自动配置在引入后默认开启，如不需要可通过 `framework.security.xss.enabled=false` 关闭。

## 环境要求

- Java 21（仓库根 POM 设定 `java.version=21`）。
- Spring Boot 3.3.x（本仓库基于 3.3.13 构建）。
- 脱敏子模块依赖 Jackson（通过 `omega-json-jackson-spring-boot-starter` 传递引入）；使用自定义策略 Bean 时依赖 Spring 容器与 `ApplicationContextHolder`（由 `omega-core` 自动配置提供）。
- XSS 子模块依赖 `omega-web-spring-boot-starter`，适用于 Servlet Web 应用。

## 引入依赖

Maven 坐标统一为 `groupId=com.lcsk42`，版本为 `${revision}`（当前 `1.0.0`）。按需引入子模块：

```xml
<!-- 字段脱敏 -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-security-mask-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- XSS 过滤 -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-security-xss-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如果项目已引入 `omega-bom-spring-boot-starter`，可以省略 `<version>`。

## 快速开始

### 字段脱敏

在需要脱敏的 `String` 字段上添加 `@JsonMask`，接口返回对象经 Jackson 序列化时会自动脱敏：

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

`phone = "13512342210"` 会输出为 `"135****2210"`，`email = "alice@example.com"` 会输出为 `"a****@example.com"`。

### XSS 过滤

引入 `omega-security-xss-spring-boot-starter` 后自动配置默认启用，无需手动配置；如需调整模式或路由：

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

## 配置项

本聚合模块不定义自身配置。脱敏子模块没有配置项，也没有自动配置类；XSS 子模块的配置前缀为 `framework.security.xss`：

| 配置项 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `framework.security.xss.enabled` | `boolean` / `true` | 是否启用 XSS 过滤器。 |
| `framework.security.xss.include-patterns` | `List<String>` / 空列表 | 需要过滤的路由；非空时仅匹配路由执行过滤。 |
| `framework.security.xss.exclude-patterns` | `List<String>` / 空列表 | 放行路由；优先级高于包含路由。 |
| `framework.security.xss.mode` | `XssMode` / `CLEAN` | 处理模式：`CLEAN` 清理 HTML 标签，`ESCAPE` 转义 HTML 标签。 |

完整行为见各子模块文档。

## 扩展与自定义

- **脱敏策略**：实现 `MaskStrategy` 并注册为 Spring Bean，在 `@JsonMask(strategy = YourStrategy.class)` 中指定；当 `strategy` 非默认值时优先于 `value` 指定的 `MaskType`。
- **内置脱敏类型**：`MaskType` 提供 `CUSTOM`、`MOBILE_PHONE`、`EMAIL`、`ID_CARD`、`CAR_LICENSE`、`BANK_CARD`、`CHINESE_NAME`、`PASSWORD`。
- **XSS 过滤扩展**：可通过 `XssServletRequestWrapper` 手动包装请求；如需完全替换过滤器，可先设置 `framework.security.xss.enabled=false` 再注册自定义 `FilterRegistrationBean`，避免重复过滤。

## 相关文档

- [项目总览](../README.md)
- [omega-security-mask-spring-boot-starter 中文文档](omega-security-mask-spring-boot-starter/README.md)
- [omega-security-xss-spring-boot-starter 中文文档](omega-security-xss-spring-boot-starter/README.md)
