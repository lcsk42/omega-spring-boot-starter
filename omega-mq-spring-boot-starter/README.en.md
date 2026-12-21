# omega-mq-spring-boot-starter

[简体中文](README.md) | English

> Aggregate module that groups the Omega message queue implementations.

## Overview

`omega-mq-spring-boot-starter` is the message queue (MQ) aggregate module in the Omega Starter family. It uses `packaging=pom` and contains no Java code, auto-configuration, or configuration properties. It only groups MQ implementation modules and serves as their common parent for building.

In this repository, the aggregate currently contains a single child module, the RocketMQ implementation. Applications that need messaging capabilities should depend directly on the concrete child module rather than on this aggregate.

## Modules

| Module | Packaging | Description |
| --- | --- | --- |
| [omega-mq-rocket-spring-boot-starter](./omega-mq-rocket-spring-boot-starter/README.en.md) | jar | RocketMQ-based sync send template, message wrapper, delay levels, and naming utilities |

## Requirements

- Java 21
- Maven 3.x
- Spring Boot 3.3.x (managed by `omega-dependencies`, currently built against 3.3.13)
- A running RocketMQ NameServer and Broker when using the RocketMQ child module

## Installation

Because the aggregate module is packaged as `pom`, it cannot be consumed as a jar dependency. Add the concrete child module you need instead:

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-mq-rocket-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

To manage Omega versions centrally, import `omega-bom-spring-boot-starter` (also version `1.0.0`) first and omit `<version>` from child dependencies.

## Quick Start

1. Add the required child dependency, such as `omega-mq-rocket-spring-boot-starter`.
2. Configure RocketMQ using the standard `rocketmq-spring-boot-starter` properties (for example `rocketmq.name-server` and `rocketmq.producer.group`). The child module does not ship its own auto-configuration and reuses the `RocketMQTemplate` auto-configured by RocketMQ Spring Boot Starter.
3. Extend `AbstractCommonSendProducerTemplate` for your business events, inject `RocketMQTemplate`, and call `sendMessage`. Build topics, tags, and delay levels with `RocketMQNamingUtils` and `BaseSendExtendParam`.

See the [omega-mq-rocket-spring-boot-starter documentation](./omega-mq-rocket-spring-boot-starter/README.en.md) for full configuration and API details.

## Related Documentation

- [Project root README](../README.en.md)
- [RocketMQ MQ module](./omega-mq-rocket-spring-boot-starter/README.en.md)
