# omega-cache-core-spring-boot-starter

[简体中文](README.md) | English

> Cache core contract module defining the unified Cache interface, retrieval callbacks, and Redis key serializer.

## Overview

`omega-cache-core-spring-boot-starter` provides the foundational abstractions of the Omega cache module and contains no auto-configuration or concrete cache implementation. It defines the backend-independent `Cache` interface, three functional callback interfaces, and `RedisKeySerializer` for applying a unified Redis key prefix.

This module depends on `spring-boot-starter-data-redis`, `jakarta.validation-api`, and `omega-json-jackson-spring-boot-starter`; the concrete Redis implementation is provided by `omega-cache-redisson-spring-boot-starter`.

## Features

- **Unified `Cache` interface**:
  - Basic key-value operations: `get`, `getOrDefault`, `put`, `putIfAbsent`, `putIfExists`, `putIfAllAbsent`, `delete`, `exists`.
  - Counters and expiration: `incr`, `decr`, `expire`, `ttl` (milliseconds by default).
  - Hash: `hSet`, `hGet`, `hExists`, `hDelete`.
  - ZSet: `zAdd`, `zScore`, `zRank`, `zSize`, `zRemove`, `zRemoveRangeByScore`, `zRemoveRangeByRank`, `zRangeByScore`, `zCountRangeByScore`, `zSum`.
  - Set: `sAdd`, `sRemove`, `sMembers`, `sIsMember`, `sSize`.
  - Native instance: `getInstance()` returns the underlying cache component.
- **Default methods**: convenience overloads based on `getDefaultTimeOut()`, plus `get(key)`, `getOrDefault(key, defaultValue)`, `hGet(key)`, `sMembers(key)`, `zRangeByScore(key, min, max)`, and more.
- **Functional callbacks**: `CacheLoader<T>`, `CacheGetFilter<T>`, and `CacheGetIfAbsent<T>` for cache loading, filtering, and miss handling.
- **Key serializer**: `RedisKeySerializer` implements Spring Data Redis `RedisSerializer<String>` and `InitializingBean` to apply a unified key prefix.

## Requirements

- Java 21
- Spring Boot 3.3.x

## Installation

Maven coordinates: `com.lcsk42:omega-cache-core-spring-boot-starter:1.0.0`.

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-cache-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module has no auto-configuration and does not register a `Cache` bean by itself. Use it together with `omega-cache-redisson-spring-boot-starter` or a custom implementation.

## Quick Start

Inject the `Cache` bean provided by an implementation module and use it directly:

```java
@Service
@RequiredArgsConstructor
public class DemoService {

    private final Cache cache;

    public void demo() {
        UserDTO user = cache.get("user:1", UserDTO.class);
        cache.put("user:1", user, Duration.ofMinutes(10));
        boolean added = cache.putIfAbsent("lock:user:1", "1", Duration.ofSeconds(5));
        long ttl = cache.ttl("user:1");
        cache.delete("lock:user:1");
    }
}
```

Parameters of `Cache` methods carry Jakarta Validation annotations (such as `@NotBlank` and `@NotNull`), expressing constraints like non-blank keys in the API contract.

## Usage

### Functional callbacks

```java
CacheLoader<UserDTO> loader = () -> userMapper.selectById(1L);
CacheGetFilter<String> filter = key -> deletedKeys.contains(key);
CacheGetIfAbsent<String> onAbsent = key -> log.warn("Cache miss: {}", key);
```

- `CacheLoader<T>`: `T get()`, loads a value on a cache miss.
- `CacheGetFilter<T>`: `boolean filter(T param)`, returns `true` when the value should be filtered out (treated as invalid).
- `CacheGetIfAbsent<T>`: `void accept(T param)`, runs when the cache misses or the result is invalid.

These callbacks are consumed by `get`/`safeGet` in `DistributedCache`; see [omega-cache-redisson-spring-boot-starter](../omega-cache-redisson-spring-boot-starter/README.en.md) for details.

### RedisKeySerializer

```java
RedisKeySerializer serializer = new RedisKeySerializer("omega:", "UTF-8");
serializer.afterPropertiesSet();

byte[] bytes = serializer.serialize("user:1"); // omega:user:1
String key = serializer.deserialize(bytes);    // omega:user:1
```

- `serialize(key)` returns the bytes of `keyPrefix + key` encoded with the configured charset.
- `deserialize(bytes)` decodes with the same charset and does not remove the prefix; it returns `null` for `null` bytes.
- If `afterPropertiesSet()` was not called, the charset is resolved on first use; when `charsetName` is `null`, it falls back to UTF-8.

## Configuration Reference

This module has no configuration properties of its own. `RedisKeySerializer` is constructed by `omega-cache-redisson-spring-boot-starter` from `framework.cache.redis.prefix` and `framework.cache.redis.prefix-charset`.

## Extension and Customization

- Implement the `Cache` interface to plug in another cache backend (for example, a local cache); the implementation is responsible for serialization and expiration.
- Default methods in `Cache` delegate to `Duration` or `Class<T>` overloads, so custom implementations only need to provide the core abstract methods.
- `CacheLoader`, `CacheGetFilter`, and `CacheGetIfAbsent` are functional interfaces and can be used with lambdas or method references.

## Related Documentation

- [omega-cache-spring-boot-starter (aggregator)](../README.en.md)
- [omega-cache-redisson-spring-boot-starter](../omega-cache-redisson-spring-boot-starter/README.en.md)
- [Project root README](../../README.en.md)
