# omega-test-spring-boot-starter

[简体中文](README.md) | English

> Testing support module of Omega, bringing in Spring Boot test dependencies (JUnit 5, AssertJ, Mockito, and more).

## Overview

`omega-test-spring-boot-starter` provides a single testing dependency entry point for business projects. It contains no business source code, auto-configuration classes, or resource files; it simply transitively brings in `spring-boot-starter-test` through Maven, which supplies JUnit 5, AssertJ, Mockito, Spring Test, and related testing capabilities.

## Features

- Depends on `spring-boot-starter-test`, providing JUnit Jupiter, AssertJ, Mockito, and other common testing frameworks.
- Contains no `src/main/java` sources or `src/main/resources` files and does not participate in auto-configuration.
- The module's own `OmegaTestStarterTest` verifies that JUnit 5, AssertJ, and Mockito are available in tests.

## Requirements

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-test-spring-boot-starter</artifactId>
    <version>1.0.0</version>
    <scope>test</scope>
</dependency>
```

> The `spring-boot-starter-test` dependency declared in this module's POM has no explicit `scope` (so it defaults to compile scope). In business projects, declare this starter with `<scope>test</scope>` as shown above to keep test dependencies out of the runtime classpath.

## Quick Start

No configuration or activation is required after adding the dependency. Write JUnit 5 tests under `src/test/java` and use `mock()`, `when()`, `assertThat()`, and the other APIs directly.

## Usage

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

## Configuration Reference

This module has no auto-configuration and defines no configuration properties or `default-*.yml`; no `application.yml` settings are required.

## Related Documentation

- [Project Overview](../README.en.md)
- [omega-bom-spring-boot-starter](../omega-bom-spring-boot-starter/README.en.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.en.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
