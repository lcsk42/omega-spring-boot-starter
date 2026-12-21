# omega-rate-limiter-spring-boot-starter

[简体中文](README.md) | English

> Distributed rate limiting built on Redisson, supporting global, IP-based, and cluster-instance limits through `@RateLimiter` / `@RateLimiters`.

## Overview

`omega-rate-limiter-spring-boot-starter` intercepts methods annotated with `@RateLimiter` or `@RateLimiters` using an AOP aspect and implements distributed rate limiting in Redis with Redisson's `RRateLimiter`. The auto-configuration class `RateLimiterAutoConfiguration` (`@AutoConfiguration(after = RedissonAutoConfiguration.class)`) is loaded automatically via `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and takes effect once the dependency is added.

The module depends on `omega-cache-redisson-spring-boot-starter`, `omega-common-spring-boot-starter`, `omega-i18n-spring-boot-starter`, and `spring-boot-starter-aop`, and requires a reachable Redis plus a `RedissonClient` bean at runtime.

## Features

- `@RateLimiter` supports `type`, `name`, `key` (SpEL), `rate`, `interval`, `unit`, and `messageKey`.
- Three limit types: `GLOBAL` (global), `IP` (per client IP), and `CLUSTER` (per Redisson client instance).
- `@RateLimiters` combines multiple `@RateLimiter` rules on one method.
- Rate limiter keys can use a fixed name, the default method signature, or a dynamic SpEL expression, all prefixed with a configurable prefix.
- Caches the `RRateLimiter` instance on first use and automatically calls `setRate` when `type`, `rate`, or `interval` changes.
- The default name generator builds a stable method signature name and caches it per `Method`; it can be replaced with a bean.

## Requirements

- Java 21.
- Spring Boot 3.3.x.
- Redis and Redisson (provided transitively by `omega-cache-redisson-spring-boot-starter`; configure the Redis connection as required by `redisson-spring-boot-starter`).
- Spring AOP (this module already depends on `spring-boot-starter-aop`).
- `IP` mode requires a Servlet request context.

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-rate-limiter-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

The version comes from `${revision}` (currently `1.0.0`). Omit it when using `omega-bom-spring-boot-starter`.

## Quick Start

Auto-configuration has no toggle property and takes effect once the dependency is added and Redis is configured. The module has a single dedicated property:

```yaml
spring:
  data:
    redis:
      host: 127.0.0.1
      port: 6379
framework:
  rate-limiter:
    key-prefix: rate-limiter
```

Add `@RateLimiter` to the method to limit:

```java
@RestController
@RequestMapping("/api/items")
@RequiredArgsConstructor
public class ItemController {

    private final ItemService itemService;

    @RateLimiter(rate = 10, interval = 1, unit = TimeUnit.SECONDS)
    @GetMapping
    public Result<List<ItemView>> list() {
        return Result.ok(itemService.list());
    }
}
```

This allows at most 10 requests per second for the method. Requests beyond that throw `RateLimiterException`. When the annotation `messageKey` is blank, the default key `error.rate-limiter.too-many-requests` is used; otherwise the value is treated directly as an i18n message key, never as literal text.

## Usage

### Annotation attributes

`@RateLimiter` can only be placed on methods:

| Attribute | Type / Default | Description |
| --- | --- | --- |
| `type` | `LimitType` / `GLOBAL` | Limit type: `GLOBAL`, `IP`, or `CLUSTER`. |
| `name` | `String` / `""` | Rate limiter name; when blank, `RateLimiterNameGenerator` produces a method signature name. |
| `key` | `String` / `""` | Key suffix (supports SpEL such as `#userId` or `#request.orderId`); an evaluation result of `null` raises an error. |
| `rate` | `int` / `Integer.MAX_VALUE` | Number of permits per interval (the rate). Set it explicitly in practice. |
| `interval` | `int` / `0` | Rate interval. Set it explicitly in practice. |
| `unit` | `TimeUnit` / `MILLISECONDS` | Time unit for `interval`. |
| `messageKey` | `String` / `""` | i18n message key; when blank, uses the default key `error.rate-limiter.too-many-requests`. |

### Global limit (GLOBAL, default)

```java
@RateLimiter(name = "item-list", rate = 100, interval = 1, unit = TimeUnit.SECONDS)
@GetMapping("/items")
public Result<List<ItemView>> list() {
    return Result.ok(itemService.list());
}
```

- Key: `rate-limiter:item-list` (prefix + `name`).
- Redisson rate type is `RateType.OVERALL`, so all application instances share one limiter.

### IP limit (IP)

```java
@RateLimiter(type = LimitType.IP, name = "login", rate = 5, interval = 1, unit = TimeUnit.MINUTES)
@PostMapping("/login")
public Result<Void> login(@RequestBody LoginRequest request) {
    return Result.ok();
}
```

- Key appends the client IP: `rate-limiter:login:<ip>`.
- The IP is read from `X-Forwarded-For` (first entry), `X-Real-IP`, `Proxy-Client-IP`, `WL-Proxy-Client-IP`, `HTTP_CLIENT_IP`, and `HTTP_X_FORWARDED_FOR`, falling back to `request.getRemoteAddr()`, then processed by `NetworkUtil.getMultistageReverseProxyIp`.
- Each IP has its own key while the rate type remains `RateType.OVERALL`; without a request context, the error "限流获取 IP 失败" is raised.

### Per-instance limit (CLUSTER)

```java
@RateLimiter(type = LimitType.CLUSTER, name = "report-export", rate = 2, interval = 1, unit = TimeUnit.SECONDS)
@GetMapping("/reports/export")
public Result<String> export() {
    return Result.ok(reportService.export());
}
```

- Key appends `redissonClient.getId()`: `rate-limiter:report-export:<nodeId>`.
- Redisson rate type is `RateType.PER_CLIENT`, limiting independently per Redisson client instance — suitable when each node in a cluster controls its own rate.

### Dynamic SpEL key

```java
@RateLimiter(
        name = "order-create",
        key = "#userId",
        rate = 3,
        interval = 60,
        unit = TimeUnit.SECONDS)
@PostMapping("/orders")
public Result<Long> create(@RequestHeader("User-Id") Long userId) {
    return Result.ok(orderService.create(userId));
}
```

- `key` is evaluated by `ExpressionUtils.eval(key, target, method, args)` and can reference method parameter names (for example `#userId`). If evaluation returns `null`, the error "限流 Key 解析错误" is raised.
- The final key is `rate-limiter:order-create:<userId>`; a blank `key` omits that segment, and a blank `name` uses the default method signature name.

### Combining rules (`@RateLimiters`)

`@RateLimiter` is not declared `@Repeatable`; use `@RateLimiters` when a method needs multiple rules:

```java
@RateLimiters({
        @RateLimiter(name = "order-user", key = "#userId", rate = 5, interval = 1, unit = TimeUnit.SECONDS),
        @RateLimiter(type = LimitType.IP, name = "order-ip", rate = 20, interval = 1, unit = TimeUnit.SECONDS)
})
@PostMapping("/orders")
public Result<Long> create(@RequestHeader("User-Id") Long userId, @RequestBody OrderCreateRequest request) {
    return Result.ok(orderService.create(userId, request));
}
```

- Rules are checked in declaration order; if any rule cannot acquire a permit, `RateLimiterException` carrying that rule's `messageKey` (or the default key when blank) is thrown.
- Permits already acquired by earlier rules are not returned when a later rule rejects.

### Key generation and limiter updates

- The final key is built by `CacheUtil.buildKey(configuration.getKeyPrefix(), name, key, suffix)`, skipping blank segments and joining with `:`.
- When `name` is blank, `RateLimiterNameGenerator` is used. The default `DefaultRateLimiterNameGenerator` produces `fullyQualifiedClassName.methodName(parameterTypeDescriptors)` (primitive JVM codes such as `I`, reference types such as `Ljava.lang.String;`, arrays with `[`) and caches it per `Method` in a `ConcurrentHashMap`.
- Suffix rules: `IP` appends the client IP, `CLUSTER` appends `redissonClient.getId()`, and `GLOBAL` appends nothing.
- Each call compares the cached `RRateLimiter` configuration (`rateType`, `rate`, `rateInterval`) with the annotation, calls `setRate` if it differs, and then calls `tryAcquire()`. One permit is requested per call.

## Configuration Reference

| Property | Type / Default | Description |
| --- | --- | --- |
| `framework.rate-limiter.key-prefix` | `String` / `rate-limiter` | Fixed prefix for rate limiter keys, placed before `name`, `key`, and the suffix. |

Redis connections (`spring.data.redis.host`, `spring.data.redis.port`, etc.) are read by `redisson-spring-boot-starter`; configure them according to its documentation. The module has no enable/disable toggle property.

## Exceptions and Error Codes

| Type | Description |
| --- | --- |
| `RateLimiterException` | Extends `ServiceException`; thrown when no permit is acquired, with message key from `@RateLimiter.messageKey` (default key `error.rate-limiter.too-many-requests` when blank). |
| `RateLimiterErrorCode.RATE_LIMITER_EXCEPTION` | Unexpected errors during limiting are wrapped in this error with key `error.rate-limiter.rate-limiter-exception`. |
| `RateLimiterErrorCode.RATE_LIMITER_KEY_EVAL_EXCEPTION` | SpEL key evaluation returned `null`, key `error.rate-limiter.rate-limiter-key-eval-exception`. |
| `RateLimiterErrorCode.RATE_LIMITER_GET_IP_EXCEPTION` | `IP` mode has no request context, key `error.rate-limiter.rate-limiter-get-ip-exception`. |

The module ships `i18n/omega/rate-limiter/messages.properties` and `messages_zh_CN.properties` with all Chinese and English text. Together with `omega-i18n-spring-boot-starter` and the Web/Gateway exception handlers, responses are localized according to `Accept-Language`; when i18n is disabled, the exception handler returns the message key.

## Extension and Customization

- **Custom name generator**: implement `RateLimiterNameGenerator` and register it as a bean to replace the default `DefaultRateLimiterNameGenerator` (auto-configuration uses `@ConditionalOnMissingBean`).
- **Dynamic dimensions**: use SpEL in `key` to limit by user, tenant, business ID, or other method arguments without extra code.
- **Custom key prefix**: use `framework.rate-limiter.key-prefix` to isolate Redis keys between environments or businesses.
- **Changing rates**: after modifying `type`, `rate`, or `interval` on the annotation, the next call detects the difference and updates the limiter in Redis.

## Related Documentation

- [Project overview](../README.en.md)
