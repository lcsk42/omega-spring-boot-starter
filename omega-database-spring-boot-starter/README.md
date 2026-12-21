# omega-database-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 数据库模块聚合工程，统一组织查询核心注解、MyBatis-Plus 实现与 MyBatis-Flex 实现三个子模块。

## 简介

`omega-database-spring-boot-starter` 是数据库能力模块的 Maven 聚合工程（`packaging=pom`），本身不包含业务代码，也不声明对子模块的依赖，仅负责统一构建与管理下列子模块。实际使用时请根据技术栈直接引入具体子模块。

- `omega-database-core-spring-boot-starter`：核心模块，提供 `@Query`、`@QueryIgnore`、查询类型与逻辑关系枚举、数据库类型方言函数以及 P6Spy 默认配置；该模块没有 Spring 自动配置。
- `omega-database-mybatis-plus-spring-boot-starter`：MyBatis-Plus 实现，提供自动 Mapper 扫描、分页与防全表更新插件、乐观锁、雪花 ID 生成、字段自动填充、`BaseEnum` 枚举类型处理器、`BaseMapper`/`IService` 扩展、分页结果转换与注解驱动的 `QueryWrapperHelper`。
- `omega-database-mybatis-flex-spring-boot-starter`：MyBatis-Flex 实现，提供自动 Mapper 扫描、默认 Banner 关闭配置以及 `BaseMapper`/`IService`/`ServiceImpl` 轻量封装。

MyBatis-Plus 与 MyBatis-Flex 两个实现模块均已传递依赖核心模块，请按项目 ORM 技术栈二选一引入，不建议在同一应用中同时引入两个实现。

## 模块组成

| 模块 | 说明 |
| --- | --- |
| [omega-database-core-spring-boot-starter](omega-database-core-spring-boot-starter/README.md) | 核心模块：查询注解、查询枚举、数据库方言函数与 P6Spy 配置 |
| [omega-database-mybatis-plus-spring-boot-starter](omega-database-mybatis-plus-spring-boot-starter/README.md) | MyBatis-Plus 实现：自动配置、插件、枚举处理器、自动填充、查询构建助手 |
| [omega-database-mybatis-flex-spring-boot-starter](omega-database-mybatis-flex-spring-boot-starter/README.md) | MyBatis-Flex 实现：自动配置、默认 YAML 与 Mapper/Service 封装 |

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- Maven 3.8+
- 数据库 JDBC 驱动与数据源由业务工程自行引入和配置（如 `spring.datasource.*`）

## 引入依赖

聚合工程自身的 Maven 坐标为 `com.lcsk42:omega-database-spring-boot-starter:1.0.0`，它只用于聚合构建，**依赖该 POM 不会自动引入任何子模块**。请按需引入具体模块：

```xml
<!-- 方案一：MyBatis-Plus（已传递引入 omega-database-core-spring-boot-starter） -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-mybatis-plus-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- 方案二：MyBatis-Flex（已传递引入 omega-database-core-spring-boot-starter） -->
<!--
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-mybatis-flex-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
-->

<!-- 仅需查询注解与核心枚举、不使用内置 ORM 实现时引入核心模块 -->
<!--
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-database-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
-->
```

所有 `omega-database-*` 构件均已登记在 `omega-bom-spring-boot-starter` 中，导入 BOM 后可省略 `<version>`。

## 快速开始

以 MyBatis-Plus 实现为例：

1. 引入 `omega-database-mybatis-plus-spring-boot-starter` 及对应数据库驱动。
2. 在 `application.yml` 中配置数据源与 Mapper 扫描包（`mapper-package` 为必填项，自动配置中的 `@MapperScan` 直接引用该占位符）：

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

3. 自动配置会完成 Mapper 扫描、插件装配与字段填充等初始化，无需手动添加 `@Enable*` 注解。其余配置项与使用方式见 [MyBatis-Plus 实现文档](omega-database-mybatis-plus-spring-boot-starter/README.md)。

如果选择 MyBatis-Flex，配置前缀为 `framework.database.mybatis-flex`：

```yaml
framework:
  database:
    mybatis-flex:
      mapper-package: com.example.**.mapper
```

详见 [MyBatis-Flex 实现文档](omega-database-mybatis-flex-spring-boot-starter/README.md)。

## 选型说明

| 需求 | 推荐模块 |
| --- | --- |
| 使用 MyBatis-Plus，需要分页、乐观锁、防全表更新、枚举类型处理、自动填充与 `@Query` 查询构建 | `omega-database-mybatis-plus-spring-boot-starter` |
| 使用 MyBatis-Flex，需要自动 Mapper 扫描与基础 Mapper/Service 封装 | `omega-database-mybatis-flex-spring-boot-starter` |
| 仅复用 `@Query`、`@QueryIgnore`、`QueryType`、`LogicalRelation`、`DatabaseType` 等核心契约 | `omega-database-core-spring-boot-starter` |

核心模块的 `@Query` / `@QueryIgnore` 注解当前由 MyBatis-Plus 实现中的 `QueryWrapperHelper` 解析；MyBatis-Flex 实现目前不包含对应的查询注解解析器，查询与分页直接使用 MyBatis-Flex 原生能力。

## 相关文档

- [项目根 README](../README.md)
- [核心模块 omega-database-core-spring-boot-starter](omega-database-core-spring-boot-starter/README.md)
- [MyBatis-Plus 实现 omega-database-mybatis-plus-spring-boot-starter](omega-database-mybatis-plus-spring-boot-starter/README.md)
- [MyBatis-Flex 实现 omega-database-mybatis-flex-spring-boot-starter](omega-database-mybatis-flex-spring-boot-starter/README.md)
