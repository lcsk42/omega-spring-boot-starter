# omega-idempotent-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Redisson 与 Redis 的幂等组件，提供 `@Idempotent` 注解以及参数、SpEL、Token、MQ 四种幂等实现。

## 简介

`omega-idempotent-spring-boot-starter` 通过 AOP 切面拦截标注 `@Idempotent` 的方法，在不同场景下执行并发防重或消费幂等校验。自动配置类为 `IdempotentAutoConfiguration`（`@AutoConfiguration(after = RedissonAutoConfiguration.class)`），通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 自动加载，无需手动开启。

模块依赖 `omega-cache-redisson-spring-boot-starter`、`omega-common-spring-boot-starter` 与 `omega-i18n-spring-boot-starter`，运行时需要可用的 Redis 以及 `RedissonClient`、`DistributedCache` Bean。

## 功能特性

- `@Idempotent` 注解支持 `name`、`key`（SpEL）、`type`、`scene`、`timeout`、`unit`、`messageKey`、`uniqueKeyPrefix`。
- RestAPI 场景：
  - `PARAM`：按请求路径、当前用户 ID 与方法参数 MD5 生成锁 Key，使用 Redisson `RLock` 防止并发重复提交。
  - `SPEL`：按 `uniqueKeyPrefix`、`name`、SpEL Key 生成锁 Key，使用 Redisson `RLock`。
  - `TOKEN`：从请求头或参数读取一次性 Token 并在缓存中删除，内置 `GET /idempotent/token` 申请接口。
- MQ 场景：使用 Redis Lua 脚本 `SET NX PX` 记录 `consuming` / `consumed` 状态，配合 RocketMQ 重试语义处理重复消费。
- 默认名称生成器与方法参数 MD5 计算；支持通过 Bean 替换名称生成器与处理器实现。
- 自动注册 `IdempotentAspect`、`IdempotentNameGenerator`、各幂等处理器与 `IdempotentTokenController`。

## 环境要求

- Java 21。
- Spring Boot 3.3.x。
- Redis 与 Redisson（由传递依赖 `omega-cache-redisson-spring-boot-starter` 提供；请按 `redisson-spring-boot-starter` 的要求配置 Redis 连接）。
- Spring AOP（本模块已依赖 `spring-boot-starter-aop`）。
- RestAPI 的 TOKEN 模式需要 Servlet 请求上下文（PARAM 模式缺少请求上下文时使用空路径与 `user-id=0`）。

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-idempotent-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

版本来自 `${revision}`（当前 `1.0.0`）；已使用 `omega-bom-spring-boot-starter` 时可省略版本。

## 快速开始

本模块**没有独立的 `framework.idempotent.*` 配置项**，依赖 Redis/Redisson 与缓存模块配置：

```yaml
spring:
  data:
    redis:
      host: 127.0.0.1
      port: 6379
framework:
  cache:
    redis:
      prefix: ""
```

> `framework.cache.redis.prefix` 默认值为空字符串，由 `omega-cache-redisson-spring-boot-starter` 的 `RedisKeySerializer` 作用于通过 `DistributedCache`/`StringRedisTemplate` 读写的键（Token 与 MQ 状态键）；Redisson 锁使用的 `RedissonClient` 键不经过该序列化器。

在需要防重的方法上添加 `@Idempotent`，默认使用 `scene = RESTAPI`、`type = PARAM`：

```java
@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Idempotent(messageKey = "error.idempotent.repeat-operation")
    @PostMapping
    public Result<Long> create(@RequestBody OrderCreateRequest request) {
        return Result.ok(orderService.create(request));
    }
}
```

同一用户、同一请求路径、同一参数 JSON 的请求在方法执行期间并发进入时，只有第一个请求能获取 Redisson 锁，其余请求抛出 `ClientException`。注解 `messageKey` 为空时默认使用 `error.idempotent.repeat-operation`；指定时直接作为国际化消息 Key 从消息包解析，不再接受字面量文案。

## 使用示例

### 注解属性

`@Idempotent` 仅可标注在方法上：

| 属性 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `name` | `String` / `""` | 幂等名称；为空时由 `IdempotentNameGenerator` 生成。仅 `SPEL` 与 `MQ` 模式使用。 |
| `key` | `String` / `""` | SpEL 表达式（如 `#id`、`#request.orderNo`），求值结果为 `null` 时抛出 `IdempotentException`。仅 `SPEL` 与 `MQ` 模式使用。 |
| `type` | `IdempotentTypeEnum` / `PARAM` | 幂等类型：`PARAM`、`TOKEN`、`SPEL`。`MQ` 场景下工厂固定选择 MQ SpEL 处理器。 |
| `scene` | `IdempotentSceneEnum` / `RESTAPI` | 幂等场景：`RESTAPI`、`MQ`。 |
| `timeout` | `long` / `60` | 超时时间，仅 `MQ` 模式用于状态键过期时间；单位由 `unit` 指定。 |
| `unit` | `TimeUnit` / `SECONDS` | `timeout` 的时间单位。 |
| `messageKey` | `String` / `""` | 国际化消息 Key；为空时使用默认 Key `error.idempotent.repeat-operation`。 |
| `uniqueKeyPrefix` | `String` / `""` | 幂等 Key 前缀，仅 `SPEL` 与 `MQ` 模式使用。 |

### 模式总览

| scene | type | 处理器 | Key 生成 | 行为 |
| --- | --- | --- | --- | --- |
| `RESTAPI` | `PARAM`（默认） | `IdempotentParamExecuteHandler` | `idempotent:context-path:<servletPath>:user-id:<userId>:md5:<args 的 Jackson JSON 的 MD5>` | 方法执行期间持有 Redisson 锁，结束后或异常时释放锁。 |
| `RESTAPI` | `SPEL` | `IdempotentSpELByRestAPIExecuteHandler` | `CacheUtil.buildKey(uniqueKeyPrefix, name, SpEL 结果)`，空段跳过，以 `:` 连接 | 方法执行期间持有 Redisson 锁，结束后或异常时释放锁。 |
| `RESTAPI` | `TOKEN` | `IdempotentTokenExecuteHandler` | 请求头 `Idempotent-Token` 或参数 `idempotentToken` | 删除一次性 Token；缺失或删除失败抛出 `ClientException`。 |
| `MQ` | 任意（实际固定为 SpEL 处理器） | `IdempotentSpELByMQExecuteHandler` | 与 RESTAPI SPEL 相同 | 通过 Lua 脚本写入 `consuming` / `consumed` 状态，过期时间为 `timeout`（单位由 `unit` 指定）。 |

> `IdempotentExecuteHandlerFactory` 在 `scene=MQ` 时固定返回 `IdempotentSpELByMQExecuteHandler`，与 `type` 取值无关；建议仍显式写 `type = IdempotentTypeEnum.SPEL` 以表达意图。

### RESTAPI + PARAM

`PARAM` 模式不使用注解上的 `name`、`key`、`uniqueKeyPrefix`、`timeout`、`unit`，Key 完全由请求上下文与方法参数决定：

- `servletPath` 取当前 `HttpServletRequest.getServletPath()`，无请求时为空白。
- `userId` 取 `UserContext.getUserId()`；取不到时记录 WARN 日志并使用 `0`。
- `md5` 为 `joinPoint.getArgs()` 经 Jackson 序列化后的 MD5（无参数时为空）。

锁通过 `redissonClient.getLock(lockKey).tryLock()` 获取，失败时抛出携带注解 `messageKey`（为空时使用默认 Key `error.idempotent.repeat-operation`）的 `ClientException`；成功后在方法返回或抛出异常时释放。

### RESTAPI + SPEL

```java
@Idempotent(
        type = IdempotentTypeEnum.SPEL,
        name = "order-create",
        key = "#request.orderNo",
        uniqueKeyPrefix = "idem",
        messageKey = "error.idempotent.repeat-operation")
@PostMapping
public Result<Long> create(@RequestBody OrderCreateRequest request) {
    return Result.ok(orderService.create(request));
}
```

- `key` 为 SpEL 表达式，通过 `ExpressionUtils.eval(key, target, method, args)` 求值，可使用 `#参数名`（如 `#request.orderNo`、`#id`）。
- Key 由 `CacheUtil.buildKey(uniqueKeyPrefix, name, key)` 拼接；`name` 为空时使用 `IdempotentNameGenerator`，默认生成 `类名:方法名[:参数 JSON 的 MD5]`。
- `key` 求值返回 `null` 时抛出 `IdempotentException("Idempotency Key Parsing Error")`。
- 与 `PARAM` 一样只在方法执行期间持锁：方法结束后锁释放，相同请求可再次执行，适用于防止并发重复执行而非长期去重。

### RESTAPI + TOKEN

1. 调用内置接口申请 Token：`GET /idempotent/token`（可选查询参数 `expiredMillis`，默认有效期 `60000` 毫秒，即 60 秒）。接口返回形如 `idempotent:token:<uuid>` 的字符串，并写入 `DistributedCache`。
2. 在请求中携带 Token：请求头 `Idempotent-Token: idempotent:token:...`，或参数 `idempotentToken`（请求头优先）。
3. 在目标方法上标注：

```java
@Idempotent(type = IdempotentTypeEnum.TOKEN,
        messageKey = "error.idempotent.idempotent-token-delete-error")
@PostMapping("/submit")
public Result<Void> submit(@RequestBody FormRequest request) {
    return Result.ok();
}
```

处理逻辑：

- 未携带 Token：抛出 `ClientException`，错误码 `IdempotentErrorCode.IDEMPOTENT_TOKEN_NULL_ERROR`，消息 Key 为 `error.idempotent.idempotent-token-null-error`。
- Token 不存在或已被使用（`DistributedCache.delete(token)` 返回 `false`）：抛出 `ClientException`，错误码 `IDEMPOTENT_TOKEN_DELETE_ERROR`；消息取注解 `messageKey`（为空时使用 `error.idempotent.repeat-operation`），均为国际化 Key。
- Token 在进入方法前即被删除，不会因目标方法异常而恢复；`name`、`key`、`uniqueKeyPrefix`、`timeout`、`unit` 在 Token 模式下不生效，有效期由申请 Token 时的 `expiredMillis` 决定。

### MQ 场景

```java
@Idempotent(
        scene = IdempotentSceneEnum.MQ,
        type = IdempotentTypeEnum.SPEL,
        name = "order-paid-consume",
        key = "#message.orderNo",
        timeout = 5,
        unit = TimeUnit.MINUTES)
public void onMessage(OrderPaidMessage message) {
    // 消费逻辑
}
```

MQ 模式使用 `lua/set_if_absent_and_get.lua`：

1. 调用 `SET key CONSUMING NX PX <timeout 毫秒>`。Key 不存在时写入 `consuming` 并返回 `null`，继续执行目标方法。
2. Key 已存在时返回旧值：
   - 旧值为 `consuming`：抛出 `RepeatConsumptionException(true)`，切面会继续抛出，表示消息仍在处理，便于 RocketMQ 通过重试队列再次投递。
   - 旧值为 `consumed`：抛出 `RepeatConsumptionException(false)`，切面捕获后直接返回 `null` 且不执行目标方法，表示消息已处理完成。
3. 目标方法成功后，后置处理将 Key 更新为 `consumed`，过期时间仍为 `timeout`（单位由 `unit` 指定）。
4. 目标方法抛出其他异常时，异常处理会删除该 Key 并重新抛出异常，便于消息重试。
5. Key 生成复用 `KeyUtil`，需正确配置 `key`（SpEL）和/或 `name`、`uniqueKeyPrefix`。

### 切面执行流程

`IdempotentAspect` 的切点为 `@annotation(com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent)`，支持从实现类方法或接口方法查找注解。执行顺序为：解析处理器 → `handler.execute(...)` → 执行目标方法 → `handler.postProcessing()`；`RepeatConsumptionException` 按 `error` 标志决定返回 `null` 或继续抛出；其他异常调用 `handler.exceptionProcessing()` 后原样抛出；`finally` 中清理 `IdempotentContext`。

## 配置项

本模块不定义自己的配置属性，也不提供 `framework.idempotent.*` 配置键。相关配置来自依赖模块：

| 配置项 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `framework.cache.redis.prefix` | `String` / `""` | 由 `omega-cache-redisson-spring-boot-starter` 定义的 Redis Key 前缀，影响 Token 与 MQ 状态键。 |
| `framework.cache.redis.prefix-charset` | `String` / `UTF-8` | Key 前缀字符集。 |
| `framework.cache.redis.timeout` | `Duration` / `30s` | 缓存模块默认超时时间（`DistributedCache` 默认超时）。 |

Redis 连接（如 `spring.data.redis.host`、`spring.data.redis.port`）由 `redisson-spring-boot-starter` 读取，请按其文档配置。

## 异常与错误码

| 类型 | 说明 |
| --- | --- |
| `ClientException` | 锁获取失败（消息 Key 来自 `@Idempotent.messageKey`）或 Token 缺失/失效。由 `GlobalExceptionHandler` 统一转换（引入 `omega-web` 时）。 |
| `IdempotentException` | 面向配置/使用错误的技术异常 `RuntimeException`；找不到支持的处理组合，或 SpEL Key 求值失败。 |
| `RepeatConsumptionException` | 运行时异常，携带 `Boolean error`；仅在 MQ 模式内部流转，`error=false` 时切面返回 `null`，`error=true` 时抛出。 |
| `IdempotentErrorCode.IDEMPOTENT_TOKEN_NULL_ERROR` | Token 为空，消息 Key `error.idempotent.idempotent-token-null-error`，文案由消息包提供。 |
| `IdempotentErrorCode.IDEMPOTENT_TOKEN_DELETE_ERROR` | Token 已被使用或失效，消息 Key `error.idempotent.idempotent-token-delete-error`，文案由消息包提供。 |

模块内置 `i18n/omega/idempotent/messages.properties` 与 `messages_zh_CN.properties` 消息包，包含 `error.idempotent.repeat-operation`、`error.idempotent.idempotent-token-null-error`、`error.idempotent.idempotent-token-delete-error` 等键。配合 `omega-i18n-spring-boot-starter` 与 `omega-web` 的全局异常处理器，可按请求 `Accept-Language` 返回中文或英文消息；未启用 i18n 时异常处理器返回 messageKey。

## 扩展与自定义

- **自定义幂等名称生成**：实现 `IdempotentNameGenerator` 并注册为 Bean，替换默认的 `DefaultIdempotentNameGenerator`（自动配置带 `@ConditionalOnMissingBean`）。
- **替换处理器**：自动配置为 `IdempotentParamService`、`IdempotentTokenService`、`IdempotentSpELByRestAPIExecuteHandler`、`IdempotentSpELByMQExecuteHandler` 均提供了 `@ConditionalOnMissingBean` Bean；处理器工厂按这些类型从 `ApplicationContextHolder` 获取实现，声明同类型 Bean 即可替换。
- **Token 接口**：`IdempotentTokenController` 自动注册在 `/idempotent` 路径下，提供 `GET /idempotent/token`；如不需要可自行调整其注册方式。

## 相关文档

- [项目总览](../README.md)
