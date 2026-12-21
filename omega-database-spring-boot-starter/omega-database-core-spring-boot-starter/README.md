# omega-database-core-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 数据库核心模块，提供 `@Query` / `@QueryIgnore` 查询注解、查询类型与逻辑关系枚举、数据库方言函数接口以及 P6Spy 默认配置。

## 简介

`omega-database-core-spring-boot-starter` 是数据库模块的契约与基础库，不包含 Spring 自动配置，也不提供 `framework.*` 配置属性。它将查询条件描述与数据库方言能力沉淀为可复用的注解与枚举，供上层 ORM 实现（当前为 `omega-database-mybatis-plus-spring-boot-starter` 中的 `QueryWrapperHelper`）解析使用。

模块同时传递引入 `omega-core`、`omega-convention`、`spring-data-commons`、`hibernate-validator` 与 `p6spy`，并在类路径根目录提供 `spy.properties` 默认 P6Spy 配置。由于没有自动配置类，引入依赖后无需也不会触发任何自动装配。

## 功能特性

- `@Query` 字段注解：声明列名、查询类型与多列逻辑关系，字段值为空时自动跳过。
- `@QueryIgnore` 字段注解：显式忽略某个字段，不参与查询条件构建。
- `QueryType`：覆盖等值、比较、范围、模糊、集合包含与空值判断共 14 种查询类型。
- `LogicalRelation`：定义 `AND`、`OR`、`NOT` 三种多列逻辑关系（`@Query` 默认值为 `OR`）。
- `DatabaseType` 与 `ISqlFunction`：按数据库类型生成方言化的 `find_in_set` 表达式，内置 MySQL 与 PostgreSQL。
- `spy.properties`：开箱默认的 P6Spy 配置，采用 MyBatis-Plus 日志格式并启用慢 SQL 检测。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- Maven 3.8+
- 通常作为 `omega-database-mybatis-plus-spring-boot-starter` 或 `omega-database-mybatis-flex-spring-boot-starter` 的传递依赖使用

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如果只需要注解与核心枚举，可单独引入本模块；需要直接使用查询构建能力时，请引入 [MyBatis-Plus 实现模块](../omega-database-mybatis-plus-spring-boot-starter/README.md)（其中已传递包含本模块）。

## 快速开始

本模块无需配置即可使用。在查询 DTO 中通过注解声明查询语义：

```java
import com.lcsk42.frameworks.starter.database.core.annotation.Query;
import com.lcsk42.frameworks.starter.database.core.annotation.QueryIgnore;
import com.lcsk42.frameworks.starter.database.core.enums.LogicalRelation;
import com.lcsk42.frameworks.starter.database.core.enums.QueryType;

public class UserQuery {

    // 未标注 @Query 的字段由 QueryWrapperHelper 默认按等值查询处理（字段名转下划线）
    private String username;

    // 大于等于 min_age
    @Query(type = QueryType.GE)
    private Integer minAge;

    // 多列 AND 模糊匹配：(username LIKE ? AND nickname LIKE ?)
    @Query(columns = {"username", "nickname"}, type = QueryType.LIKE,
            logicalRelation = LogicalRelation.AND)
    private String keyword;

    // 范围查询，值需为长度为 2 的数组或集合
    @Query(type = QueryType.BETWEEN)
    private Integer[] ageRange;

    // 不参与查询条件构建
    @QueryIgnore
    private String traceId;
}
```

在 MyBatis-Plus 实现中配合 `QueryWrapperHelper` 使用：

```java
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lcsk42.frameworks.starter.database.mybatisplus.util.QueryWrapperHelper;
import org.springframework.data.domain.Sort;

QueryWrapper<User> wrapper = QueryWrapperHelper.build(
        query, Sort.by(Sort.Direction.DESC, "createTime"));
```

> 注意：核心模块自身不会解析这些注解。当前只有 MyBatis-Plus 实现的 `QueryWrapperHelper` 负责将其转换为 `QueryWrapper`；MyBatis-Flex 实现不包含对应解析器。

## 使用示例

### @Query 注解属性

| 属性 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `columns` | `String[]` | `{}` | 数据库列名。为空时取字段名并转换为下划线命名；长度为 1 时使用指定列名；长度大于 1 时多列之间按 `logicalRelation` 组合 |
| `type` | `QueryType` | `EQ` | 查询类型 |
| `logicalRelation` | `LogicalRelation` | `OR` | 多列查询时的逻辑关系，仅当 `columns` 长度大于 1 时生效 |

`@QueryIgnore` 无属性，标注在字段上后 `QueryWrapperHelper` 会跳过该字段。

### QueryType 查询类型

| 枚举值 | 生成的查询语义 |
| --- | --- |
| `EQ` | `column = value` |
| `NE` | `column != value` |
| `GT` | `column > value` |
| `GE` | `column >= value` |
| `LT` | `column < value` |
| `LE` | `column <= value` |
| `BETWEEN` | `column BETWEEN a AND b`，值必须为长度为 2 的数组或集合 |
| `LIKE` | `column LIKE '%value%'` |
| `LIKE_LEFT` | `column LIKE '%value'` |
| `LIKE_RIGHT` | `column LIKE 'value%'` |
| `IN` | `column IN (...)`，值可为数组或集合 |
| `NOT_IN` | `column NOT IN (...)`，值可为数组或集合 |
| `IS_NULL` | `column IS NULL` |
| `IS_NOT_NULL` | `column IS NOT NULL` |

### LogicalRelation 逻辑关系

`LogicalRelation` 定义了 `AND`、`OR`、`NOT`。在 MyBatis-Plus 的 `QueryWrapperHelper` 中，目前仅对 `AND` 做特殊处理（多列条件包裹为 AND 组合），其余值均按 `OR` 语义拼接，`NOT` 尚未被单独实现。使用多列 `AND` 时可参考上方 `keyword` 字段示例。

### DatabaseType 与方言函数

`DatabaseType` 实现 `ISqlFunction` 接口，用于按数据库类型生成方言 SQL：

```java
import com.lcsk42.frameworks.starter.database.core.enums.DatabaseType;

DatabaseType type = DatabaseType.from("mysql"); // 忽略大小写；未知类型返回 null
String expression = type.findInSet(1, "tags");
```

| 枚举值 | 数据库标识 | `findInSet(1, "tags")` 输出 |
| --- | --- | --- |
| `MYSQL` | `MySQL` | `find_in_set('1', tags) <> 0` |
| `POSTGRE_SQL` | `PostgreSQL` | `(select position(',1,' in ','||tags||',')) <> 0` |

`DatabaseType.from(String database)` 按 `database` 标识忽略大小写匹配，未匹配时返回 `null`。`ISqlFunction` 仅定义了 `String findInSet(Serializable value, String set)` 方法，便于扩展其它方言函数实现。

### P6Spy 默认配置

核心模块在类路径根目录提供 `spy.properties`，主要配置为：

| 配置项 | 值 | 说明 |
| --- | --- | --- |
| `modulelist` | `com.baomidou.mybatisplus.extension.p6spy.MybatisPlusLogFactory,com.p6spy.engine.outage.P6OutageFactory` | 使用 MyBatis-Plus 日志工厂与 P6Spy 慢 SQL 检测模块 |
| `dateformat` | `yyyy-MM-dd'T'HH:mm:ss.SSSZ` | 日志时间格式 |
| `appender` | `com.baomidou.mybatisplus.extension.p6spy.StdoutLogger` | 输出到标准输出 |
| `logMessageFormat` | `com.baomidou.mybatisplus.extension.p6spy.P6SpyLogger` | 使用 MyBatis-Plus P6Spy 日志格式 |
| `filter` / `exclude` | `true` / `SELECT 1` | 开启过滤并排除 `SELECT 1` |
| `outagedetection` / `outagedetectioninterval` | `true` / `2` | 开启慢 SQL 检测，阈值为 2 秒 |

该文件仅在业务工程实际启用 P6Spy（例如数据源使用 P6Spy 驱动）时生效；采用 JPA/MyBatis 等其他日志方案时可按需覆盖或忽略。MyBatis-Plus 实现的默认 YAML 将 MyBatis 自身日志实现设为 `NoLoggingImpl`，以便由 P6Spy 统一输出 SQL。

## 配置项

本模块不提供 `@ConfigurationProperties` 或自动配置，没有 `framework.*` 配置项。随包提供的 P6Spy 配置键见上方 [P6Spy 默认配置](#p6spy-默认配置) 表格；业务工程可在自己的 `spy.properties` 中覆盖。

## 扩展与自定义

- 自定义查询类型组合：在 MyBatis-Plus 实现中可使用 `QueryWrapperHelper.build(query, fields, queryWrapper)` 传入自定义字段列表，或直接使用 MyBatis-Plus 原生 `QueryWrapper`。
- 自定义方言函数：实现 `ISqlFunction` 接口并在业务侧使用；若需新增数据库类型，可在核心模块扩展 `DatabaseType` 枚举或使用独立的方言工具类。
- 自定义 SQL 日志：通过业务工程 classpath 下的 `spy.properties` 调整 P6Spy 行为，或关闭 P6Spy 驱动并使用 MyBatis / 日志框架配置。

## 相关文档

- [项目根 README](../../README.md)
- [数据库聚合模块 omega-database-spring-boot-starter](../README.md)
- [MyBatis-Plus 实现 omega-database-mybatis-plus-spring-boot-starter](../omega-database-mybatis-plus-spring-boot-starter/README.md)
- [MyBatis-Flex 实现 omega-database-mybatis-flex-spring-boot-starter](../omega-database-mybatis-flex-spring-boot-starter/README.md)
