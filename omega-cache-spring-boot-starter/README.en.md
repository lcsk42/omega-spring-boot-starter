# omega-cache-spring-boot-starter

[简体中文](README.md) | English

> Aggregator module for Omega Cache that manages the cache core contract and Redisson implementation sub-modules.

## Overview

`omega-cache-spring-boot-starter` is a `packaging=pom` aggregator module that organizes Omega's caching capabilities. It contains no production code itself and consists of the following two sub-modules:

- `omega-cache-core-spring-boot-starter`: the unified `Cache` interface, cache retrieval functional interfaces, and the Redis key serializer.
- `omega-cache-redisson-spring-boot-starter`: the `StringRedisTemplate`/Redisson-based cache implementation, distributed locks, bloom filter, and auto-configuration.

The aggregator POM is only used for Maven module management. Business projects should depend directly on the implementation module they need.

## Modules

| Sub-module | Packaging | Description |
| --- | --- | --- |
| [omega-cache-core-spring-boot-starter](omega-cache-core-spring-boot-starter/README.en.md) | `jar` | `Cache` interface, `CacheLoader`, `CacheGetFilter`, `CacheGetIfAbsent`, `RedisKeySerializer` |
| [omega-cache-redisson-spring-boot-starter](omega-cache-redisson-spring-boot-starter/README.en.md) | `jar` | `DistributedCache`, `StringRedisTemplateProxy`, Redisson auto-configuration, Lua scripts, bloom filter |

## Features

- **Unified cache API**: the `Cache` interface covers strings, objects, expiration, Hash, ZSet, Set, and more, with generic serialization support.
- **Penetration/breakdown protection**: `DistributedCache` provides `safeGet`/`safePut` based on `CacheLoader`, Redisson distributed locks, and `RBloomFilter`.
- **Atomic operations**: `putIfAbsent`, `putIfExists`, and `putIfAllAbsent` execute atomically in Redis via Lua scripts.
- **Configurable key prefix**: `RedisKeySerializer` adds a unified prefix and charset to all Redis keys.
- **Ready-to-use auto-configuration**: adding the Redisson implementation module automatically registers `StringRedisTemplateProxy`, the key serializer, and an optional bloom filter.

## Requirements

- Java 21
- Spring Boot 3.3.x
- A Redis server (when using the Redisson implementation)
- Maven 3.9+

## Installation

The aggregator coordinates are `com.lcsk42:omega-cache-spring-boot-starter:1.0.0` (`packaging=pom`). For full caching capabilities, depend on the Redisson implementation module:

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-cache-redisson-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

If you only need the cache contract or a custom cache backend, depend on the core module only:

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-cache-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

After adding `omega-cache-redisson-spring-boot-starter`, auto-configuration activates without manual enablement. Configure the Redis connection and cache settings, then inject `Cache` or `DistributedCache`:

```yaml
framework:
  cache:
    redis:
      prefix: ""          # default is an empty string; set e.g. "omega:" as needed
      prefix-charset: UTF-8
      timeout: 30s
```

```java
@RequiredArgsConstructor
@Service
public class UserService {
    private final DistributedCache cache;

    public UserDTO getUser(Long id) {
        return cache.get("user:" + id, UserDTO.class,
                () -> userMapper.selectById(id), Duration.ofMinutes(10));
    }
}
```

For complete configuration properties, Lua atomic operations, distributed locks, bloom filter usage, and extension options, see the [omega-cache-redisson-spring-boot-starter documentation](omega-cache-redisson-spring-boot-starter/README.en.md).

## Related Documentation

- [omega-cache-core-spring-boot-starter](omega-cache-core-spring-boot-starter/README.en.md)
- [omega-cache-redisson-spring-boot-starter](omega-cache-redisson-spring-boot-starter/README.en.md)
- [Project root README](../README.en.md)
