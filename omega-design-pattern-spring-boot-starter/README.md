# omega-design-pattern-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 设计模式模块，提供服务端自动注册的策略选择器与按顺序执行的责任链上下文。

## 简介

`omega-design-pattern-spring-boot-starter` 封装了常用的策略模式与责任链模式基础设施。模块通过 `DesignPatternAutoConfiguration` 自动注册 `AbstractStrategyChoose` 和 `AbstractChainContext` 两个 Bean，并导入 `CoreAutoConfiguration` 以复用 `ApplicationContextHolder` 与 `ApplicationInitializingEvent`，无需手动启用。

模块依赖 `omega-core-spring-boot-starter` 与 `omega-convention-spring-boot-starter`。

## 功能特性

- **策略模式**：`AbstractExecuteStrategy<T, R>` 约定策略名称、可选的正则匹配键以及 `accept`/`apply` 执行方法；`AbstractStrategyChoose` 在 `ApplicationInitializingEvent` 发布时扫描所有策略 Bean 并按 `getStrategyName()` 注册。
- **两种选择方式**：支持按策略名精确查找，也支持在 `usePatternMatch = true` 时依据 `getPatternMatchKey()` 进行正则匹配。
- **重复检测**：注册阶段如发现同名策略会抛出 `DesignPatternException`；选择不存在的策略同样抛出该异常。
- **责任链模式**：`AbstractChainHandler<T>` 继承 `Ordered`，提供 `accept(T)` 与 `getHandlerName()`；`AbstractChainContext` 在 `CommandLineRunner` 启动阶段收集处理器，按 `getHandlerName()` 分组并按 `getOrder()` 排序后依次执行。
- **构建器接口**：`Builder<T>` 定义通用的 `T build()` 构建契约。
- **技术异常**：`DesignPatternException` 是面向策略/责任链配置错误的 `RuntimeException`，用于开发阶段排错，不参与业务错误码国际化。

## 环境要求

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-design-pattern-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

引入依赖后自动配置即生效，无需手动开启。自动注册的两个 Bean：

- `abstractStrategyChoose`：`AbstractStrategyChoose`
- `abstractChainContext`：`AbstractChainContext`

策略 Bean 在应用触发 `ApplicationInitializingEvent`（由 `ApplicationContentPostProcessor` 在 `ApplicationReadyEvent` 时发布一次）时完成注册；责任链处理器在 `CommandLineRunner` 执行阶段完成注册。请确保相关处理器是 Spring 管理的 Bean（如 `@Component`）。

## 使用示例

### 策略模式

```java
@Component
public class PayOrderStrategy implements AbstractExecuteStrategy<PayRequest, PayResult> {

    @Override
    public String getStrategyName() {
        return "pay-order";
    }

    @Override
    public PayResult apply(PayRequest request) {
        // 处理支付逻辑
        return new PayResult();
    }
}

@Service
@RequiredArgsConstructor
public class OrderService {

    private final AbstractStrategyChoose strategyChoose;

    public PayResult pay(PayRequest request) {
        return strategyChoose.chooseAndApply("pay-order", request);
    }
}
```

> `AbstractExecuteStrategy` 的 `accept` 与 `apply` 默认抛出 `UnsupportedOperationException`，请按需实现其中至少一个；`supports` 默认按策略名比较。

### 正则匹配策略

```java
@Component
public class UserPatternStrategy implements AbstractExecuteStrategy<UserRequest, UserResult> {

    @Override
    public String getStrategyName() {
        return "user-pattern";
    }

    @Override
    public String getPatternMatchKey() {
        return "user-.*";
    }

    @Override
    public UserResult apply(UserRequest request) {
        return new UserResult();
    }
}

@Service
@RequiredArgsConstructor
public class UserService {

    private final AbstractStrategyChoose strategyChoose;

    public void handle(UserRequest request) {
        // 精确匹配
        strategyChoose.chooseAndAccept("user-pattern", request, false);
        // 正则匹配："user-create" 可匹配 "user-.*"
        strategyChoose.chooseAndAccept("user-create", request, true);
    }
}
```

> 正则匹配要求策略实现了 `getPatternMatchKey()`（默认返回 `null` 表示不参与模式匹配），并且使用 `Pattern.matches` 的整串匹配语义。

### 责任链模式

```java
@Component
public class ValidateOrderHandler implements AbstractChainHandler<OrderContext> {

    @Override
    public void accept(OrderContext input) {
        // 校验订单
    }

    @Override
    public String getHandlerName() {
        return "order-create";
    }

    @Override
    public int getOrder() {
        return 1;
    }
}

@Service
@RequiredArgsConstructor
public class OrderService {

    private final AbstractChainContext<OrderContext> chainContext;

    public void create(OrderContext context) {
        chainContext.accept("order-create", context);
    }
}
```

同一 `handlerName` 下的所有处理器都会按 `order` 升序依次执行；不存在对应处理器时抛出 `DesignPatternException`。

## 配置项

本模块没有自定义配置属性，也没有 `default-*.yml`，无需在 `application.yml` 中配置。

## 扩展与自定义

- 新增策略：实现 `AbstractExecuteStrategy<T, R>` 并注册为 Spring Bean，按需实现 `apply`、`accept`、`getPatternMatchKey`、`supports` 等方法。
- 新增责任链处理器：实现 `AbstractChainHandler<T>` 并注册为 Spring Bean，通过 `getHandlerName()` 将其归入指定责任链，通过 `getOrder()` 控制执行顺序。
- 可通过实现 `Builder<T>` 为自定义对象提供构建器接口，与 `ThreadPoolBuilder`、`ThreadFactoryBuilder` 等保持一致的风格。

## 相关文档

- [项目总览](../README.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.md)
