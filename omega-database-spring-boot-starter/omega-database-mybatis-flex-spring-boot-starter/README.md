# omega-database-mybatis-flex-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 数据库模块的 MyBatis-Flex 实现，提供自动 Mapper 扫描、默认 Banner 关闭配置与 `BaseMapper` / `IService` / `ServiceImpl` 轻量封装。

## 简介

`omega-database-mybatis-flex-spring-boot-starter` 基于 MyBatis-Flex 1.11.4（`mybatis-flex-spring-boot3-starter`），并传递依赖 `omega-database-core-spring-boot-starter`。它提供与 MyBatis-Plus 实现风格一致的基础封装，但自动配置范围更精简。

自动配置类 `MyBatisFlexAutoConfiguration` 已登记在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中，职责包括：根据 `framework.database.mybatis-flex.mapper-package` 执行 `@MapperScan`、绑定 `MybatisFlexProperties`、加载 `classpath:default-data-mybatis-flex.yml`（关闭 MyBatis-Flex 启动 Banner）。引入依赖后自动生效，使用前必须配置 `mapper-package`。

当前实现范围说明：

- 未提供类似 MyBatis-Plus 实现的分页/乐观锁/防全表更新拦截器 Bean、字段自动填充、自定义 `IdentifierGenerator` 或枚举类型处理器自动配置。
- 核心模块的 `@Query` / `@QueryIgnore` 注解并未在本模块中接入解析器，仍需按 MyBatis-Flex 原生方式构建查询。
- 分页、逻辑删除、多租户、审计等能力直接遵循 MyBatis-Flex 与 `mybatis-flex-spring-boot3-starter` 的原生配置。

## 功能特性

- **自动 Mapper 扫描**：通过 `@MapperScan("${framework.database.mybatis-flex.mapper-package}")` 扫描 Mapper 接口。
- **默认 YAML**：`default-data-mybatis-flex.yml` 将 `mybatis-flex.global-config.print-banner` 设为 `false`，保持与其它 Omega Starter 一致的启动输出风格。
- **Mapper 扩展**：`BaseMapper<T>` 继承 `com.mybatisflex.core.BaseMapper<T>`。
- **Service 扩展**：`IService<T>` 与 `ServiceImpl<M, T>` 分别继承 MyBatis-Flex 的 Service 接口与实现。
- **核心能力传递**：通过依赖引入 `omega-database-core-spring-boot-starter`（查询注解、枚举与 `spy.properties`），以及 MyBatis-Flex 注解处理器（`provided` 作用域）。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- MyBatis-Flex 1.11.4（由本模块传递引入）
- 数据库 JDBC 驱动与数据源由业务工程自行引入和配置（如 `spring.datasource.*`）

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-mybatis-flex-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

本模块传递引入 `omega-database-core-spring-boot-starter` 与 `mybatis-flex-spring-boot3-starter`；pom 中还以 `provided` 作用域声明了 `mybatis-flex-processor`，业务工程如需使用 APT 生成 `TableDef`，请自行在构建中配置该注解处理器。

## 快速开始

在 `application.yml` 中配置数据源与 Mapper 扫描包（`mapper-package` 为必填项，自动配置中的 `@MapperScan` 直接引用该占位符）：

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

定义实体、Mapper 与 Service：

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

Mapper 接口位于 `mapper-package` 匹配的包下即可被自动扫描，无需手动添加 `@Mapper`。

## 使用示例

### 查询与分页

直接使用 MyBatis-Flex 原生 `QueryWrapper` 与 Mapper 方法：

```java
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.query.QueryWrapper;

QueryWrapper query = QueryWrapper.create()
        .eq("status", 1);

List<User> users = userMapper.selectListByQuery(query);
User user = userMapper.selectOneById(1L);
Page<User> page = userMapper.paginate(Page.of(1, 10), query);
```

也可以使用 `ServiceImpl` 提供的标准 Service 方法（继承自 MyBatis-Flex）完成增删改查。

### 默认 YAML 配置

模块随包提供：

```yaml
mybatis-flex:
  global-config:
    print-banner: false
```

该默认配置会关闭 MyBatis-Flex 启动 Banner，可在 `application.yml` 中覆盖。

## 配置项

`MybatisFlexProperties` 绑定前缀 `framework.database.mybatis-flex`：

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.database.mybatis-flex.mapper-package` | `String` | 无 | Mapper 接口扫描包，必填，例如 `com.example.**.mapper` |
| `framework.database.mybatis-flex.pagination.db-type` | `com.mybatisflex.core.dialect.DbType` | 无 | 分页数据库类型；属性已绑定，但当前自动配置类未读取该值 |
| `framework.database.mybatis-flex.pagination.overflow` | `boolean` | `false` | 页码溢出处理；属性已绑定，但当前自动配置类未读取该值 |
| `framework.database.mybatis-flex.pagination.max-limit` | `Long` | `-1` | 单页最大条数限制；属性已绑定，但当前自动配置类未读取该值 |

内置默认 YAML 提供：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `mybatis-flex.global-config.print-banner` | `false` | 关闭 MyBatis-Flex 启动 Banner |

> 说明：`MybatisFlexProperties` 中还声明了常量 `ID_GENERATOR_TYPE`（值为 `framework.database.mybatis-flex.id-generator.type`），但当前类没有对应的属性字段，也没有绑定该配置的自动配置 Bean，因此该键目前不产生效果。`pagination.*` 字段同样仅完成属性绑定，未在本模块中转换为拦截器或分页配置，分页行为遵循 MyBatis-Flex 自身默认机制。

## 扩展与自定义

- 需要自定义其它 MyBatis-Flex 能力（如分页、逻辑删除、多租户、审计、自定义 Key 生成器等）时，按 MyBatis-Flex 及 `mybatis-flex-spring-boot3-starter` 原生方式声明配置或 Bean。
- 如需自行控制 Mapper 扫描，可移除或排除 `MyBatisFlexAutoConfiguration`，改为在启动类上使用 `@MapperScan`。
- 本模块的 `BaseMapper`、`IService`、`ServiceImpl` 仅做类型继承封装，业务代码也可以直接使用 MyBatis-Flex 原生接口与类。
- 若需要基于核心模块 `@Query` 注解的查询构建能力，可参考 MyBatis-Plus 实现中的 `QueryWrapperHelper` 自行实现，或使用 MyBatis-Flex 原生 `QueryWrapper`。
- 使用 MyBatis-Flex APT 生成 `TableDef` 时，在业务工程中引入并配置 `mybatis-flex-processor` 注解处理器。

## 相关文档

- [项目根 README](../../README.md)
- [数据库聚合模块 omega-database-spring-boot-starter](../README.md)
- [数据库核心模块 omega-database-core-spring-boot-starter](../omega-database-core-spring-boot-starter/README.md)
- [MyBatis-Plus 实现 omega-database-mybatis-plus-spring-boot-starter](../omega-database-mybatis-plus-spring-boot-starter/README.md)
