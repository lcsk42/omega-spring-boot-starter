# omega-mq-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 消息队列聚合模块，用于聚合管理不同消息中间件的实现子模块。

## 简介

`omega-mq-spring-boot-starter` 是 Omega Starter 体系中的消息队列（MQ）聚合模块，打包方式为 `pom`，不包含 Java 代码、自动配置或配置属性，仅用于聚合消息队列相关实现子模块并作为它们的父模块统一构建。

当前仓库中该聚合模块仅包含 RocketMQ 实现子模块。业务项目需要使用消息队列能力时，应直接引入具体子模块，而不是将本聚合模块作为依赖引入。

## 模块组成

| 模块 | 打包方式 | 说明 |
| --- | --- | --- |
| [omega-mq-rocket-spring-boot-starter](./omega-mq-rocket-spring-boot-starter/README.md) | jar | 基于 RocketMQ 的通用同步发送模板、消息包装、延迟等级以及命名规范工具 |

## 环境要求

- Java 21
- Maven 3.x
- Spring Boot 3.3.x（由 `omega-dependencies` 统一管理，当前构建版本为 3.3.13）
- 使用 RocketMQ 子模块时，需要可用的 RocketMQ NameServer 与 Broker

## 引入依赖

由于本模块的 `packaging` 为 `pom`，不能直接作为 jar 依赖引入。请按需引入具体子模块，例如：

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-mq-rocket-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如需统一管理 Omega 模块版本，也可以先导入 `omega-bom-spring-boot-starter`（版本同为 `1.0.0`），再省略子模块依赖中的 `<version>`。

## 快速开始

1. 引入所需的子模块依赖，例如 `omega-mq-rocket-spring-boot-starter`。
2. 按照 `rocketmq-spring-boot-starter` 的标准方式配置 RocketMQ 连接信息（如 `rocketmq.name-server`、`rocketmq.producer.group`）；子模块本身不提供自动配置类，会自动复用 RocketMQ Spring Boot Starter 提供的 `RocketMQTemplate`。
3. 继承 `AbstractCommonSendProducerTemplate` 实现业务发送模板，注入 `RocketMQTemplate` 并调用 `sendMessage` 发送消息；消息主题、标签、延迟等级等可通过 `RocketMQNamingUtils` 与 `BaseSendExtendParam` 统一构建。

完整的配置、示例与 API 说明请参阅 [omega-mq-rocket-spring-boot-starter 文档](./omega-mq-rocket-spring-boot-starter/README.md)。

## 相关文档

- [项目根 README](../README.md)
- [RocketMQ 消息队列模块](./omega-mq-rocket-spring-boot-starter/README.md)
