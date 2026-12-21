# omega-bom-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega Starter BOM，通过 `dependencyManagement` 统一管理全部 Omega Starter 的版本。

## 简介

`omega-bom-spring-boot-starter` 是一个仅包含 `dependencyManagement` 的 BOM（`packaging` 为 `pom`，无父 POM），用于统一管理 Omega 各 Starter 的版本。BOM 自身不包含 Java 代码、资源文件或自动配置，也不引入任何运行期依赖。

BOM 中所有受管依赖的版本均为 `${revision}`，当前为 `1.0.0`。版本号通过 `flatten-maven-plugin`（`resolveCiFriendliesOnly` 模式）在构建时解析为扁平化 POM 中的具体版本。

## 模块组成

BOM 管理以下 34 个 Omega Starter 构件：

- **基础**：`omega-core-spring-boot-starter`、`omega-convention-spring-boot-starter`、`omega-i18n-spring-boot-starter`、`omega-design-pattern-spring-boot-starter`、`omega-common-spring-boot-starter`
- **JSON**：`omega-json-core-spring-boot-starter`、`omega-json-jackson-spring-boot-starter`
- **缓存**：`omega-cache-core-spring-boot-starter`、`omega-cache-redisson-spring-boot-starter`
- **文档与 Web**：`omega-api-doc-spring-boot-starter`、`omega-web-spring-boot-starter`
- **文件**：`omega-file-core-spring-boot-starter`、`omega-file-aws-spring-boot-starter`、`omega-file-aliyun-spring-boot-starter`、`omega-file-local-spring-boot-starter`、`omega-file-sftp-spring-boot-starter`
- **数据库**：`omega-database-core-spring-boot-starter`、`omega-database-mybatis-plus-spring-boot-starter`、`omega-database-mybatis-flex-spring-boot-starter`
- **消息队列**：`omega-mq-rocket-spring-boot-starter`
- **Excel**：`omega-excel-fesod-sheet-spring-boot-starter`
- **日志**：`omega-log-core-spring-boot-starter`、`omega-log-aop-spring-boot-starter`、`omega-log-interceptor-spring-boot-starter`
- **幂等/网关/限流**：`omega-idempotent-spring-boot-starter`、`omega-gateway-spring-boot-starter`、`omega-rate-limiter-spring-boot-starter`
- **邮件与 WebSocket**：`omega-message-mail-spring-boot-starter`、`omega-message-websocket-spring-boot-starter`
- **安全**：`omega-security-mask-spring-boot-starter`、`omega-security-xss-spring-boot-starter`
- **测试**：`omega-test-spring-boot-starter`
- **加解密**：`omega-crypto-core-spring-boot-starter`、`omega-crypto-api-spring-boot-starter`

> BOM 仅列出具体的 Starter 构件，未包含 `cache`、`crypto`、`database`、`excel`、`file`、`json`、`log`、`message`、`mq`、`security` 等聚合 POM。

## 环境要求

BOM 本身没有运行时要求。使用其管理的模块时需满足：

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## 引入依赖

在业务项目的 `dependencyManagement` 中导入 BOM：

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>com.lcsk42</groupId>
            <artifactId>omega-bom-spring-boot-starter</artifactId>
            <version>1.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

## 快速开始

导入 BOM 后，业务项目在声明依赖时无需再指定版本：

```xml
<dependencies>
    <dependency>
        <groupId>com.lcsk42</groupId>
        <artifactId>omega-core-spring-boot-starter</artifactId>
    </dependency>
    <dependency>
        <groupId>com.lcsk42</groupId>
        <artifactId>omega-test-spring-boot-starter</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

Omega 内部构建时，`omega-dependencies` 已通过 `scope=import` 导入本 BOM，因此各子模块无需重复导入。

## 配置项

本模块是纯 BOM，不包含自动配置与配置属性，无需在 `application.yml` 中配置。

## 扩展与自定义

- 如业务项目需要覆盖某个 Omega Starter 的版本，可在项目自身的 `dependencyManagement` 中显式声明该依赖及版本。
- 未列入本 BOM 的聚合 POM 需要在使用时显式指定版本。
- 版本号 `${revision}` 需在 `omega-dependencies/pom.xml` 与本模块 `pom.xml` 两处同步维护。

## 相关文档

- [项目总览](../README.md)
- [omega-dependencies](../omega-dependencies/README.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
- [omega-i18n-spring-boot-starter](../omega-i18n-spring-boot-starter/README.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.md)
