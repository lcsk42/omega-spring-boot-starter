# omega-database-core-spring-boot-starter

[简体中文](README.md) | English

> Core of the Omega database module, providing the `@Query` / `@QueryIgnore` annotations, query type and logical relation enums, a database dialect function interface, and default P6Spy configuration.

## Overview

`omega-database-core-spring-boot-starter` is the contract and foundation library of the database module. It contains no Spring auto-configuration and no `framework.*` configuration properties. It captures query-condition descriptions and database dialect capabilities as reusable annotations and enums for upper ORM implementations to consume (currently `QueryWrapperHelper` in `omega-database-mybatis-plus-spring-boot-starter`).

The module transitively brings in `omega-core`, `omega-convention`, `spring-data-commons`, `hibernate-validator`, and `p6spy`, and ships a default `spy.properties` at the classpath root. Because it has no auto-configuration class, adding the dependency does not trigger any auto-wiring.

## Features

- `@Query` field annotation: declares columns, query type, and multi-column logical relation; empty field values are skipped.
- `@QueryIgnore` field annotation: explicitly excludes a field from query condition building.
- `QueryType`: 14 query types covering equality, comparison, ranges, fuzzy matching, collection membership, and null checks.
- `LogicalRelation`: defines `AND`, `OR`, and `NOT` for multi-column conditions (`@Query` defaults to `OR`).
- `DatabaseType` and `ISqlFunction`: generate dialect-specific `find_in_set` expressions, with MySQL and PostgreSQL built in.
- `spy.properties`: ready-to-use P6Spy configuration using MyBatis-Plus log formatting and slow SQL detection.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project builds against Spring Boot 3.3.13)
- Maven 3.8+
- Normally consumed transitively via `omega-database-mybatis-plus-spring-boot-starter` or `omega-database-mybatis-flex-spring-boot-starter`

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

Add this module alone if you only need the annotations and core enums. To build queries directly, add the [MyBatis-Plus implementation module](../omega-database-mybatis-plus-spring-boot-starter/README.en.md), which includes this module transitively.

## Quick Start

No configuration is needed. Declare query semantics on a query DTO with annotations:

```java
import com.lcsk42.frameworks.starter.database.core.annotation.Query;
import com.lcsk42.frameworks.starter.database.core.annotation.QueryIgnore;
import com.lcsk42.frameworks.starter.database.core.enums.LogicalRelation;
import com.lcsk42.frameworks.starter.database.core.enums.QueryType;

public class UserQuery {

    // Fields without @Query are handled as equality conditions by QueryWrapperHelper (camelCase to snake_case)
    private String username;

    // Greater than or equal to min_age
    @Query(type = QueryType.GE)
    private Integer minAge;

    // Multi-column AND fuzzy match: (username LIKE ? AND nickname LIKE ?)
    @Query(columns = {"username", "nickname"}, type = QueryType.LIKE,
            logicalRelation = LogicalRelation.AND)
    private String keyword;

    // Range query; the value must be an array or collection of length 2
    @Query(type = QueryType.BETWEEN)
    private Integer[] ageRange;

    // Ignored when building query conditions
    @QueryIgnore
    private String traceId;
}
```

Use it with `QueryWrapperHelper` in the MyBatis-Plus implementation:

```java
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lcsk42.frameworks.starter.database.mybatisplus.util.QueryWrapperHelper;
import org.springframework.data.domain.Sort;

QueryWrapper<User> wrapper = QueryWrapperHelper.build(
        query, Sort.by(Sort.Direction.DESC, "createTime"));
```

> Note: the core module does not parse these annotations itself. Currently only `QueryWrapperHelper` in the MyBatis-Plus implementation translates them into a `QueryWrapper`; the MyBatis-Flex implementation has no corresponding parser.

## Usage

### @Query Attributes

| Attribute | Type | Default | Description |
| --- | --- | --- | --- |
| `columns` | `String[]` | `{}` | Database column names. When empty, the field name is converted to snake_case; a single entry is used as-is; multiple entries are combined according to `logicalRelation` |
| `type` | `QueryType` | `EQ` | Query type |
| `logicalRelation` | `LogicalRelation` | `OR` | Logical relation for multi-column queries; only effective when `columns` has more than one entry |

`@QueryIgnore` has no attributes; when placed on a field, `QueryWrapperHelper` skips that field.

### QueryType Values

| Enum value | Generated condition |
| --- | --- |
| `EQ` | `column = value` |
| `NE` | `column != value` |
| `GT` | `column > value` |
| `GE` | `column >= value` |
| `LT` | `column < value` |
| `LE` | `column <= value` |
| `BETWEEN` | `column BETWEEN a AND b`; the value must be an array or collection of length 2 |
| `LIKE` | `column LIKE '%value%'` |
| `LIKE_LEFT` | `column LIKE '%value'` |
| `LIKE_RIGHT` | `column LIKE 'value%'` |
| `IN` | `column IN (...)`; the value may be an array or collection |
| `NOT_IN` | `column NOT IN (...)`; the value may be an array or collection |
| `IS_NULL` | `column IS NULL` |
| `IS_NOT_NULL` | `column IS NOT NULL` |

### LogicalRelation

`LogicalRelation` defines `AND`, `OR`, and `NOT`. In the MyBatis-Plus `QueryWrapperHelper`, only `AND` is currently special-cased (multiple column conditions are wrapped as an AND group); all other values are joined with `OR` semantics, so `NOT` is not yet implemented separately. See the `keyword` field above for a multi-column `AND` example.

### DatabaseType and Dialect Functions

`DatabaseType` implements `ISqlFunction` to generate dialect-specific SQL:

```java
import com.lcsk42.frameworks.starter.database.core.enums.DatabaseType;

DatabaseType type = DatabaseType.from("mysql"); // Case-insensitive; returns null for unknown types
String expression = type.findInSet(1, "tags");
```

| Enum value | Database identifier | Output of `findInSet(1, "tags")` |
| --- | --- | --- |
| `MYSQL` | `MySQL` | `find_in_set('1', tags) <> 0` |
| `POSTGRE_SQL` | `PostgreSQL` | `(select position(',1,' in ','||tags||',')) <> 0` |

`DatabaseType.from(String database)` matches the `database` identifier case-insensitively and returns `null` when nothing matches. `ISqlFunction` only declares `String findInSet(Serializable value, String set)` and is easy to extend for other dialect functions.

### Default P6Spy Configuration

The core module provides `spy.properties` at the classpath root with these main settings:

| Property | Value | Description |
| --- | --- | --- |
| `modulelist` | `com.baomidou.mybatisplus.extension.p6spy.MybatisPlusLogFactory,com.p6spy.engine.outage.P6OutageFactory` | Uses the MyBatis-Plus log factory and the P6Spy outage module |
| `dateformat` | `yyyy-MM-dd'T'HH:mm:ss.SSSZ` | Log timestamp format |
| `appender` | `com.baomidou.mybatisplus.extension.p6spy.StdoutLogger` | Writes to standard output |
| `logMessageFormat` | `com.baomidou.mybatisplus.extension.p6spy.P6SpyLogger` | Uses the MyBatis-Plus P6Spy log format |
| `filter` / `exclude` | `true` / `SELECT 1` | Enables filtering and excludes `SELECT 1` |
| `outagedetection` / `outagedetectioninterval` | `true` / `2` | Enables slow SQL detection with a 2-second threshold |

This file only takes effect when the application actually enables P6Spy (for example, by using the P6Spy JDBC driver). The MyBatis-Plus default YAML sets MyBatis' own log implementation to `NoLoggingImpl` so P6Spy can be the single SQL log source.

## Configuration Reference

This module provides no `@ConfigurationProperties` or auto-configuration and has no `framework.*` properties. See the [Default P6Spy Configuration](#default-p6spy-configuration) table above for the bundled P6Spy keys; override them with your own `spy.properties` on the application classpath when needed.

## Extension and Customization

- Custom query condition composition: in the MyBatis-Plus implementation, use `QueryWrapperHelper.build(query, fields, queryWrapper)` with your own field list, or use MyBatis-Plus `QueryWrapper` directly.
- Custom dialect functions: implement `ISqlFunction` and use it in your application; to add a database type, extend the `DatabaseType` enum in the core module or use a standalone dialect utility.
- Custom SQL logging: adjust P6Spy behavior through your application's `spy.properties`, or disable the P6Spy driver and configure MyBatis / your logging framework instead.

## Related Documentation

- [Project root README](../../README.en.md)
- [Database aggregator omega-database-spring-boot-starter](../README.en.md)
- [MyBatis-Plus implementation omega-database-mybatis-plus-spring-boot-starter](../omega-database-mybatis-plus-spring-boot-starter/README.en.md)
- [MyBatis-Flex implementation omega-database-mybatis-flex-spring-boot-starter](../omega-database-mybatis-flex-spring-boot-starter/README.en.md)
