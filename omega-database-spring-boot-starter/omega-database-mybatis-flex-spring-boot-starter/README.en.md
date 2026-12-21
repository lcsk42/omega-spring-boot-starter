# omega-database-mybatis-flex-spring-boot-starter

[简体中文](README.md) | English

> The MyBatis-Flex implementation of the Omega database module, providing automatic mapper scanning, banner suppression by default, and lightweight `BaseMapper` / `IService` / `ServiceImpl` wrappers.

## Overview

`omega-database-mybatis-flex-spring-boot-starter` is built on MyBatis-Flex 1.11.4 (`mybatis-flex-spring-boot3-starter`) and transitively depends on `omega-database-core-spring-boot-starter`. It offers base wrappers consistent with the MyBatis-Plus implementation, with a deliberately smaller auto-configuration scope.

`MyBatisFlexAutoConfiguration` is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. It runs `@MapperScan` using `framework.database.mybatis-flex.mapper-package`, enables `MybatisFlexProperties`, and loads `classpath:default-data-mybatis-flex.yml` (which disables the MyBatis-Flex startup banner). It activates automatically after adding the dependency; `mapper-package` is required.

Scope notes:

- This module does not auto-configure pagination/optimistic-locking/full-table-protection interceptor beans, field auto-fill, a custom `IdentifierGenerator`, or an enum type handler like the MyBatis-Plus implementation.
- The core module's `@Query` / `@QueryIgnore` annotations are not wired to a parser in this module; build queries using native MyBatis-Flex APIs.
- Pagination, logic delete, multi-tenancy, auditing, and similar features follow MyBatis-Flex and `mybatis-flex-spring-boot3-starter` native configuration.

## Features

- **Automatic mapper scanning**: scans mapper interfaces through `@MapperScan("${framework.database.mybatis-flex.mapper-package}")`.
- **Default YAML**: `default-data-mybatis-flex.yml` sets `mybatis-flex.global-config.print-banner` to `false`, keeping startup output consistent with other Omega starters.
- **Mapper extension**: `BaseMapper<T>` extends `com.mybatisflex.core.BaseMapper<T>`.
- **Service extensions**: `IService<T>` and `ServiceImpl<M, T>` extend MyBatis-Flex's service interface and implementation.
- **Inherited core capabilities**: depends on `omega-database-core-spring-boot-starter` (query annotations, enums, and `spy.properties`) and declares `mybatis-flex-processor` in `provided` scope.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project builds against Spring Boot 3.3.13)
- MyBatis-Flex 1.11.4 (brought in transitively)
- The JDBC driver and data source are provided and configured by your application (for example through `spring.datasource.*`)

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-mybatis-flex-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module transitively brings in `omega-database-core-spring-boot-starter` and `mybatis-flex-spring-boot3-starter`. The pom also declares `mybatis-flex-processor` with `provided` scope; if your application uses APT to generate `TableDef` classes, configure that annotation processor in your own build.

## Quick Start

Configure the data source and mapper scan package in `application.yml` (`mapper-package` is required because the auto-configuration's `@MapperScan` references the placeholder directly):

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/demo
    username: demo
    password: demo

framework:
  database:
    mybatis-flex:
      mapper-package: com.example.**.mapper
```

Define the entity, mapper, and service:

```java
import com.lcsk42.frameworks.starter.database.mybatisflex.mapper.BaseMapper;
import com.lcsk42.frameworks.starter.database.mybatisflex.service.impl.ServiceImpl;
import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import com.mybatisflex.annotation.Table;
import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Service;

@Getter
@Setter
@Table("sys_user")
public class User {

    @Id(keyType = KeyType.Auto)
    private Long id;

    private String username;

    private Integer status;
}

public interface UserMapper extends BaseMapper<User> {
}

@Service
public class UserService extends ServiceImpl<UserMapper, User> {
}
```

Mapper interfaces under a package matched by `mapper-package` are scanned automatically; no `@Mapper` annotation is required.

## Usage

### Queries and Pagination

Use native MyBatis-Flex `QueryWrapper` and mapper methods directly:

```java
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;

QueryWrapper query = QueryWrapper.create()
        .eq("status", 1);

List<User> users = userMapper.selectListByQuery(query);
User user = userMapper.selectOneById(1L);
Page<User> page = userMapper.paginate(Page.of(1, 10), query);
```

You can also use standard service methods on `ServiceImpl` (inherited from MyBatis-Flex) for CRUD operations.

### Default YAML Configuration

The module ships:

```yaml
mybatis-flex:
  global-config:
    print-banner: false
```

This disables the MyBatis-Flex startup banner and can be overridden in `application.yml`.

## Configuration Reference

`MybatisFlexProperties` binds the prefix `framework.database.mybatis-flex`:

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.database.mybatis-flex.mapper-package` | `String` | none | Mapper interface scan package, required, e.g. `com.example.**.mapper` |
| `framework.database.mybatis-flex.pagination.db-type` | `com.mybatisflex.core.dialect.DbType` | none | Pagination database type; bound, but not currently read by the auto-configuration |
| `framework.database.mybatis-flex.pagination.overflow` | `boolean` | `false` | Page overflow handling; bound, but not currently read by the auto-configuration |
| `framework.database.mybatis-flex.pagination.max-limit` | `Long` | `-1` | Per-page row limit; bound, but not currently read by the auto-configuration |

The bundled default YAML provides:

| Property | Default | Description |
| --- | --- | --- |
| `mybatis-flex.global-config.print-banner` | `false` | Disables the MyBatis-Flex startup banner |

> Note: `MybatisFlexProperties` also declares the constant `ID_GENERATOR_TYPE` (`framework.database.mybatis-flex.id-generator.type`), but the class has no corresponding property field and no auto-configuration bean binds it, so the key currently has no effect. The `pagination.*` fields are likewise only bound and are not turned into interceptors or pagination settings by this module; pagination follows MyBatis-Flex's native defaults.

## Extension and Customization

- For other MyBatis-Flex features (pagination, logic delete, multi-tenancy, auditing, custom key generators, and so on), configure them using MyBatis-Flex and `mybatis-flex-spring-boot3-starter` native properties or beans.
- To manage mapper scanning yourself, exclude or remove `MyBatisFlexAutoConfiguration` and declare `@MapperScan` on your application class instead.
- This module's `BaseMapper`, `IService`, and `ServiceImpl` are thin inheritance wrappers; application code can also use the native MyBatis-Flex interfaces and classes directly.
- If you need query building from the core `@Query` annotations, implement your own helper modeled on `QueryWrapperHelper` from the MyBatis-Plus implementation, or use native MyBatis-Flex `QueryWrapper`.
- When using MyBatis-Flex APT to generate `TableDef` classes, add and configure the `mybatis-flex-processor` annotation processor in your application build.

## Related Documentation

- [Project root README](../../README.en.md)
- [Database aggregator omega-database-spring-boot-starter](../README.en.md)
- [Database core module omega-database-core-spring-boot-starter](../omega-database-core-spring-boot-starter/README.en.md)
- [MyBatis-Plus implementation omega-database-mybatis-plus-spring-boot-starter](../omega-database-mybatis-plus-spring-boot-starter/README.en.md)
