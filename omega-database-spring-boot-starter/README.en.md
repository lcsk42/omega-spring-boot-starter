# omega-database-spring-boot-starter

[简体中文](README.md) | English

> The Omega database aggregator, organizing the query core annotations, the MyBatis-Plus implementation, and the MyBatis-Flex implementation as three child modules.

## Overview

`omega-database-spring-boot-starter` is a Maven aggregator (`packaging=pom`) for the database modules. It contains no business code and declares no dependencies on its child modules; it only manages their build. Add the specific child artifact your application needs:

- `omega-database-core-spring-boot-starter`: core module providing `@Query`, `@QueryIgnore`, query type and logical relation enums, database dialect functions, and default P6Spy configuration; it has no Spring auto-configuration.
- `omega-database-mybatis-plus-spring-boot-starter`: MyBatis-Plus implementation with automatic mapper scanning, pagination and full-table update protection plugins, optimistic locking, Snowflake ID generation, field auto-fill, `BaseEnum` type handling, `BaseMapper`/`IService` extensions, page result conversion, and the annotation-driven `QueryWrapperHelper`.
- `omega-database-mybatis-flex-spring-boot-starter`: MyBatis-Flex implementation with automatic mapper scanning, banner suppression by default, and lightweight `BaseMapper`/`IService`/`ServiceImpl` wrappers.

Both ORM implementations transitively depend on the core module. Choose one implementation according to your ORM stack; avoid including both in the same application.

## Modules

| Module | Description |
| --- | --- |
| [omega-database-core-spring-boot-starter](omega-database-core-spring-boot-starter/README.en.md) | Core module: query annotations, query enums, database dialect functions, and P6Spy configuration |
| [omega-database-mybatis-plus-spring-boot-starter](omega-database-mybatis-plus-spring-boot-starter/README.en.md) | MyBatis-Plus implementation: auto-configuration, plugins, enum handler, auto-fill, and query builder helper |
| [omega-database-mybatis-flex-spring-boot-starter](omega-database-mybatis-flex-spring-boot-starter/README.en.md) | MyBatis-Flex implementation: auto-configuration, default YAML, and mapper/service wrappers |

## Requirements

- Java 21
- Spring Boot 3.3.x (the project builds against Spring Boot 3.3.13)
- Maven 3.8+
- The JDBC driver and data source are provided and configured by your application (for example through `spring.datasource.*`)

## Installation

The aggregator's Maven coordinates are `com.lcsk42:omega-database-spring-boot-starter:1.0.0`. It is only used for the aggregate build, and **depending on this POM does not bring in any child module**. Add the concrete module instead:

```xml
<!-- Option 1: MyBatis-Plus (transitively includes omega-database-core-spring-boot-starter) -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-mybatis-plus-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- Option 2: MyBatis-Flex (transitively includes omega-database-core-spring-boot-starter) -->
<!--
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-mybatis-flex-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
-->

<!-- Add the core module only if you need query annotations and core enums without a built-in ORM implementation -->
<!--
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
-->
```

All `omega-database-*` artifacts are listed in `omega-bom-spring-boot-starter`, so you can omit `<version>` after importing the BOM.

## Quick Start

Using the MyBatis-Plus implementation as an example:

1. Add `omega-database-mybatis-plus-spring-boot-starter` and the JDBC driver for your database.
2. Configure the data source and mapper scan package in `application.yml` (`mapper-package` is required because the auto-configuration's `@MapperScan` references that placeholder directly):

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/demo
    username: demo
    password: demo

framework:
  database:
    mybatis-plus:
      mapper-package: com.example.**.mapper
```

3. Auto-configuration handles mapper scanning, plugin assembly, field auto-fill, and related setup; no manual `@Enable*` annotation is required. See the [MyBatis-Plus implementation documentation](omega-database-mybatis-plus-spring-boot-starter/README.en.md) for all properties and usage details.

For MyBatis-Flex, the configuration prefix is `framework.database.mybatis-flex`:

```yaml
framework:
  database:
    mybatis-flex:
      mapper-package: com.example.**.mapper
```

See the [MyBatis-Flex implementation documentation](omega-database-mybatis-flex-spring-boot-starter/README.en.md) for details.

## Choosing an Implementation

| Need | Recommended module |
| --- | --- |
| MyBatis-Plus with pagination, optimistic locking, full-table update protection, enum handling, auto-fill, and `@Query` builder support | `omega-database-mybatis-plus-spring-boot-starter` |
| MyBatis-Flex with automatic mapper scanning and basic mapper/service wrappers | `omega-database-mybatis-flex-spring-boot-starter` |
| Only the core contracts (`@Query`, `@QueryIgnore`, `QueryType`, `LogicalRelation`, `DatabaseType`, etc.) | `omega-database-core-spring-boot-starter` |

The core `@Query` / `@QueryIgnore` annotations are currently consumed by `QueryWrapperHelper` in the MyBatis-Plus implementation. The MyBatis-Flex implementation does not currently include an annotation query parser; queries and pagination use native MyBatis-Flex capabilities.

## Related Documentation

- [Project root README](../README.en.md)
- [Core module omega-database-core-spring-boot-starter](omega-database-core-spring-boot-starter/README.en.md)
- [MyBatis-Plus implementation omega-database-mybatis-plus-spring-boot-starter](omega-database-mybatis-plus-spring-boot-starter/README.en.md)
- [MyBatis-Flex implementation omega-database-mybatis-flex-spring-boot-starter](omega-database-mybatis-flex-spring-boot-starter/README.en.md)
