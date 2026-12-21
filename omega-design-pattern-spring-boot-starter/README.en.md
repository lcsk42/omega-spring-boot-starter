# omega-design-pattern-spring-boot-starter

[简体中文](README.md) | English

> Design-pattern module of Omega, providing an auto-registered strategy selector and an ordered chain-of-responsibility context.

## Overview

`omega-design-pattern-spring-boot-starter` packages common strategy and chain-of-responsibility infrastructure. `DesignPatternAutoConfiguration` registers two beans, `AbstractStrategyChoose` and `AbstractChainContext`, and imports `CoreAutoConfiguration` to reuse `ApplicationContextHolder` and `ApplicationInitializingEvent`. No manual activation is required.

The module depends on `omega-core-spring-boot-starter` and `omega-convention-spring-boot-starter`.

## Features

- **Strategy pattern**: `AbstractExecuteStrategy<T, R>` defines a strategy name, an optional regex match key, and `accept`/`apply` execution methods. When `ApplicationInitializingEvent` is published, `AbstractStrategyChoose` scans all strategy beans and registers them by `getStrategyName()`.
- **Two selection modes**: strategies can be looked up by exact name, or matched against `getPatternMatchKey()` as a regular expression when `usePatternMatch = true`.
- **Duplicate detection**: registering two strategies with the same name throws `DesignPatternException`; selecting an unknown strategy throws the same exception.
- **Chain of responsibility**: `AbstractChainHandler<T>` extends `Ordered` and provides `accept(T)` and `getHandlerName()`. During the `CommandLineRunner` startup phase, `AbstractChainContext` collects handler beans, groups them by `getHandlerName()`, sorts each group by `getOrder()`, and executes them in order.
- **Builder interface**: `Builder<T>` defines the generic `T build()` contract.
- **Technical exception**: `DesignPatternException` is a `RuntimeException` for strategy/chain configuration errors, intended for development diagnostics and outside business error-code i18n.

## Requirements

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-design-pattern-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

Auto-configuration takes effect as soon as the dependency is added; no manual activation is needed. Two beans are registered:

- `abstractStrategyChoose`: `AbstractStrategyChoose`
- `abstractChainContext`: `AbstractChainContext`

Strategy beans are registered when `ApplicationInitializingEvent` is published (once on `ApplicationReadyEvent` by `ApplicationContentPostProcessor`); chain handlers are registered during `CommandLineRunner` execution. Make sure the handlers are Spring-managed beans (for example `@Component`).

## Usage

### Strategy pattern

```java
@Component
public class PayOrderStrategy implements AbstractExecuteStrategy<PayRequest, PayResult> {

    @Override
    public String getStrategyName() {
        return "pay-order";
    }

    @Override
    public PayResult apply(PayRequest request) {
        // Handle payment logic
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

> `accept` and `apply` in `AbstractExecuteStrategy` throw `UnsupportedOperationException` by default, so implement at least one of them as needed; `supports` compares strategy names by default.

### Regex-matched strategies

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
        // Exact match
        strategyChoose.chooseAndAccept("user-pattern", request, false);
        // Regex match: "user-create" matches "user-.*"
        strategyChoose.chooseAndAccept("user-create", request, true);
    }
}
```

> Regex matching requires the strategy to implement `getPatternMatchKey()` (the default returns `null`, meaning the strategy does not participate in pattern matching) and uses the full-string semantics of `Pattern.matches`.

### Chain of responsibility

```java
@Component
public class ValidateOrderHandler implements AbstractChainHandler<OrderContext> {

    @Override
    public void accept(OrderContext input) {
        // Validate the order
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

All handlers sharing the same `handlerName` are executed in ascending `order`; if no handler exists for the given name, `DesignPatternException` is thrown.

## Configuration Reference

This module defines no custom configuration properties and ships no `default-*.yml`; no `application.yml` settings are required.

## Extension and Customization

- Add a strategy by implementing `AbstractExecuteStrategy<T, R>` and registering it as a Spring bean; override `apply`, `accept`, `getPatternMatchKey`, and `supports` as needed.
- Add a chain handler by implementing `AbstractChainHandler<T>` and registering it as a Spring bean; use `getHandlerName()` to assign it to a chain and `getOrder()` to control execution order.
- Implement `Builder<T>` to give custom objects a builder interface consistent with `ThreadPoolBuilder` and `ThreadFactoryBuilder`.

## Related Documentation

- [Project Overview](../README.en.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.en.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.en.md)
