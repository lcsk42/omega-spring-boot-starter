# omega-database-mybatis-plus-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 数据库模块的 MyBatis-Plus 实现，提供自动 Mapper 扫描、分页/乐观锁/防全表更新插件、雪花 ID、字段自动填充、`BaseEnum` 枚举处理器与注解驱动的查询构建助手。

## 简介

`omega-database-mybatis-plus-spring-boot-starter` 基于 MyBatis-Plus 3.5.12（`mybatis-plus-spring-boot3-starter` 与 `mybatis-plus-jsqlparser`），在 `omega-database-core-spring-boot-starter` 的查询注解与枚举基础上，提供一套开箱即用的 MyBatis-Plus 自动配置。

自动配置类 `MybatisPlusAutoProperties` 已登记在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中，负责注册 Mapper 扫描、枚举类型处理器、字段自动填充、拦截器链与 ID 生成器，并加载 `classpath:default-data-mybatis-plus.yml` 默认配置。引入依赖后自动生效；使用前必须配置 `framework.database.mybatis-plus.mapper-package`，因为自动配置中的 `@MapperScan` 直接引用该占位符。

## 功能特性

- **自动 Mapper 扫描**：通过 `@MapperScan("${framework.database.mybatis-plus.mapper-package}")` 扫描指定包下的 Mapper 接口。
- **统一枚举处理器**：将 MyBatis-Plus 默认枚举处理器替换为 `CompositeBaseEnumTypeHandler`，自动支持 `BaseEnum`、`IEnum` 与带 `@EnumValue` 字段的枚举。
- **字段自动填充**：`CustomMetaObjectHandler` 在插入时填充 `deleted=false`、`createTime`、`updateTime`，更新时填充 `updateTime`。
- **拦截器装配**：自动添加分页插件，按需添加乐观锁与防全表更新/删除插件，并收集容器中的 `InnerInterceptor` Bean。
- **ID 生成器**：默认使用绑定本机网络信息的雪花 ID 生成器；支持切换为自定义 `IdentifierGenerator`。
- **Mapper 与 Service 扩展**：`BaseMapper` 提供批量插入/更新与链式查询方法；`IService`、`ServiceImpl` 提供轻量封装。
- **分页结果转换**：`PageResults` 将 MyBatis-Plus `IPage` 转换为 `PageResult`，支持记录类型转换与空分页处理。
- **注解驱动查询**：`QueryWrapperHelper` 解析核心模块的 `@Query`、`@QueryIgnore` 注解与 `Sort` 排序，内置排序字段 SQL 注入检查。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- MyBatis-Plus 3.5.12（由本模块传递引入）
- 数据库 JDBC 驱动与数据源由业务工程自行引入和配置（如 `spring.datasource.*`）

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-mybatis-plus-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

本模块传递引入 `omega-common-spring-boot-starter`、`omega-database-core-spring-boot-starter`、`mybatis-plus-spring-boot3-starter` 与 `mybatis-plus-jsqlparser`。

## 快速开始

在 `application.yml` 中配置数据源与模块属性：

```yaml
spring:
  datasource:
    url: jdbc:mysql://127.0.0.1:3306/demo
    username: demo
    password: demo

framework:
  database:
    mybatis-plus:
      # 必填：Mapper 接口扫描包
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

定义枚举、实体、Mapper 与 Service：

```java
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum UserStatus implements BaseEnum<Integer> {
    DISABLED(0, "禁用"),
    ACTIVE(1, "启用");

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

    // BaseEnum 由 CompositeBaseEnumTypeHandler 自动按 value 读写
    private UserStatus status;

    // 配合默认逻辑删除字段配置与 CustomMetaObjectHandler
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

Mapper 接口无需逐个添加 `@Mapper`，只要位于 `mapper-package` 匹配的包下即可被扫描。

## 使用示例

### 字段自动填充与逻辑删除

默认的 `CustomMetaObjectHandler` 使用 MyBatis-Plus 严格填充（`strictFill`），仅填充值为 `null` 的字段，不会覆盖已有值：

- 插入时：`deleted` 填充 `false`，`createTime` 与 `updateTime` 填充当前时间。
- 更新时：`updateTime` 填充当前时间。

实际生效需要实体字段标注 `@TableField(fill = FieldFill.INSERT)` 或 `@TableField(fill = FieldFill.INSERT_UPDATE)`。内置 `default-data-mybatis-plus.yml` 同时配置了逻辑删除字段 `deleted`（删除值 `1`、未删除值 `0`），实体中使用 `Boolean deleted` 即可与框架默认约定衔接。可声明自己的 `MetaObjectHandler` Bean 覆盖默认实现。

### 枚举类型处理

`MybatisPlusPropertiesCustomizer` 将 MyBatis-Plus 默认枚举处理器设置为 `CompositeBaseEnumTypeHandler`：

- 实现 `BaseEnum` 的枚举由 `MybatisBaseEnumTypeHandler` 按 `getValue()` 读写；无需额外标注。
- 实现 MyBatis-Plus `IEnum` 或字段标注 MyBatis-Plus `@EnumValue` 的枚举同样由 `MybatisBaseEnumTypeHandler` 处理。
- 普通枚举回退到 MyBatis 默认的 `EnumTypeHandler`（按枚举名读写）。
- 数值比较时 `MybatisBaseEnumTypeHandler` 会先用 `BigDecimal` 比较，避免数据库返回类型与 Java 值类型不一致导致匹配失败；未匹配到任何枚举常量时返回 `null`。

### 注解驱动查询

使用核心模块的 `@Query` / `@QueryIgnore` 构建 `QueryWrapper`：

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

    // 未标注 @Query：默认等值查询，字段名转下划线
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

`QueryWrapperHelper` 的行为细节：

- `build(query)` / `build(query, Sort)` 在 `query` 为 `null` 时返回空 `QueryWrapper`；`build(query, fields, queryWrapper)` 可指定参与解析的字段列表并追加到已有 `QueryWrapper`。
- 字段值为空（`ObjectUtils.isEmpty`，包括 `null`、空字符串、空集合/数组）时跳过该字段；因此 `IS_NULL` / `IS_NOT_NULL` 类型也需要为字段提供一个非空值（例如 `Boolean.TRUE`）才能触发条件。
- 标注 `@QueryIgnore` 的字段直接忽略；未标注 `@Query` 的字段按等值查询处理，列名为字段名转下划线。
- `@Query.columns` 为空时同样使用字段名转下划线；单列时直接使用该列名；多列时按 `logicalRelation` 组合（`AND` 包裹为 AND 组，其余按 OR 拼接）。
- 每个字段生成的条件组之间通过 `queryWrapper.and(..., q -> consumers.forEach(q::or))` 组合。
- `BETWEEN` 要求数组或集合长度为 2，否则校验失败；`IN` / `NOT_IN` 要求值非空。条件解析异常会被记录日志并跳过该字段。
- `Sort` 中的属性名会转换为下划线列名，并通过 `SqlInjectionUtils.check` 检查；命中 SQL 注入关键字时抛出 `IllegalStateException("排序字段包含无效字符")`。
- 工具方法：`toUnderlineCase` 做驼峰转下划线，`isArray` 判断数组，`sort(queryWrapper, sort)` 直接向已有 `QueryWrapper` 追加排序。

### 分页、乐观锁与防全表更新

- **分页**：默认注册 `PaginationInnerInterceptor`，使用 `framework.database.mybatis-plus.pagination.*` 中的 `db-type`（为空时自动识别）、`overflow`、`max-limit`（默认 `-1` 表示不限）。
- **乐观锁**：`optimistic-locker-enabled=true` 时追加 `OptimisticLockerInnerInterceptor`，实体中按 MyBatis-Plus 约定使用 `@Version` 字段。
- **防全表更新与删除**：`block-attack-plugin-enabled` 默认 `true`，追加 `BlockAttackInnerInterceptor`。
- **自定义内部拦截器**：容器中声明的 `InnerInterceptor` Bean 会在默认装配时被自动加入 `MybatisPlusInterceptor`，且优先于上述内置插件加入。

### ID 生成器

`framework.database.mybatis-plus.id-generator.type` 控制 ID 生成器：

- `default`（默认）：注册 `DefaultIdentifierGenerator(NetworkUtil.getLocalhost())`，即绑定本机网络信息的雪花算法生成器；实体主键使用 `IdType.ASSIGN_ID` 时生效。
- `custom`：不创建默认生成器，必须由业务工程提供 `IdentifierGenerator` Bean（实现 `nextId(Object entity)`），否则启动时抛出 `NoSuchBeanDefinitionException`。

### 分页结果转换与基础扩展

```java
PageResult<User> pageResult = PageResults.of(page);              // 直接转换
PageResult<UserVO> voPage = PageResults.of(page, UserVO::from);  // 记录转换
// page 为 null 时返回 total=0、records 为空列表的 PageResult
```

- `PageResults.of` 保留 MyBatis-Plus `IPage` 的 `current`、`size`、`total` 与 `records`。
- 自定义 `BaseMapper<T>` 继承 MyBatis-Plus `BaseMapper<T>` 并额外提供 `insertBatch`（`Db.saveBatch`）、`updateBatchById`（`Db.updateBatchById`）、`query()`、`lambdaQuery()`、`lambdaQuery(entity)`、`update()`、`lambdaUpdate()` 与 `currentEntityClass()`。
- `IService<T>` 与 `ServiceImpl<M, T>` 分别继承 MyBatis-Plus 对应类型，可直接使用标准 Service 方法。

## 配置项

`MybatisPlusProperties` 绑定前缀 `framework.database.mybatis-plus`：

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.database.mybatis-plus.mapper-package` | `String` | 无 | Mapper 接口扫描包，必填，例如 `com.example.**.mapper` |
| `framework.database.mybatis-plus.id-generator.type` | `MyBatisPlusIdGeneratorType` | `default` | ID 生成器类型，可选 `default`、`custom` |
| `framework.database.mybatis-plus.pagination.db-type` | `DbType` | 无 | 分页数据库类型，为空时由分页插件自动识别 |
| `framework.database.mybatis-plus.pagination.overflow` | `boolean` | `false` | 页码溢出时是否处理 |
| `framework.database.mybatis-plus.pagination.max-limit` | `Long` | `-1` | 单页最大条数限制，`-1` 表示不限制 |
| `framework.database.mybatis-plus.optimistic-locker-enabled` | `boolean` | `false` | 是否启用乐观锁插件 |
| `framework.database.mybatis-plus.block-attack-plugin-enabled` | `boolean` | `true` | 是否启用防全表更新与删除插件 |

`default-data-mybatis-plus.yml` 提供的 MyBatis-Plus 原生默认值（可覆盖）：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `mybatis-plus.check-config-location` | `true` | 启动时检查 MyBatis XML 配置文件位置 |
| `mybatis-plus.global-config.db-config.logic-delete-field` | `deleted` | 全局逻辑删除字段 |
| `mybatis-plus.global-config.db-config.logic-delete-value` | `1` | 逻辑删除值 |
| `mybatis-plus.global-config.db-config.logic-not-delete-value` | `0` | 未删除值 |
| `mybatis-plus.configuration.map-underscore-to-camel-case` | `true` | 下划线转驼峰映射 |
| `mybatis-plus.configuration.auto-mapping-unknown-column-behavior` | `NONE` | 未知列/属性映射策略 |
| `mybatis-plus.configuration.log-impl` | `org.apache.ibatis.logging.nologging.NoLoggingImpl` | 关闭 MyBatis 自身日志，交由 P6Spy 输出 SQL |

核心模块随包提供了 `spy.properties`（MyBatis-Plus 日志格式、白名单过滤 `SELECT 1`、慢 SQL 检测阈值 2 秒）。如需使用，请在业务工程中按 P6Spy 方式启用驱动并配置数据源 URL。

## 扩展与自定义

- 自定义字段填充：声明自己的 `MetaObjectHandler` Bean 覆盖 `CustomMetaObjectHandler`。
- 自定义拦截器链：声明自己的 `MybatisPlusInterceptor` Bean 覆盖默认装配；仅需追加插件时，声明 `InnerInterceptor` Bean 即可被自动收集。
- 自定义 ID 生成：将 `id-generator.type` 设为 `custom` 并提供 `IdentifierGenerator` Bean；或在任意模式下直接声明 `IdentifierGenerator` Bean，默认生成器会因 `@ConditionalOnMissingBean` 而跳过。
- 扩展查询条件：使用 `QueryWrapperHelper.build(query, fields, queryWrapper)` 指定字段子集，或直接使用 MyBatis-Plus 原生 `QueryWrapper`/`LambdaQueryWrapper`。
- 覆盖枚举处理器：默认通过 `MybatisPlusPropertiesCustomizer` 设置全局枚举处理器，如需自定义可按 MyBatis-Plus 方式注册自己的处理器或 `MybatisPlusPropertiesCustomizer`。

## 相关文档

- [项目根 README](../../README.md)
- [数据库聚合模块 omega-database-spring-boot-starter](../README.md)
- [数据库核心模块 omega-database-core-spring-boot-starter](../omega-database-core-spring-boot-starter/README.md)
- [MyBatis-Flex 实现 omega-database-mybatis-flex-spring-boot-starter](../omega-database-mybatis-flex-spring-boot-starter/README.md)
- [工程规约模块 omega-convention-spring-boot-starter](../../omega-convention-spring-boot-starter/README.md)
