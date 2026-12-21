# omega-dependencies

[English](README.en.md) | 简体中文

> Omega 内部父 POM 与依赖版本管理模块，集中管理核心框架、第三方库与 Maven 插件版本。

## 简介

`omega-dependencies` 是整个仓库的父 POM（`packaging` 为 `pom`，无父 POM），同时承担依赖与插件版本治理职责。仓库根 POM `omega-spring-boot-starter` 通过 `<relativePath>./omega-dependencies</relativePath>` 继承它，各 Starter 模块再继承根 POM。本模块不包含 Java 代码、资源文件、自动配置或运行期逻辑。

主要职责：

1. 维护 `${revision}`（当前 `1.0.0`）以及 Spring Boot、Spring Cloud 等第三方组件的版本属性。
2. 在 `dependencyManagement` 中导入 Spring Boot `3.3.13`、Spring Cloud `2023.0.6`、Spring Cloud Alibaba `2023.0.3.2` 以及 `omega-bom-spring-boot-starter`，并统一管理常用第三方依赖的版本。
3. 在 `pluginManagement` 中统一 Maven 编译、打包、测试、格式化等插件版本。

## 模块组成

### 版本属性

| 类别 | 属性与版本 |
| --- | --- |
| 项目 | `revision=1.0.0` |
| 核心框架 | `spring-boot.version=3.3.13`、`spring-cloud.version=2023.0.6`、`spring-cloud-alibaba.version=2023.0.3.2` |
| 工具库 | `transmittable-thread-local.version=2.14.5`、`commons-collections4.version=4.5.0`、`commons-io.version=2.19.0`、`commons-text.version=1.14.0`、`uap-java.version=1.6.1`、`guava.version=33.6.0-jre`、`ip2region.version=3.3.6`、`jjwt.version=0.12.6` |
| 数据库 | `mybatis-plus.version=3.5.12`、`mybatis-flex.version=1.11.4`、`shardingsphere.version=5.4.1`、`p6spy.version=3.9.1` |
| 缓存与消息 | `redisson.version=3.50.0`、`caffeine.version=3.2.2`、`rocketmq-spring-boot-starter.version=2.3.1` |
| 文件存储 | `jsch.version=2.27.2`、`s3.version=2.32.24`、`aliyun-sdk-oss.version=3.18.3` |
| API 文档与 Excel | `knife4j-openapi3.version=4.5.0`、`knife4j-gateway.version=4.5.0`、`springdoc-openapi.version=2.3.0`、`swagger-annotations-jakarta.version=2.2.19`、`fastexcel.version=1.3.0`、`fesod-sheet.version=2.1.0-incubating` |
| Maven 插件 | `flatten.version=1.7.0`、`maven-compiler.version=3.11.0`、`maven-common-plugin.version=3.3.1`、`git-commit-id-maven-plugin.version=9.0.2`、`spotless.version=3.12.0` |

> 属性中还定义了 `mybatis-spring-boot-starter.version=3.0.4`，当前未在 `dependencyManagement` 中引用。

### dependencyManagement

- **导入的 BOM**：`spring-boot-dependencies`、`spring-cloud-dependencies`、`spring-cloud-alibaba-dependencies`、`omega-bom-spring-boot-starter`，以及 `mybatis-plus-bom`。
- **工具库**：`transmittable-thread-local`、`commons-collections4`、`commons-io`、`commons-text`、`uap-java`、`guava`、`mica-ip2region`、`jjwt`。
- **数据库**：`mybatis-flex-spring-boot3-starter`、`mybatis-flex-processor`、`shardingsphere-jdbc-core`、`p6spy`。
- **缓存与消息**：`redisson-spring-boot-starter`、`caffeine`、`rocketmq-spring-boot-starter`。
- **文件存储**：`jsch`、`s3`、`aliyun-sdk-oss`。
- **API 文档与 Excel**：`knife4j-openapi3-jakarta-spring-boot-starter`、`knife4j-gateway-spring-boot-starter`、`springdoc-openapi-starter-webmvc-api`、`swagger-annotations-jakarta`、`fastexcel`、`fesod-sheet`。

### pluginManagement

| 插件 | 版本 |
| --- | --- |
| `flatten-maven-plugin` | `${flatten.version}`（1.7.0） |
| `maven-compiler-plugin` | `${maven-compiler.version}`（3.11.0） |
| `spring-boot-maven-plugin`、`maven-surefire-plugin`、`maven-failsafe-plugin` | `${maven-common-plugin.version}`（3.3.1） |
| `git-commit-id-maven-plugin` | `${git-commit-id-maven-plugin.version}`（9.0.2） |
| `spotless-maven-plugin` | `${spotless.version}`（3.12.0） |

## 环境要求

- JDK 21（根 POM 设置 `java.version=21`）
- Spring Boot 3.3.x（由本模块统一导入 `3.3.13`）
- Maven 3.x

## 引入依赖

作为父 POM 继承（推荐用于 Omega 内部模块及需要复用插件管理的项目）：

```xml
<parent>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-dependencies</artifactId>
    <version>1.0.0</version>
</parent>
```

> 仓库根 POM 实际使用 `<version>${revision}</version>` 并通过 `<relativePath>./omega-dependencies</relativePath>` 引用本地父 POM。

也可以仅导入其 `dependencyManagement`（不会继承 `pluginManagement`）：

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>com.lcsk42</groupId>
            <artifactId>omega-dependencies</artifactId>
            <version>1.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

## 快速开始

继承或导入后，声明受管依赖时无需指定版本：

```xml
<dependencies>
    <dependency>
        <groupId>com.lcsk42</groupId>
        <artifactId>omega-core-spring-boot-starter</artifactId>
    </dependency>
    <dependency>
        <groupId>com.google.guava</groupId>
        <artifactId>guava</artifactId>
    </dependency>
    <dependency>
        <groupId>org.redisson</groupId>
        <artifactId>redisson-spring-boot-starter</artifactId>
    </dependency>
</dependencies>
```

Omega Starter 的版本由本模块导入的 `omega-bom-spring-boot-starter` 统一提供；`guava`、`redisson-spring-boot-starter` 等第三方版本由本模块直接管理。

## 配置项

本模块是父 POM 与版本管理模块，不包含运行期代码、自动配置与配置属性，无需在 `application.yml` 中配置。

## 扩展与自定义

- 新增或升级第三方依赖时，在 `<properties>` 中定义版本属性，并在 `dependencyManagement` 中补充对应条目；插件版本则在 `pluginManagement` 中维护。
- 新增 Omega Starter 时，需同步加入 `omega-bom-spring-boot-starter` 的 `dependencyManagement` 与根 POM 的 `<modules>`。
- 版本号 `${revision}` 在 `omega-dependencies/pom.xml` 与 `omega-bom-spring-boot-starter/pom.xml` 两处独立声明（后者不继承本 POM），升级版本时需同时修改。

## 相关文档

- [项目总览](../README.md)
- [omega-bom-spring-boot-starter](../omega-bom-spring-boot-starter/README.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.md)
