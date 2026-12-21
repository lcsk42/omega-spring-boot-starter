# omega-database-mybatis-plus-spring-boot-starter

[简体中文](README.md) | English

> The MyBatis-Plus implementation of the Omega database module, providing automatic mapper scanning, pagination/optimistic-locking/full-table-protection plugins, Snowflake IDs, field auto-fill, `BaseEnum` handling, and an annotation-driven query builder.

## Overview

`omega-database-mybatis-plus-spring-boot-starter` is built on MyBatis-Plus 3.5.12 (`mybatis-plus-spring-boot3-starter` and `mybatis-plus-jsqlparser`). On top of the query annotations and enums from `omega-database-core-spring-boot-starter`, it provides ready-to-use MyBatis-Plus auto-configuration.

`MybatisPlusAutoProperties` is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. It sets up mapper scanning, the enum type handler, field auto-fill, the interceptor chain, and the ID generator, and loads `classpath:default-data-mybatis-plus.yml`. It activates as soon as the dependency is added. You must configure `framework.database.mybatis-plus.mapper-package`, because the auto-configuration's `@MapperScan` references that placeholder directly.

## Features

- **Automatic mapper scanning**: scans mapper interfaces through `@MapperScan("${framework.database.mybatis-plus.mapper-package}")`.
- **Unified enum handling**: replaces the MyBatis-Plus default enum type handler with `CompositeBaseEnumTypeHandler`, supporting `BaseEnum`, `IEnum`, and enums with an `@EnumValue` field.
- **Field auto-fill**: `CustomMetaObjectHandler` fills `deleted=false`, `createTime`, and `updateTime` on insert, and `updateTime` on update.
- **Interceptor assembly**: registers the pagination plugin, conditionally adds optimistic locking and full-table update/delete protection plugins, and collects `InnerInterceptor` beans from the context.
- **ID generation**: uses a Snowflake ID generator bound to local host network information by default; supports a custom `IdentifierGenerator`.
- **Mapper and Service extensions**: `BaseMapper` adds batch insert/update and chain query helpers; `IService` and `ServiceImpl` provide lightweight wrappers.
- **Page result conversion**: `PageResults` converts MyBatis-Plus `IPage` into `PageResult`, with record mapping and null-page handling.
- **Annotation-driven queries**: `QueryWrapperHelper` translates the core `@Query` / `@QueryIgnore` annotations and `Sort` into `QueryWrapper`, with SQL injection validation on sort fields.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project builds against Spring Boot 3.3.13)
- MyBatis-Plus 3.5.12 (brought in transitively)
- The JDBC driver and data source are provided and configured by your application (for example through `spring.datasource.*`)

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-mybatis-plus-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module transitively brings in `omega-common-spring-boot-starter`, `omega-database-core-spring-boot-starter`, `mybatis-plus-spring-boot3-starter`, and `mybatis-plus-jsqlparser`.

## Quick Start

Configure the data source and module properties in `application.yml`:

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/demo
    username: demo
    password: demo

framework:
  database:
    mybatis-plus:
      # Required: mapper interface scan package
      mapper-package: com.example.**.mapper
      id-generator:
        type: default
      pagination:
        db-type: mysql
        overflow: false
        max-limit: 500
      optimistic-locker-enabled: true
      block-attack-plugin-enabled: true
```

Define the enum, entity, mapper, and service:

```java
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserStatus implements BaseEnum<Integer> {
    DISABLED(0, "Disabled"),
    ACTIVE(1, "Active");

    private final Integer value;
    private final String description;
}
```

```java
import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.lcsk42.frameworks.starter.database.mybatisplus.mapper.BaseMapper;
import com.lcsk42.frameworks.starter.database.mybatisplus.service.impl.ServiceImpl;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Getter
@Setter
@TableName("sys_user")
public class User {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private String username;

    // BaseEnum fields are read and written by value through CompositeBaseEnumTypeHandler
    private UserStatus status;

    // Works with the default logic-delete setting and CustomMetaObjectHandler
    @TableField(fill = FieldFill.INSERT)
    private Boolean deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;
}

public interface UserMapper extends BaseMapper<User> {
}

@Service
public class UserService extends ServiceImpl<UserMapper, User> {
}
```

Mapper interfaces do not need `@Mapper` individually; any interface under a package matched by `mapper-package` is scanned.

## Usage

### Field Auto-Fill and Logic Delete

The default `CustomMetaObjectHandler` uses MyBatis-Plus strict fill, so it only fills fields whose value is `null` and never overwrites existing values:

- On insert: `deleted` is set to `false`, and `createTime` / `updateTime` are set to the current time.
- On update: `updateTime` is set to the current time.

For this to take effect, entity fields must be annotated with `@TableField(fill = FieldFill.INSERT)` or `@TableField(fill = FieldFill.INSERT_UPDATE)`. The bundled `default-data-mybatis-plus.yml` configures `deleted` as the logic-delete field with delete value `1` and not-deleted value `0`, matching a `Boolean deleted` entity field. Declare your own `MetaObjectHandler` bean to replace the default.

### Enum Handling

`MybatisPlusPropertiesCustomizer` sets `CompositeBaseEnumTypeHandler` as the global MyBatis-Plus enum type handler:

- Enums implementing `BaseEnum` are read and written by `getValue()` through `MybatisBaseEnumTypeHandler`; no extra annotations are needed.
- Enums implementing MyBatis-Plus `IEnum` or declaring a MyBatis-Plus `@EnumValue` field are also handled by `MybatisBaseEnumTypeHandler`.
- Plain enums fall back to MyBatis' default `EnumTypeHandler` (read/write by enum name).
- For numeric values, `MybatisBaseEnumTypeHandler` compares with `BigDecimal` first so mismatched numeric types from the database still match; unknown database values resolve to `null`.

### Annotation-Driven Queries

Build a `QueryWrapper` from the core `@Query` / `@QueryIgnore` annotations:

```java
import com.lcsk42.frameworks.starter.database.core.annotation.Query;
import com.lcsk42.frameworks.starter.database.core.annotation.QueryIgnore;
import com.lcsk42.frameworks.starter.database.core.enums.LogicalRelation;
import com.lcsk42.frameworks.starter.database.core.enums.QueryType;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UserQuery {

    // No @Query: equality by default, field name converted to snake_case
    private String username;

    @Query(type = QueryType.GE)
    private Integer minAge;

    // (username LIKE ? AND nickname LIKE ?)
    @Query(columns = {"username", "nickname"}, type = QueryType.LIKE,
            logicalRelation = LogicalRelation.AND)
    private String keyword;

    @Query(type = QueryType.BETWEEN)
    private Integer[] ageRange;

    @Query(type = QueryType.IN)
    private java.util.List<Long> ids;

    @QueryIgnore
    private String traceId;
}
```

```java
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lcsk42.frameworks.starter.convention.model.response.PageResult;
import com.lcsk42.frameworks.starter.database.mybatisplus.model.page.PageResults;
import com.lcsk42.frameworks.starter.database.mybatisplus.util.QueryWrapperHelper;
import org.springframework.data.domain.Sort;

UserQuery query = new UserQuery();
query.setUsername("alice");
query.setMinAge(20);
query.setKeyword("ab");

QueryWrapper<User> wrapper = QueryWrapperHelper.build(
        query, Sort.by(Sort.Direction.DESC, "createTime"));

Page<User> page = userMapper.selectPage(new Page<>(1, 10), wrapper);
PageResult<UserVO> result = PageResults.of(page, UserVO::from);
```

`QueryWrapperHelper` details:

- `build(query)` / `build(query, Sort)` return an empty `QueryWrapper` when `query` is `null`; `build(query, fields, queryWrapper)` accepts an explicit field list and appends to an existing `QueryWrapper`.
- Empty field values (`ObjectUtils.isEmpty`, including `null`, empty strings, empty collections/arrays) are skipped; therefore `IS_NULL` / `IS_NOT_NULL` also require a non-empty field value (for example `Boolean.TRUE`) to trigger the condition.
- Fields annotated with `@QueryIgnore` are ignored; fields without `@Query` become equality conditions with the field name converted to snake_case.
- When `@Query.columns` is empty, the snake_case field name is used; a single column is used as-is; multiple columns are combined according to `logicalRelation` (`AND` wraps an AND group; other values are joined with OR).
- Condition groups for each field are combined with `queryWrapper.and(..., q -> consumers.forEach(q::or))`.
- `BETWEEN` requires an array or collection of length 2, otherwise validation fails; `IN` / `NOT_IN` require a non-empty value. Exceptions during condition building are logged and the field is skipped.
- `Sort` properties are converted to snake_case column names and checked with `SqlInjectionUtils.check`; SQL injection keywords raise `IllegalStateException("排序字段包含无效字符")`.
- Helpers: `toUnderlineCase` converts camelCase to snake_case, `isArray` checks arrays, and `sort(queryWrapper, sort)` appends sorting to an existing `QueryWrapper`.

### Pagination, Optimistic Locking, and Full-Table Protection

- **Pagination**: `PaginationInnerInterceptor` is registered by default using `framework.database.mybatis-plus.pagination.*`: `db-type` (auto-detected when null), `overflow`, and `max-limit` (default `-1`, unlimited).
- **Optimistic locking**: when `optimistic-locker-enabled=true`, `OptimisticLockerInnerInterceptor` is added; use a `@Version` field in entities as usual in MyBatis-Plus.
- **Full-table update/delete protection**: `block-attack-plugin-enabled` defaults to `true` and adds `BlockAttackInnerInterceptor`.
- **Custom inner interceptors**: `InnerInterceptor` beans in the context are automatically added when the default `MybatisPlusInterceptor` is built, before the built-in plugins above.

### ID Generator

`framework.database.mybatis-plus.id-generator.type` controls ID generation:

- `default` (the default): registers `DefaultIdentifierGenerator(NetworkUtil.getLocalhost())`, a Snowflake generator bound to local host network information; used when entity IDs use `IdType.ASSIGN_ID`.
- `custom`: does not create a default generator; the application must provide an `IdentifierGenerator` bean (implementing `nextId(Object entity)`), otherwise startup fails with `NoSuchBeanDefinitionException`.

### Page Result Conversion and Base Extensions

```java
PageResult<User> pageResult = PageResults.of(page);              // Direct conversion
PageResult<UserVO> voPage = PageResults.of(page, UserVO::from);  // Map records
// When page is null, returns a PageResult with total=0 and empty records
```

- `PageResults.of` preserves `current`, `size`, `total`, and `records` from the MyBatis-Plus `IPage`.
- The custom `BaseMapper<T>` extends MyBatis-Plus `BaseMapper<T>` and adds `insertBatch` (`Db.saveBatch`), `updateBatchById` (`Db.updateBatchById`), `query()`, `lambdaQuery()`, `lambdaQuery(entity)`, `update()`, `lambdaUpdate()`, and `currentEntityClass()`.
- `IService<T>` and `ServiceImpl<M, T>` extend their MyBatis-Plus counterparts and expose standard service methods.

## Configuration Reference

`MybatisPlusProperties` binds the prefix `framework.database.mybatis-plus`:

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.database.mybatis-plus.mapper-package` | `String` | none | Mapper interface scan package, required, e.g. `com.example.**.mapper` |
| `framework.database.mybatis-plus.id-generator.type` | `MyBatisPlusIdGeneratorType` | `default` | ID generator type: `default` or `custom` |
| `framework.database.mybatis-plus.pagination.db-type` | `DbType` | none | Pagination database type; auto-detected when empty |
| `framework.database.mybatis-plus.pagination.overflow` | `boolean` | `false` | Whether to handle page-number overflow |
| `framework.database.mybatis-plus.pagination.max-limit` | `Long` | `-1` | Per-page row limit; `-1` means unlimited |
| `framework.database.mybatis-plus.optimistic-locker-enabled` | `boolean` | `false` | Enables the optimistic locking plugin |
| `framework.database.mybatis-plus.block-attack-plugin-enabled` | `boolean` | `true` | Enables the full-table update/delete protection plugin |

Native MyBatis-Plus defaults provided by `default-data-mybatis-plus.yml` (overridable):

| Property | Default | Description |
| --- | --- | --- |
| `mybatis-plus.check-config-location` | `true` | Checks MyBatis XML config locations at startup |
| `mybatis-plus.global-config.db-config.logic-delete-field` | `deleted` | Global logic-delete field |
| `mybatis-plus.global-config.db-config.logic-delete-value` | `1` | Logic-delete value |
| `mybatis-plus.global-config.db-config.logic-not-delete-value` | `0` | Not-deleted value |
| `mybatis-plus.configuration.map-underscore-to-camel-case` | `true` | Snake-case to camel-case mapping |
| `mybatis-plus.configuration.auto-mapping-unknown-column-behavior` | `NONE` | Unknown column/property mapping behavior |
| `mybatis-plus.configuration.log-impl` | `org.apache.ibatis.logging.nologging.NoLoggingImpl` | Disables MyBatis' own logging so P6Spy is the SQL log source |

The core module ships `spy.properties` (MyBatis-Plus log format, filters out `SELECT 1`, and enables slow SQL detection at a 2-second threshold). To use it, enable the P6Spy driver and configure the datasource URL in your application according to P6Spy conventions.

## Extension and Customization

- Custom field filling: declare your own `MetaObjectHandler` bean to replace `CustomMetaObjectHandler`.
- Custom interceptor chain: declare your own `MybatisPlusInterceptor` bean to replace the default assembly; to only add plugins, declare `InnerInterceptor` beans for automatic collection.
- Custom ID generation: set `id-generator.type` to `custom` and provide an `IdentifierGenerator` bean; alternatively, declaring an `IdentifierGenerator` bean in any mode causes the default generator to be skipped due to `@ConditionalOnMissingBean`.
- Extend query conditions: call `QueryWrapperHelper.build(query, fields, queryWrapper)` to specify a field subset, or use MyBatis-Plus `QueryWrapper` / `LambdaQueryWrapper` directly.
- Override enum handling: the default global enum handler is set through `MybatisPlusPropertiesCustomizer`; register your own handler or `MybatisPlusPropertiesCustomizer` per MyBatis-Plus conventions if needed.

## Related Documentation

- [Project root README](../../README.en.md)
- [Database aggregator omega-database-spring-boot-starter](../README.en.md)
- [Database core module omega-database-core-spring-boot-starter](../omega-database-core-spring-boot-starter/README.en.md)
- [MyBatis-Flex implementation omega-database-mybatis-flex-spring-boot-starter](../omega-database-mybatis-flex-spring-boot-starter/README.en.md)
- [Conventions module omega-convention-spring-boot-starter](../../omega-convention-spring-boot-starter/README.en.md)
