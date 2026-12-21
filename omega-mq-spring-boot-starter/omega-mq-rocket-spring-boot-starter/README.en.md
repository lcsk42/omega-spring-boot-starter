# omega-mq-rocket-spring-boot-starter

[简体中文](README.md) | English

> Generic RocketMQ send template, unified message wrapper, and naming utilities.

## Overview

`omega-mq-rocket-spring-boot-starter` is Omega's RocketMQ implementation module. It provides a business-event-oriented abstraction for sending messages:

- A generic synchronous send template, `AbstractCommonSendProducerTemplate<T>`;
- The send extension model `BaseSendExtendParam` and the unified wrapper `MessageWrapper<T>`;
- The RocketMQ delay-level enum `DelayLevel`;
- Topic, tag, producer group, and consumer group naming validation and builders in `RocketMQNamingUtils`.

The module brings in the RocketMQ client and Spring Boot integration through `rocketmq-spring-boot-starter` (managed by `omega-dependencies`, currently `2.3.1`). **The module itself defines no auto-configuration classes or configuration properties** and requires no manual enabling. `RocketMQTemplate` is auto-configured by `rocketmq-spring-boot-starter` using its standard properties and can be injected directly.

## Features

- Template-method encapsulation of synchronous sending: business code only supplies the extension parameters and message builder.
- Automatic `topic:tag` destination assembly, with a default send timeout of 3000 ms and default delay level `LEVEL_0S`.
- The default message builder wraps the payload in `MessageWrapper` (key, message, UUID, timestamp) and sets RocketMQ `KEYS` and `TAGS` headers.
- Success logs include the event name, send status, message ID, and message keys; failures are logged and rethrown unchanged.
- Built-in delay levels and naming validation help keep topics, tags, and groups consistent.

## Requirements

- Java 21
- Maven 3.x
- Spring Boot 3.3.x (managed by `omega-dependencies`, currently built against 3.3.13)
- A running RocketMQ NameServer and Broker

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-mq-rocket-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This transitively brings in `org.apache.rocketmq:rocketmq-spring-boot-starter`.

## Quick Start

### 1. Configure RocketMQ

The module adds no configuration properties. `rocketmq-spring-boot-starter` creates `RocketMQTemplate` when its properties are configured, for example:

```yaml
rocketmq:
  name-server: 127.0.0.1:9876
  producer:
    group: commerce_order_create_pg
```

### 2. Define an event and send template

```java
import com.lcsk42.frameworks.starter.mq.rocket.enums.DelayLevel;
import com.lcsk42.frameworks.starter.mq.rocket.model.BaseSendExtendParam;
import com.lcsk42.frameworks.starter.mq.rocket.producer.AbstractCommonSendProducerTemplate;
import com.lcsk42.frameworks.starter.mq.rocket.util.RocketMQNamingUtils;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.messaging.Message;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

public record OrderCreatedEvent(String orderId, BigDecimal amount) {
}

@Component
public class OrderCreatedProducer extends AbstractCommonSendProducerTemplate<OrderCreatedEvent> {

    public OrderCreatedProducer(RocketMQTemplate rocketMQTemplate) {
        super(rocketMQTemplate);
    }

    @Override
    protected BaseSendExtendParam buildBaseSendExtendParam(OrderCreatedEvent event) {
        return BaseSendExtendParam.builder()
                .eventName("order-created")
                .topic(RocketMQNamingUtils.buildTopicName("commerce", "order"))
                .tag("create")
                .keys(event.orderId())
                .timeout(3000L)
                .delayLevel(DelayLevel.LEVEL_0S)
                .build();
    }

    @Override
    protected Message<?> buildMessage(OrderCreatedEvent event, BaseSendExtendParam param) {
        return buildDefaultMessage(event, param);
    }
}
```

### 3. Send a message

```java
SendResult result = orderCreatedProducer.sendMessage(
        new OrderCreatedEvent("order-1", new BigDecimal("99.00")));
```

`sendMessage` calls `RocketMQTemplate.syncSend(destination, message, timeout, delayLevel.getLevel())` and returns the `SendResult`.

## Usage

### Send flow and default behavior

`AbstractCommonSendProducerTemplate#sendMessage(T)` works as follows:

1. Calls `buildBaseSendExtendParam(event)` to obtain the send parameters.
2. Uses `topic` as the destination and appends `:tag` when `tag` is non-blank.
3. Uses `DEFAULT_SEND_TIMEOUT` (`3000L` ms) when `timeout` is null and `DelayLevel.LEVEL_0S` when `delayLevel` is null.
4. Builds a Spring `Message` via `buildMessage(event, param)` and sends it synchronously through `RocketMQTemplate`.
5. Logs and returns the `SendResult` on success; logs the error and rethrows on any failure.

`buildDefaultMessage(event, param)` behaves as follows:

- Uses the configured `keys`, or a random UUID when `keys` is blank;
- Sets the payload to `MessageWrapper.of(keys, event)`;
- Sets `MessageConst.PROPERTY_KEYS` and `MessageConst.PROPERTY_TAGS` headers.

### BaseSendExtendParam fields

| Field | Type | Description |
| --- | --- | --- |
| `eventName` | `String` | Business event identifier, used only in logs |
| `topic` | `String` | Message topic, required (forms the destination) |
| `tag` | `String` | Message tag; appended to the destination and written to the `TAGS` header when non-blank |
| `keys` | `String` | Unique message key; the default builder generates a random UUID when blank |
| `timeout` | `Long` | Send timeout in milliseconds; defaults to 3000 when null |
| `delayLevel` | `DelayLevel` | Delay level; defaults to `LEVEL_0S` when null |

### MessageWrapper

`MessageWrapper<T>` contains `key`, `message`, `uuid` (random UUID by default), and `timestamp` (current epoch milliseconds by default). Create it with `MessageWrapper.of(key, message)`:

```java
MessageWrapper<OrderCreatedEvent> wrapper =
        MessageWrapper.of("order-1", new OrderCreatedEvent("order-1", new BigDecimal("99.00")));
```

### DelayLevel

The `DelayLevel` enum values map to RocketMQ delay levels as follows:

`LEVEL_0S(0)`, `LEVEL_1S(1)`, `LEVEL_5S(2)`, `LEVEL_10S(3)`, `LEVEL_30S(4)`, `LEVEL_1M(5)`, `LEVEL_2M(6)`, `LEVEL_3M(7)`, `LEVEL_4M(8)`, `LEVEL_5M(9)`, `LEVEL_6M(10)`, `LEVEL_7M(11)`, `LEVEL_8M(12)`, `LEVEL_9M(13)`, `LEVEL_10M(14)`, `LEVEL_20M(15)`, `LEVEL_30M(16)`, `LEVEL_1H(17)`, `LEVEL_2H(18)`.

Each enum exposes `getLevel()` and `getDescription()`; for example, `LEVEL_1H.getLevel()` is `17` and `LEVEL_1H.getDescription()` is `1h`.

### Naming utilities

Base names (business line, project name, business name) must match `^[a-z]+([-_][a-z]+)*$`: lowercase letters segmented by `-` or `_`, without leading or trailing separators. Full names consist of two or three base-name segments followed by a suffix of `topic`, `tag`, `pg`, or `cg`.

| Method | Example | Result |
| --- | --- | --- |
| `buildTopicName(businessLine, projectName)` | `buildTopicName("commerce", "order")` | `commerce_order_topic` |
| `buildTagName(businessLine, projectName, businessName)` | `buildTagName("commerce", "order", "create")` | `commerce_order_create_tag` |
| `buildProducerGroupName(businessLine, projectName, businessName)` | `buildProducerGroupName("commerce", "order", "create")` | `commerce_order_create_pg` |
| `buildConsumerGroupName(businessLine, projectName, businessName)` | `buildConsumerGroupName("commerce", "order", "create")` | `commerce_order_create_cg` |

```java
RocketMQNamingUtils.isValidBaseName("order-center");            // true
RocketMQNamingUtils.isValidBaseName("Order");                  // false
RocketMQNamingUtils.isValidFullName("commerce_order_topic");   // true
RocketMQNamingUtils.isValidFullName("commerce_order_unknown"); // false
```

Each `buildXxxName` method validates its base names and throws `IllegalArgumentException` when a name is invalid.

## Configuration Reference

The module defines no Spring configuration properties and ships no `default-*.yml`. The connection properties below are supplied by `rocketmq-spring-boot-starter`, not by this module:

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `rocketmq.name-server` | `String` | Managed by RocketMQ Starter | RocketMQ NameServer address |
| `rocketmq.producer.group` | `String` | Managed by RocketMQ Starter | Producer group name; consider generating it with `buildProducerGroupName` |

## Extension and Customization

- Override `buildMessage(T, BaseSendExtendParam)` to fully customize payload and headers, for example to attach tracing metadata. Call the inherited `buildDefaultMessage` to reuse the default wrapping.
- Override `buildBaseSendExtendParam(T)` to compute `topic`, `tag`, `keys`, `timeout`, and the delay level dynamically from the event.
- The template is a regular abstract class; register subclasses as Spring beans and inject `RocketMQTemplate` through the constructor. `sendMessage` is not `final`, so subclasses can add logic before or after calling it.
- Consumer-side support is not wrapped by this module; use the standard `@RocketMQMessageListener` capabilities from `rocketmq-spring-boot-starter` directly.

## Related Documentation

- [Project root README](../../README.en.md)
- [MQ aggregate module](../README.en.md)
