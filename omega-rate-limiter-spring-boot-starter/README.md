# omega-rate-limiter-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Redisson 的分布式限流组件，通过 `@RateLimiter` / `@RateLimiters` 注解支持全局限流、IP 限流与集群实例限流。

## 简介

`omega-rate-limiter-spring-boot-starter` 通过 AOP 切面拦截标注 `@RateLimiter` 或 `@RateLimiters` 的方法，借助 Redisson 的 `RRateLimiter` 在 Redis 中实现分布式限流。自动配置类 `RateLimiterAutoConfiguration`（`@AutoConfiguration(after = RedissonAutoConfiguration.class)`）通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 自动加载，引入依赖后即生效。

模块依赖 `omega-cache-redisson-spring-boot-starter`、`omega-common-spring-boot-starter`、`omega-i18n-spring-boot-starter` 与 `spring-boot-starter-aop`，运行时需要可用的 Redis 与 `RedissonClient` Bean。

## 功能特性

- `@RateLimiter` 支持 `type`、`name`、`key`（SpEL）、`rate`、`interval`、`unit`、`messageKey`。
- 支持三种限流类型：`GLOBAL`（全局限流）、`IP`（按客户端 IP 限流）、`CLUSTER`（按 Redisson 客户端实例限流）。
- 支持 `@RateLimiters` 在一个方法上组合多个 `@RateLimiter` 规则。
- 限流 Key 支持固定名称、默认方法签名或 SpEL 表达式动态生成，并统一拼接可配置前缀。
- 首次调用时缓存 `RRateLimiter` 实例；当注解中的 `type`、`rate`、`interval` 变化时自动调用 `setRate` 更新配置。
- 默认名称生成器基于方法签名生成稳定名称并按 `Method` 缓存；可通过 Bean 替换。

## 环境要求

- Java 21。
- Spring Boot 3.3.x。
- Redis 与 Redisson（由传递依赖 `omega-cache-redisson-spring-boot-starter` 提供；请按 `redisson-spring-boot-starter` 的要求配置 Redis 连接）。
- Spring AOP（本模块已依赖 `spring-boot-starter-aop`）。
- `IP` 限流模式需要 Servlet 请求上下文。

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-rate-limiter-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

版本来自 `${revision}`（当前 `1.0.0`）；已使用 `omega-bom-spring-boot-starter` 时可省略版本。

## 快速开始

自动配置没有开关属性，引入依赖并配置 Redis 后即生效。本模块只有一个自有配置项：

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

在需要限流的方法上添加 `@RateLimiter`：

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

以上配置表示该方法每 1 秒最多通过 10 次请求，超出后抛出 `RateLimiterException`。注解 `messageKey` 为空时使用默认 Key `error.rate-limiter.too-many-requests`，指定时直接作为国际化消息 Key 从消息包解析，不再接受字面量文案。

## 使用示例

### 注解属性

`@RateLimiter` 仅可标注在方法上：

| 属性 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `type` | `LimitType` / `GLOBAL` | 限流类型：`GLOBAL`、`IP`、`CLUSTER`。 |
| `name` | `String` / `""` | 限流器名称；为空时由 `RateLimiterNameGenerator` 生成方法签名名称。 |
| `key` | `String` / `""` | 限流 Key 后缀（支持 SpEL，如 `#userId`、`#request.orderId`）；求值结果为 `null` 时报错。 |
| `rate` | `int` / `Integer.MAX_VALUE` | 每个时间间隔允许产生的令牌数（即速率）。使用时建议显式配置。 |
| `interval` | `int` / `0` | 速率时间间隔，使用时建议显式配置。 |
| `unit` | `TimeUnit` / `MILLISECONDS` | `interval` 的时间单位。 |
| `messageKey` | `String` / `""` | 国际化消息 Key；为空时使用默认 Key `error.rate-limiter.too-many-requests`。 |

### 全局限流（GLOBAL，默认）

```java
@RateLimiter(name = "item-list", rate = 100, interval = 1, unit = TimeUnit.SECONDS)
@GetMapping("/items")
public Result<List<ItemView>> list() {
    return Result.ok(itemService.list());
}
```

- 限流 Key：`rate-limiter:item-list`（前缀 + `name`）。
- Redisson 速率类型为 `RateType.OVERALL`，所有应用实例共享同一个限流器。

### IP 限流（IP）

```java
@RateLimiter(type = LimitType.IP, name = "login", rate = 5, interval = 1, unit = TimeUnit.MINUTES)
@PostMapping("/login")
public Result<Void> login(@RequestBody LoginRequest request) {
    return Result.ok();
}
```

- 限流 Key 追加客户端 IP：`rate-limiter:login:<ip>`。
- IP 依次从 `X-Forwarded-For`（取第一个）、`X-Real-IP`、`Proxy-Client-IP`、`WL-Proxy-Client-IP`、`HTTP_CLIENT_IP`、`HTTP_X_FORWARDED_FOR` 读取，均无则取 `request.getRemoteAddr()`，并经过 `NetworkUtil.getMultistageReverseProxyIp` 处理。
- 每个 IP 对应独立 Key，速率类型仍为 `RateType.OVERALL`；不存在请求上下文时抛出“限流获取 IP 失败”错误。

### 集群实例限流（CLUSTER）

```java
@RateLimiter(type = LimitType.CLUSTER, name = "report-export", rate = 2, interval = 1, unit = TimeUnit.SECONDS)
@GetMapping("/reports/export")
public Result<String> export() {
    return Result.ok(reportService.export());
}
```

- 限流 Key 追加 `redissonClient.getId()`：`rate-limiter:report-export:<nodeId>`。
- Redisson 速率类型为 `RateType.PER_CLIENT`，即按 Redisson 客户端实例独立限流，适合集群中每个节点分别控制速率的场景。

### SpEL 动态 Key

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

- `key` 通过 `ExpressionUtils.eval(key, target, method, args)` 求值，可使用方法参数名（如 `#userId`）。求值返回 `null` 时抛出“限流 Key 解析错误”。
- 最终 Key 为 `rate-limiter:order-create:<userId>`；`key` 为空时省略该段，`name` 为空时使用默认方法签名名称。

### 组合多个限流规则（`@RateLimiters`）

`@RateLimiter` 本身未声明 `@Repeatable`，同一方法需要多个限流规则时使用 `@RateLimiters`：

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

- 规则按声明顺序依次校验；任意一条无法获取令牌时抛出携带该条 `messageKey`（为空时使用默认 Key）的 `RateLimiterException`。
- 前面规则已获取的令牌不会因后续规则失败而退回。

### Key 生成与限流器更新

- 最终 Key 由 `CacheUtil.buildKey(configuration.getKeyPrefix(), name, key, suffix)` 生成，空段会被跳过并用 `:` 连接。
- `name` 为空时使用 `RateLimiterNameGenerator`；默认 `DefaultRateLimiterNameGenerator` 生成 `全限定类名.方法名(参数类型描述符)`（基本类型使用 JVM 编码如 `I`，引用类型如 `Ljava.lang.String;`，数组以 `[` 表示），并按 `Method` 缓存在 `ConcurrentHashMap` 中。
- 后缀规则：`IP` 追加客户端 IP，`CLUSTER` 追加 `redissonClient.getId()`，`GLOBAL` 不追加。
- 每次调用会检查缓存 `RRateLimiter` 的当前配置（`rateType`、`rate`、`rateInterval`），与注解不一致时调用 `setRate` 后再执行 `tryAcquire()`。每次只申请 1 个令牌。

## 配置项

| 配置项 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `framework.rate-limiter.key-prefix` | `String` / `rate-limiter` | 限流 Key 的固定前缀，拼接在 `name`、`key` 和后缀之前。 |

Redis 连接（如 `spring.data.redis.host`、`spring.data.redis.port`）由 `redisson-spring-boot-starter` 读取，请按其文档配置。模块没有启用/禁用开关配置。

## 异常与错误码

| 类型 | 说明 |
| --- | --- |
| `RateLimiterException` | 继承 `ServiceException`；未获取到令牌时抛出，消息 Key 来自 `@RateLimiter.messageKey`（为空时使用 `error.rate-limiter.too-many-requests`）。 |
| `RateLimiterErrorCode.RATE_LIMITER_EXCEPTION` | 限流执行过程中的意外异常被包装为该错误，消息 Key `error.rate-limiter.rate-limiter-exception`。 |
| `RateLimiterErrorCode.RATE_LIMITER_KEY_EVAL_EXCEPTION` | SpEL Key 求值返回 `null`，消息 Key `error.rate-limiter.rate-limiter-key-eval-exception`。 |
| `RateLimiterErrorCode.RATE_LIMITER_GET_IP_EXCEPTION` | `IP` 模式缺少请求上下文，消息 Key `error.rate-limiter.rate-limiter-get-ip-exception`。 |

模块内置 `i18n/omega/rate-limiter/messages.properties` 与 `messages_zh_CN.properties` 消息包提供全部中英文文案，配合 `omega-i18n-spring-boot-starter` 与 Web/Gateway 异常处理器按请求 `Accept-Language` 返回本地化消息；未启用 i18n 时异常处理器返回 messageKey。

## 扩展与自定义

- **自定义名称生成器**：实现 `RateLimiterNameGenerator` 并注册为 Bean，替换默认的 `DefaultRateLimiterNameGenerator`（自动配置带 `@ConditionalOnMissingBean`）。
- **动态限流维度**：通过 `key` 的 SpEL 表达式按用户、租户或业务 ID 等参数维度限流，无需扩展代码。
- **自定义 Key 前缀**：通过 `framework.rate-limiter.key-prefix` 隔离不同环境或业务使用的 Redis Key。
- **调整速率**：修改注解上的 `type`、`rate`、`interval` 后，下次调用会自动检测配置差异并更新 Redis 中的限流器。

## 相关文档

- [项目总览](../README.md)
