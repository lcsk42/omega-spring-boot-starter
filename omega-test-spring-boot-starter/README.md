# omega-test-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 测试支持模块，统一引入 Spring Boot 测试依赖（JUnit 5、AssertJ、Mockito 等）。

## 简介

`omega-test-spring-boot-starter` 是 Omega 的测试支持模块，用于为业务项目提供统一的测试依赖入口。模块没有业务源码、自动配置类或配置文件，仅通过 Maven 依赖传递 `spring-boot-starter-test`，从而带来 JUnit 5、AssertJ、Mockito、Spring Test 等测试能力。

## 功能特性

- 依赖 `spring-boot-starter-test`，提供 JUnit Jupiter、AssertJ、Mockito 等常用测试框架。
- 不包含 `src/main/java` 源码与 `src/main/resources` 资源，不参与自动配置。
- 模块自身通过 `OmegaTestStarterTest` 验证 JUnit 5、AssertJ 与 Mockito 可在测试中使用。

## 环境要求

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-test-spring-boot-starter</artifactId>
    <version>1.0.0</version>
    <scope>test</scope>
</dependency>
```

> 本模块 POM 中声明的 `spring-boot-starter-test` 未显式指定 `scope`（默认 compile 范围）。在业务项目中建议如上以 `test` 范围引入本 Starter，避免测试依赖进入运行时类路径。

## 快速开始

添加依赖后无需任何配置或启用操作，直接在 `src/test/java` 中编写 JUnit 5 测试即可使用 `mock()`、`when()`、`assertThat()` 等 API。

## 使用示例

```java
class OmegaTestStarterTest {

    interface Collaborator {
        String value();
    }

    @Test
    void providesJunitAssertJAndMockitoForConsumers() {
        Collaborator collaborator = mock(Collaborator.class);
        when(collaborator.value()).thenReturn("omega");
        assertThat(collaborator.value()).isEqualTo("omega");
    }
}
```

## 配置项

本模块没有自动配置，也没有配置属性或 `default-*.yml`，无需在 `application.yml` 中配置。

## 相关文档

- [项目总览](../README.md)
- [omega-bom-spring-boot-starter](../omega-bom-spring-boot-starter/README.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
