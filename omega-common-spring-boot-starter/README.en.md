# omega-common-spring-boot-starter

[简体中文](README.md) | English

> Common utilities module of Omega, bundling distributed IDs, JWT, user context, SpEL expressions, time and network helpers, thread pools, and MapStruct converters.

## Overview

`omega-common-spring-boot-starter` is the general-purpose capability module of Omega and depends on `omega-design-pattern-spring-boot-starter` (which transitively brings in the core and convention modules). Apart from auto-configuring a primary task executor, its features are provided as static utilities, interfaces, and builders. Add the dependency and use them directly; no manual activation is required.

## Features

- **Primary task executor auto-configuration**: `CommonAutoConfiguration` is ordered before `TaskExecutionAutoConfiguration` and registers a `@Primary Executor` bean named `taskExecutor`, built with `ThreadPoolBuilder` defaults, the `default-pool-` thread name prefix, and non-daemon threads.
- **Distributed IDs**: `IdUtil` provides standard/compact UUIDs, worker ID calculation from hostname and MAC address, datacenter ID calculation from IP address, and Snowflake shortcuts; `Snowflake` generates 64-bit IDs (1 unused bit, 41-bit timestamp, 5-bit datacenter, 5-bit worker, 12-bit sequence; custom epoch `1577808000000L`, i.e. 2020-01-01 00:00:00 UTC+8), and `parseId` extracts the components.
- **JWT**: `JwtUtil`, backed by JJWT, supports generation, parsing, validation, claim extraction, expiration checks, and refresh, with the `Bearer ` prefix, a default expiry of 10 minutes, and issuer `Omega`.
- **User context**: `UserContext` stores `BaseUserInfoDTO` in a `TransmittableThreadLocal` and provides `setUser`, `getUser`, `getUserId`, and `removeUser`.
- **SpEL expressions**: `ExpressionUtils.eval(script, target, method, args...)` evaluates SpEL expressions with method parameters exposed as named variables; it returns `null` for blank or invalid expressions.
- **Time utilities**: `LocalDateTimeUtil` converts timestamps and formats the current time; `DatePattern` defines common date patterns with cached `DateTimeFormatter` instances; `TimeStringTemplateUtil` formats time placeholders in name templates and sanitizes illegal filename characters.
- **Network utilities**: `NetworkUtil` converts IPv4 addresses, detects private IPs, extracts proxy IPs, and resolves the local address; `IpUtil` detects private IPs and performs offline IP region lookups via `Ip2regionSearcher`.
- **Word-number encoding**: `WordNumberUtil` encodes and decodes between non-negative `long` values and base-2048 word sequences; `WordList` ships 10 BIP-39 word lists: Simplified/Traditional Chinese, English, Japanese, Korean, French, Czech, Italian, Portuguese, and Spanish.
- **Thread pool utilities**: `ThreadPoolBuilder` and `ThreadFactoryBuilder` offer fluent construction; `EagerThreadPoolExecutor` + `TaskQueue` support eager task consumption; `RejectedProxyUtil` adds rejection counting and logging; `GlobalThreadPool` and `ThreadUtil` provide a global pool and convenience execution methods.
- **MapStruct converter interfaces**: `BaseConverter` provides default date/time and string conversion methods, while `BiConverter<S, T>` and `TriConverter<P, T, V>` define bi-directional/tri-directional single-object and list conversion contracts.

## Requirements

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-common-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

`CommonAutoConfiguration` takes effect automatically after the dependency is added; no manual activation is needed. The module has no configuration properties, and all other utilities can be called statically.

`ThreadPoolBuilder` defaults are: core pool size computed at 20% CPU utilization (that is, 5 times the CPU core count), maximum pool size about 1.5 times the core size, 30-second keep-alive, a `LinkedBlockingQueue(4096)` work queue, the `AbortPolicy` rejection handler, and non-daemon threads. The auto-configured `taskExecutor` uses the `default-pool-` thread name prefix.

## Usage

### User context and JWT

```java
UserContext.setUser(BaseUserInfoDTO.of(1L, "omega", "token"));
try {
    Long userId = UserContext.getUserId();
} finally {
    UserContext.removeUser();
}

String secret = "01234567890123456789012345678901";
String token = JwtUtil.generateToken(Map.of("userId", 1L, "username", "omega"), secret, 1800);
String header = JwtUtil.TOKEN_PREFIX + token; // "Bearer <token>"

Optional<Claims> claims = JwtUtil.parseToken(header, secret);
boolean valid = JwtUtil.validateToken(header, secret);
Optional<String> renewed = JwtUtil.refreshToken(header, secret); // raw token without the Bearer prefix
```

> `parseToken`, `validateToken`, `getClaim`, `getExpirationDate`, and `refreshToken` all expect a header value with the `Bearer ` prefix; `generateToken` returns a raw token without the prefix. `generateToken` throws `IllegalArgumentException` for a blank secret, and the secret length must satisfy HMAC-SHA requirements.

### Distributed IDs

```java
String uuid = IdUtil.generateStandardUuid();
String compact = IdUtil.generateCompactUuid();
long id = IdUtil.getSnowflakeNextId();
String idString = IdUtil.getSnowflakeNextIdString();

Snowflake snowflake = IdUtil.getSnowflake(); // singleton cached in Singleton
SnowflakeIdInfo info = snowflake.parseId(id);

// Explicitly specify workerId / datacenterId (both range from 0 to 31)
Snowflake custom = new Snowflake(IdUtil.generateWorkerId(5), IdUtil.generateDatacenterId(5));
```

The default `Snowflake` constructor generates workerId and datacenterId automatically; when the sequence is exhausted within a millisecond it waits for the next millisecond, and clock rollback throws `RuntimeException`.

### SpEL expressions

```java
Method method = DemoService.class.getMethod("greet", String.class, int.class);
Object value = ExpressionUtils.eval("#name + '-' + #count", target, method, "world", 3); // "world-3"
```

Method parameter names are discovered via `DefaultParameterNameDiscoverer` and can be referenced as `#parameterName` (target methods must retain parameter names; the repository root POM configures `-parameters`); the root object is `ExpressionInvokeContext` (containing `method`, `args`, and `target`). Blank expressions or evaluation errors return `null`.

### Time and template utilities

```java
String now = LocalDateTimeUtil.nowString(DatePattern.NORM_DATE_TIME);
LocalDateTime time = LocalDateTimeUtil.of(System.currentTimeMillis());

String fileName = TimeStringTemplateUtil.format("report-{datetime}.xlsx");
String custom = TimeStringTemplateUtil.format("report-{yyyy-MM-dd}", LocalDateTime.now());
```

`TimeStringTemplateUtil` supports the shortcuts `date`, `time`, `datetime`, `timestamp`, `iso`, `year`, `month`, `day`, `hour`, `minute`, and `second` (case-insensitive), as well as raw JDK date-time patterns. After formatting, `\ / : * ? " < > |` and control characters are replaced with `_`, and invalid patterns keep their placeholder unchanged.

### Word-number encoding

```java
String encoded = WordNumberUtil.encode(ChineseSimplified.INSTANCE, 123456789L);
long decoded = WordNumberUtil.decode(ChineseSimplified.INSTANCE, encoded); // 123456789
```

`WordNumberUtil` uses `-` as the default separator and also provides overloads for custom separators; `WordList` offers `getWordList`, `getWord(int)`, and `getIndex(String)`.

### Thread pools

```java
ThreadPoolExecutor executor = ThreadPoolBuilder.builder()
        .threadFactory("biz-pool", false)
        .corePoolSize(4)
        .maximumPoolSize(8)
        .keepAliveTime(60, TimeUnit.SECONDS)
        .workQueue(new LinkedBlockingQueue<>(1024))
        .rejected(new ThreadPoolExecutor.CallerRunsPolicy())
        .build();

ThreadUtil.execute(() -> { /* execute in the global thread pool */ });
Future<String> future = ThreadUtil.submit(() -> "done");
```

`ThreadPoolBuilder.build()` requires a non-empty thread name prefix when no custom thread factory is set; if `maximumPoolSize` is smaller than the current `corePoolSize`, the core size is lowered automatically. `ThreadFactoryBuilder` names threads as `<prefix>-<incrementing counter>`. `GlobalThreadPool` initializes its global pool at class-load time with the `global` prefix and non-daemon threads, and can be shut down via `shutdown()` / `shutdown(true)`.

### Network utilities

```java
boolean inner = NetworkUtil.isInnerIP("192.168.1.1");        // true
long ipNumber = NetworkUtil.ipv4ToLong("127.0.0.1");         // 2130706433
String proxyIp = NetworkUtil.getMultistageReverseProxyIp("unknown, 1.2.3.4"); // 1.2.3.4

boolean innerIpv4 = IpUtil.isInnerIpv4("10.0.0.1");          // true
String region = IpUtil.getIpv4Address("8.8.8.8");            // requires an Ip2regionSearcher bean
```

`IpUtil.getIpv4Address` returns the literal `"内网 IP"` (private IP) for private/loopback addresses; otherwise it queries `Ip2regionSearcher.memorySearch` and joins non-null `country|region|province|city|isp` values with `|`.

### MapStruct converter interfaces

```java
public interface OrderConverter extends BiConverter<Order, OrderDTO> {

    @Override
    Order toS(OrderDTO dto);

    @Override
    OrderDTO toT(Order order);

    @Override
    List<Order> toS(List<OrderDTO> tList);

    @Override
    List<OrderDTO> toT(List<Order> sList);
}
```

`BaseConverter` also provides default methods `toLong(LocalDateTime)`, `toLocalDateTime(Long)`, `toString(LocalDateTime, DateTimeFormatter)`, and `toLocalDateTime(String, DateTimeFormatter)`. The methods in `BiConverter` are annotated with `@InheritInverseConfiguration` so MapStruct's processor can generate implementations.

## Configuration Reference

This module defines no custom configuration properties and ships no `default-*.yml`; no entries in `application.yml` are required.

## Extension and Customization

- Use `ThreadPoolBuilder`, `ThreadFactoryBuilder`, `EagerThreadPoolExecutor`, `TaskQueue`, and `RejectedProxyUtil` to create or enhance custom thread pools, or manage the global pool lifecycle via `GlobalThreadPool.init()` / `shutdown`.
- Implement `WordList` to supply a custom vocabulary; `WordNumberUtil` expects a list that can represent indices 0-2047.
- `IpUtil.getIpv4Address` requires an `Ip2regionSearcher` bean in the application context; this module does not register one automatically.
- Extend `BaseConverter`, `BiConverter`, or `TriConverter` to define business object conversion interfaces; the module already includes the `mapstruct` dependency and provides `mapstruct-processor` (`provided`).

## Related Documentation

- [Project Overview](../README.en.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.en.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
- [omega-design-pattern-spring-boot-starter](../omega-design-pattern-spring-boot-starter/README.en.md)
