# omega-mq-rocket-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 RocketMQ 的通用消息发送模板、统一消息包装与命名规范工具。

## 简介

`omega-mq-rocket-spring-boot-starter` 是 Omega 的 RocketMQ 实现模块，提供一套面向业务事件的消息发送抽象：

- 泛型同步发送模板 `AbstractCommonSendProducerTemplate<T>`；
- 发送扩展参数模型 `BaseSendExtendParam` 与统一消息包装 `MessageWrapper<T>`；
- RocketMQ 延迟等级枚举 `DelayLevel`；
- Topic、Tag、生产者组、消费者组命名校验与生成工具 `RocketMQNamingUtils`。

模块通过 `rocketmq-spring-boot-starter`（由 `omega-dependencies` 管理，当前版本 `2.3.1`）引入 RocketMQ 客户端与 Spring Boot 集成能力。**本模块自身不包含自动配置类与配置属性**，无需手动启用；`RocketMQTemplate` 由 `rocketmq-spring-boot-starter` 按其标准配置方式自动装配，直接注入使用即可。

## 功能特性

- 模板方法模式封装同步发送流程：业务方只需实现扩展参数构建与消息体构建。
- 自动拼接 `topic:tag` 目的地，支持默认 3000 毫秒发送超时与 `LEVEL_0S` 默认延迟等级。
- 默认消息构建器将消息体包装为 `MessageWrapper`（包含 key、消息体、UUID、时间戳），并设置 RocketMQ 的 `KEYS`、`TAGS` 消息头。
- 发送成功输出包含事件名、发送状态、MessageId、MessageKeys 的日志；发送失败记录错误日志并原样抛出异常。
- 提供内置延迟等级枚举与命名规范校验，避免手写不一致的 Topic/Tag/Group 名称。

## 环境要求

- Java 21
- Maven 3.x
- Spring Boot 3.3.x（由 `omega-dependencies` 统一管理，当前构建版本为 3.3.13）
- 可用的 RocketMQ NameServer 与 Broker

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-mq-rocket-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

该依赖会传递引入 `org.apache.rocketmq:rocketmq-spring-boot-starter`。

## 快速开始

### 1. 配置 RocketMQ 连接

本模块不新增配置项。`rocketmq-spring-boot-starter` 在配置了相关属性后会自动创建 `RocketMQTemplate`，例如：

```yaml
rocketmq:
  name-server: 127.0.0.1:9876
  producer:
    group: commerce_order_create_pg
```

### 2. 定义业务事件与发送模板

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

### 3. 发送消息

```java
SendResult result = orderCreatedProducer.sendMessage(
        new OrderCreatedEvent("order-1", new BigDecimal("99.00")));
```

`sendMessage` 会调用 `RocketMQTemplate.syncSend(destination, message, timeout, delayLevel.getLevel())` 并返回 `SendResult`。

## 使用示例

### 发送流程与默认行为

`AbstractCommonSendProducerTemplate#sendMessage(T)` 的执行逻辑如下：

1. 调用 `buildBaseSendExtendParam(event)` 获取发送扩展参数；
2. 目的地为 `topic`，当 `tag` 非空时拼接为 `topic:tag`；
3. `timeout` 为空时使用 `DEFAULT_SEND_TIMEOUT`（`3000L` 毫秒），`delayLevel` 为空时使用 `DelayLevel.LEVEL_0S`；
4. 调用 `buildMessage(event, param)` 构建 Spring `Message`，再通过 `RocketMQTemplate` 同步发送；
5. 成功时记录日志并返回 `SendResult`；发生任何异常时记录错误日志并重新抛出。

`buildDefaultMessage(event, param)` 的默认构建行为：

- `keys` 为空时生成随机 UUID，否则使用配置的 `keys`；
- 消息 payload 为 `MessageWrapper.of(keys, event)`；
- 消息头设置 `MessageConst.PROPERTY_KEYS` 与 `MessageConst.PROPERTY_TAGS`。

### BaseSendExtendParam 字段

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `eventName` | `String` | 业务事件类型标识，仅用于日志输出 |
| `topic` | `String` | 消息主题，必填（作为发送目的地主体） |
| `tag` | `String` | 消息标签，非空时拼接到目的地并写入 `TAGS` 消息头 |
| `keys` | `String` | 消息唯一键，为空时由默认消息构建器生成随机 UUID |
| `timeout` | `Long` | 发送超时时间（毫秒），为空时使用 3000 |
| `delayLevel` | `DelayLevel` | 延迟等级，为空时使用 `LEVEL_0S` |

### MessageWrapper 统一消息包装

`MessageWrapper<T>` 包含 `key`、`message`、`uuid`（默认随机 UUID）和 `timestamp`（默认当前毫秒时间戳），可通过 `MessageWrapper.of(key, message)` 创建：

```java
MessageWrapper<OrderCreatedEvent> wrapper =
        MessageWrapper.of("order-1", new OrderCreatedEvent("order-1", new BigDecimal("99.00")));
```

### 延迟等级 DelayLevel

`DelayLevel` 枚举值及其对应的 RocketMQ 延迟级别如下：

`LEVEL_0S(0)`、`LEVEL_1S(1)`、`LEVEL_5S(2)`、`LEVEL_10S(3)`、`LEVEL_30S(4)`、`LEVEL_1M(5)`、`LEVEL_2M(6)`、`LEVEL_3M(7)`、`LEVEL_4M(8)`、`LEVEL_5M(9)`、`LEVEL_6M(10)`、`LEVEL_7M(11)`、`LEVEL_8M(12)`、`LEVEL_9M(13)`、`LEVEL_10M(14)`、`LEVEL_20M(15)`、`LEVEL_30M(16)`、`LEVEL_1H(17)`、`LEVEL_2H(18)`。

每个枚举值提供 `getLevel()` 与 `getDescription()`，例如 `LEVEL_1H.getLevel()` 为 `17`、`getDescription()` 为 `1h`。

### 命名规范工具 RocketMQNamingUtils

基础名称（业务线、项目名、业务名）必须满足正则 `^[a-z]+([-_][a-z]+)*$`，即只包含小写字母以及用于分段的 `-` 或 `_`，且不能以分隔符开头或结尾。完整名称由 2 或 3 段基础名称拼接后缀组成，后缀为 `topic`、`tag`、`pg` 或 `cg`。

| 方法 | 示例调用 | 生成结果 |
| --- | --- | --- |
| `buildTopicName(businessLine, projectName)` | `buildTopicName("commerce", "order")` | `commerce_order_topic` |
| `buildTagName(businessLine, projectName, businessName)` | `buildTagName("commerce", "order", "create")` | `commerce_order_create_tag` |
| `buildProducerGroupName(businessLine, projectName, businessName)` | `buildProducerGroupName("commerce", "order", "create")` | `commerce_order_create_pg` |
| `buildConsumerGroupName(businessLine, projectName, businessName)` | `buildConsumerGroupName("commerce", "order", "create")` | `commerce_order_create_cg` |

```java
RocketMQNamingUtils.isValidBaseName("order-center");           // true
RocketMQNamingUtils.isValidBaseName("Order");                 // false
RocketMQNamingUtils.isValidFullName("commerce_order_topic");  // true
RocketMQNamingUtils.isValidFullName("commerce_order_unknown"); // false
```

`buildXxxName` 方法会校验每个基础名称，不符合规范时抛出 `IllegalArgumentException`。

## 配置项

本模块未定义任何 Spring 配置属性，也没有 `default-*.yml`。以下常用连接配置由 `rocketmq-spring-boot-starter` 提供，而非本模块声明：

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `rocketmq.name-server` | `String` | 由 RocketMQ Starter 管理 | RocketMQ NameServer 地址 |
| `rocketmq.producer.group` | `String` | 由 RocketMQ Starter 管理 | 生产者组名称，建议使用 `buildProducerGroupName` 生成 |

## 扩展与自定义

- 重写 `buildMessage(T, BaseSendExtendParam)` 可完全自定义消息体与消息头，例如附加业务链路字段；如需复用默认包装，可调用父类的 `buildDefaultMessage`。
- 重写 `buildBaseSendExtendParam(T)` 可根据事件内容动态设置 `topic`、`tag`、`keys`、`timeout` 与延迟等级。
- 发送模板本身是普通抽象类，可注册为 Spring Bean 并通过构造器注入 `RocketMQTemplate`；`sendMessage` 不是 `final` 方法，可在子类中补充业务逻辑后再调用。
- 模块未封装消费者端，消费监听可直接使用 `rocketmq-spring-boot-starter` 提供的 `@RocketMQMessageListener` 等标准能力。

## 相关文档

- [项目根 README](../../README.md)
- [消息队列聚合模块](../README.md)
