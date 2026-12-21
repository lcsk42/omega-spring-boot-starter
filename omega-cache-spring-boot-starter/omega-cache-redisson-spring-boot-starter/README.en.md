# omega-cache-redisson-spring-boot-starter

[简体中文](README.md) | English

> Omega cache implementation based on StringRedisTemplate and Redisson, offering automatic serialization, Lua atomic operations, distributed locks, and a bloom filter.

## Overview

`omega-cache-redisson-spring-boot-starter` is the Redis implementation module of `Cache`/`DistributedCache`. Through `RedissonAutoConfiguration`, it automatically registers the key serializer, `StringRedisTemplateProxy`, and an optional `RBloomFilter<String>` bean. The core implementation `StringRedisTemplateProxy` delegates cache operations to `StringRedisTemplate` and uses Redisson for distributed locks and bloom filters.

The auto-configuration class is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, so it activates automatically after adding the dependency; no manual enablement is required.

## Features

- **Unified key prefixing**: creates `RedisKeySerializer` and installs it as the `StringRedisTemplate` keySerializer, prefixing keys according to `framework.cache.redis.prefix`.
- **Automatic JSON serialization**: non-`String` values are serialized with `JacksonUtil.toJSON` and deserialized into the requested type with `JacksonUtil.toBean`.
- **Complete cache operations**: implements the value, expiration, counter, Hash, ZSet, and Set operations of `Cache`; `getInstance()` returns the underlying `StringRedisTemplate`.
- **Lua atomic writes**: `putIfAbsent`, `putIfExists`, and `putIfAllAbsent` execute atomically via `lua/putIfAbsent.lua`, `lua/putIfExists.lua`, and `lua/putIfAllAbsent.lua`.
- **Cache breakdown and penetration protection**: `get`, `safeGet`, and `safePut` in `DistributedCache` support `CacheLoader`, Redisson `RLock` distributed locks, `RBloomFilter`, and filter/miss callbacks.
- **Configurable bloom filter**: optionally obtains and initializes a bloom filter from `RedissonClient`.

## Requirements

- Java 21
- Spring Boot 3.3.x
- A Redis server
- `StringRedisTemplate` and `RedissonClient` are provided by Spring Boot/Redisson after adding `redisson-spring-boot-starter`

## Installation

Maven coordinates: `com.lcsk42:omega-cache-redisson-spring-boot-starter:1.0.0`.

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-cache-redisson-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module depends on `omega-core-spring-boot-starter`, `omega-cache-core-spring-boot-starter`, and `org.redisson:redisson-spring-boot-starter`.

## Quick Start

After adding the dependency and configuring the Redis connection, the module activates automatically. Example `application.yml`:

```yaml
framework:
  cache:
    redis:
      prefix: ""          # default is an empty string; set e.g. "omega:" as needed
      prefix-charset: UTF-8
      timeout: 30s
      bloom-filter:
        default:
          # Auto-configuration uses enabled as the condition key (the properties field is named enable)
          # No bloom filter bean is created by default; set to true to enable it
          enabled: false
          name: cache_penetration_bloom_filter
          expected-insertions: 64
          false-probability: 0.03
```

Then inject `Cache` or `DistributedCache`:

```java
@Service
@RequiredArgsConstructor
public class UserService {

    private final DistributedCache cache;

    public UserDTO getUser(Long id) {
        return cache.get("user:" + id, UserDTO.class,
                () -> userMapper.selectById(id), Duration.ofMinutes(10));
    }
}
```

Redis connection properties are provided by `redisson-spring-boot-starter` and standard Spring Boot configuration; this module does not define connection properties.

## Usage

### Basic cache operations

```java
UserDTO user = cache.get("user:1", UserDTO.class);
cache.put("user:1", user, Duration.ofMinutes(30));
boolean exists = cache.exists("user:1");
long ttlMillis = cache.ttl("user:1");       // default unit: milliseconds
long ttlSeconds = cache.ttl("user:1", TimeUnit.SECONDS);
cache.delete("user:1");
```

The `get`, `put`, `putIfAbsent`, `putIfExists`, and related overloads in `Cache` share this serialization logic: object values are converted to JSON before writing and deserialized into the specified `Class<T>` when reading; `String` values are read and written as-is.

### Cache loading and distributed lock

```java
// Load and cache on a miss
UserDTO user = cache.get("user:1", UserDTO.class,
        () -> userMapper.selectById(1L), Duration.ofMinutes(10));

// Safe read with a bloom filter, filter callback, and miss callback
UserDTO safeUser = cache.safeGet(
        "user:1",
        UserDTO.class,
        () -> userMapper.selectById(1L),
        Duration.ofMinutes(10),
        bloomFilter,
        key -> deletedKeys.contains(key),
        key -> log.warn("Cache and data source miss: {}", key));

// Write to the cache and add the key to the bloom filter
cache.safePut("user:1", user, Duration.ofMinutes(10), bloomFilter);
```

Behavior of `safeGet` (the overload with `RBloomFilter`):

1. Read the cache first; if the result is non-blank, return it immediately.
2. If `cacheGetFilter.filter(key)` returns `true`, or the bloom filter does not contain the key, return the current result (usually `null`) without loading data.
3. Otherwise acquire the Redisson distributed lock named `safe_get_distributed_lock_get:<key>` and check the cache again inside the lock.
4. If still missing, invoke `CacheLoader.get()`; a non-blank result is written with `safePut` and added to the bloom filter; a blank result triggers `CacheGetIfAbsent.accept(key)`.

The four-argument `safeGet` and the `CacheLoader` overload of `get` do not use a distributed lock: `get` invokes `CacheLoader` on a miss and writes to the cache when the result is non-blank, while the four-argument `safeGet` delegates directly to `get`.

### Atomic writes and counting

```java
boolean absent = cache.putIfAbsent("lock:order:1", "1", Duration.ofSeconds(5));
boolean updated = cache.putIfExists("user:1", user, Duration.ofMinutes(10));
boolean allAbsent = cache.putIfAllAbsent(List.of("idempotent:100", "idempotent:101"));
long existing = cache.countExistingKeys("user:1", "user:2");
```

- `putIfAbsent`/`putIfExists`: write only when the key does not exist/exists, and set expiration with `PEXPIRE`.
- `putIfAllAbsent(keys)`: after confirming that all keys are absent, writes an empty string to each key with the expiration from `framework.cache.redis.timeout`; if any key already exists, no key is written.
- All three methods use Lua scripts for atomicity, and the scripts are cached and loaded through `Singleton`.

### Hash, ZSet, and Set

```java
cache.hSet("user:meta:1", "name", "omega");
String name = cache.hGet("user:meta:1", "name");
boolean hasField = cache.hExists("user:meta:1", "name");
long deletedFields = cache.hDelete("user:meta:1", "name");

cache.zAdd("rank:score", "user:1", 99.5);
double score = cache.zScore("rank:score", "user:1");
long rank = cache.zRank("rank:score", "user:1");
Collection<String> top = cache.zRangeByScore("rank:score", 90, 100);

cache.sAdd("user:tags:1", "vip");
Collection<String> tags = cache.sMembers("user:tags:1");
boolean member = cache.sIsMember("user:tags:1", "vip");
```

`zScore` and `zRank` return `0` when the element does not exist; collection-returning methods return `Set`/`Collection` following Redis collection semantics.

## Configuration Reference

| Property | Type and default | Description |
| --- | --- | --- |
| `framework.cache.redis.prefix` | `String`, default `""` | Redis key prefix |
| `framework.cache.redis.prefix-charset` | `String`, default `UTF-8` | Charset used for prefix encoding |
| `framework.cache.redis.timeout` | `Duration`, default `30s` | Default cache expiration and return value of `getDefaultTimeOut()` |
| `framework.cache.redis.bloom-filter.default.enabled` | `Boolean`, no bean unless configured | Creation condition for the bloom filter bean; registers `RBloomFilter<String>` only when `true` |
| `framework.cache.redis.bloom-filter.default.enable` | `Boolean`, default `false` | Bound field on `BloomFilterPenetrateProperties`; not used by the auto-configuration condition |
| `framework.cache.redis.bloom-filter.default.name` | `String`, default `cache_penetration_bloom_filter` | Bloom filter name passed to `RedissonClient.getBloomFilter` |
| `framework.cache.redis.bloom-filter.default.expected-insertions` | `Long`, default `64` | Expected number of insertions |
| `framework.cache.redis.bloom-filter.default.false-probability` | `Double`, default `0.03` | Expected false positive probability |

> **Note**: the field in `BloomFilterPenetrateProperties` is named `enable`, while the `@ConditionalOnProperty` in `RedissonAutoConfiguration` uses `name = "enabled"`. To actually enable the `cachePenetrationBloomFilter` bean, set `framework.cache.redis.bloom-filter.default.enabled: true`; the `enable` field is only bound as a property and does not control bean creation.

### Auto-configured beans

| Bean | Type | Creation condition and description |
| --- | --- | --- |
| `redisKeySerializer` | `RedisKeySerializer` | Created from `prefix` and `prefix-charset` |
| `cachePenetrationBloomFilter` | `RBloomFilter<String>` | Created when `framework.cache.redis.bloom-filter.default.enabled=true`, then initialized with `tryInit` |
| `stringRedisTemplateProxy` | `StringRedisTemplateProxy` | Created after setting `redisKeySerializer` as `StringRedisTemplate.keySerializer`; implements both `Cache` and `DistributedCache` |

## Extension and Customization

- `CacheLoader`, `CacheGetFilter`, and `CacheGetIfAbsent` are functional interfaces, so custom loading, filtering, and miss handling can be supplied as lambdas.
- If you do not use the auto-configured bloom filter bean, obtain an `RBloomFilter<String>` from `RedissonClient` yourself and pass it to `safeGet`/`safePut`.
- To integrate another cache backend, implement `Cache` and `DistributedCache`.
- Auto-configured beans do not use `@ConditionalOnMissingBean`; be mindful of conflicts with the default beans when replacing them.
- Redis/Redisson connection and client configuration follow the standard configuration mechanisms of `redisson-spring-boot-starter` and Spring Boot.

## Related Documentation

- [omega-cache-core-spring-boot-starter](../omega-cache-core-spring-boot-starter/README.en.md)
- [omega-cache-spring-boot-starter (aggregator)](../README.en.md)
- [omega-json-jackson-spring-boot-starter](../../omega-json-spring-boot-starter/omega-json-jackson-spring-boot-starter/README.en.md)
- [Project root README](../../README.en.md)
