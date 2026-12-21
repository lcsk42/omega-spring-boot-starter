# omega-cache-redisson-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 StringRedisTemplate 与 Redisson 的 Omega 缓存实现，提供自动序列化、Lua 原子操作、分布式锁与布隆过滤器。

## 简介

`omega-cache-redisson-spring-boot-starter` 是 `Cache`/`DistributedCache` 的 Redis 实现模块。它通过 `RedissonAutoConfiguration` 自动注册键序列化器、`StringRedisTemplateProxy` 以及可选的 `RBloomFilter<String>` Bean，核心实现类 `StringRedisTemplateProxy` 将缓存操作委托给 `StringRedisTemplate`，并使用 Redisson 提供分布式锁和布隆过滤器。

自动配置类注册在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`，引入依赖后自动生效，无需手动开启。

## 功能特性

- **键前缀统一处理**：创建 `RedisKeySerializer` 并设置为 `StringRedisTemplate` 的 keySerializer，按 `framework.cache.redis.prefix` 为 Key 添加前缀。
- **自动 JSON 序列化**：非 `String` 值通过 `JacksonUtil.toJSON` 序列化，读取时通过 `JacksonUtil.toBean` 反序列化为目标类型。
- **完整缓存操作**：实现 `Cache` 接口的值、过期、计数、Hash、ZSet、Set 操作，`getInstance()` 返回底层 `StringRedisTemplate`。
- **Lua 原子写入**：`putIfAbsent`、`putIfExists`、`putIfAllAbsent` 通过 `lua/putIfAbsent.lua`、`lua/putIfExists.lua`、`lua/putIfAllAbsent.lua` 原子执行。
- **防击穿与防穿透**：`DistributedCache` 的 `get`、`safeGet`、`safePut` 支持 `CacheLoader`、Redisson `RLock` 分布式锁、`RBloomFilter` 以及过滤/缺失回调。
- **可配置布隆过滤器**：按需从 `RedissonClient` 获取并初始化布隆过滤器。

## 环境要求

- Java 21
- Spring Boot 3.3.x
- Redis 服务
- 引入 `redisson-spring-boot-starter` 后由 Spring Boot/Redisson 提供 `StringRedisTemplate` 与 `RedissonClient`

## 引入依赖

Maven 坐标：`com.lcsk42:omega-cache-redisson-spring-boot-starter:1.0.0`。

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-cache-redisson-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

本模块依赖 `omega-core-spring-boot-starter`、`omega-cache-core-spring-boot-starter` 与 `org.redisson:redisson-spring-boot-starter`。

## 快速开始

引入依赖并配置 Redis 连接后自动生效。`application.yml` 示例：

```yaml
framework:
  cache:
    redis:
      prefix: ""          # 默认空串，可按需设置如 "omega:"
      prefix-charset: UTF-8
      timeout: 30s
      bloom-filter:
        default:
          # 自动配置使用 enabled 作为条件键（属性类字段名为 enable）
          # 默认不创建布隆过滤器 Bean，设为 true 后启用
          enabled: false
          name: cache_penetration_bloom_filter
          expected-insertions: 64
          false-probability: 0.03
```

随后可注入 `Cache` 或 `DistributedCache`：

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

Redis 连接相关属性由 `redisson-spring-boot-starter` 与 Spring Boot 标准配置提供，本模块未定义连接属性。

## 使用示例

### 基础缓存操作

```java
UserDTO user = cache.get("user:1", UserDTO.class);
cache.put("user:1", user, Duration.ofMinutes(30));
boolean exists = cache.exists("user:1");
long ttlMillis = cache.ttl("user:1");       // 默认单位：毫秒
long ttlSeconds = cache.ttl("user:1", TimeUnit.SECONDS);
cache.delete("user:1");
```

`Cache` 接口中的 `get`、`put`、`putIfAbsent`、`putIfExists` 等重载共享这套序列化逻辑：对象值写入前转换为 JSON，读取时按指定 `Class<T>` 反序列化；`String` 值原样读写。

### 缓存加载与分布式锁

```java
// 未命中时加载并写入缓存
UserDTO user = cache.get("user:1", UserDTO.class,
        () -> userMapper.selectById(1L), Duration.ofMinutes(10));

// 带布隆过滤器、过滤回调与缺失回调的安全读取
UserDTO safeUser = cache.safeGet(
        "user:1",
        UserDTO.class,
        () -> userMapper.selectById(1L),
        Duration.ofMinutes(10),
        bloomFilter,
        key -> deletedKeys.contains(key),
        key -> log.warn("缓存与数据源均未命中: {}", key));

// 写入缓存并将 Key 加入布隆过滤器
cache.safePut("user:1", user, Duration.ofMinutes(10), bloomFilter);
```

`safeGet` 的行为（带 `RBloomFilter` 的重载）：

1. 先读取缓存，结果非空则直接返回。
2. 若 `cacheGetFilter.filter(key)` 返回 `true`，或布隆过滤器不包含该 Key，则直接返回当前结果（通常为 `null`），不再加载数据。
3. 否则使用 Redisson 分布式锁（锁名 `safe_get_distributed_lock_get:<key>`）加锁，在锁内再次检查缓存。
4. 仍未命中时调用 `CacheLoader.get()` 加载；加载结果非空则调用 `safePut` 写入缓存并加入布隆过滤器；结果为空则触发 `CacheGetIfAbsent.accept(key)`。

`get(key, clazz, cacheLoader, timeout)` 与四参数 `safeGet` 不涉及分布式锁：`get` 在未命中时调用 `CacheLoader` 加载，并在结果非空时写入缓存；四参数 `safeGet` 直接委托给 `get`。

### 原子写入与统计

```java
boolean absent = cache.putIfAbsent("lock:order:1", "1", Duration.ofSeconds(5));
boolean updated = cache.putIfExists("user:1", user, Duration.ofMinutes(10));
boolean allAbsent = cache.putIfAllAbsent(List.of("idempotent:100", "idempotent:101"));
long existing = cache.countExistingKeys("user:1", "user:2");
```

- `putIfAbsent`/`putIfExists`：仅当 Key 不存在/存在时写入，并通过 `PEXPIRE` 设置过期时间。
- `putIfAllAbsent(keys)`：检查所有 Key 都不存在后，将每个 Key 写入空字符串并设置 `framework.cache.redis.timeout` 对应的过期时间；任一 Key 已存在时不写入任何 Key。
- 上述三个方法均通过 Lua 脚本保证原子性，脚本通过 `Singleton` 缓存加载。

### Hash、ZSet 与 Set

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

`zScore`、`zRank` 在元素不存在时返回 `0`；集合类返回值按 Redis 集合语义返回 `Set`/`Collection`。

## 配置项

| 配置项 | 类型与默认值 | 说明 |
| --- | --- | --- |
| `framework.cache.redis.prefix` | `String`，默认 `""` | Redis Key 前缀 |
| `framework.cache.redis.prefix-charset` | `String`，默认 `UTF-8` | 前缀编码字符集 |
| `framework.cache.redis.timeout` | `Duration`，默认 `30s` | 默认缓存过期时间，也是 `getDefaultTimeOut()` 的返回值 |
| `framework.cache.redis.bloom-filter.default.enabled` | `Boolean`，未配置时不创建 Bean | 布隆过滤器 Bean 的创建条件，仅当值为 `true` 时注册 `RBloomFilter<String>` |
| `framework.cache.redis.bloom-filter.default.enable` | `Boolean`，默认 `false` | `BloomFilterPenetrateProperties` 中定义的绑定字段，自动配置条件未使用该字段 |
| `framework.cache.redis.bloom-filter.default.name` | `String`，默认 `cache_penetration_bloom_filter` | 布隆过滤器名称，传给 `RedissonClient.getBloomFilter` |
| `framework.cache.redis.bloom-filter.default.expected-insertions` | `Long`，默认 `64` | 布隆过滤器预期插入数量 |
| `framework.cache.redis.bloom-filter.default.false-probability` | `Double`，默认 `0.03` | 布隆过滤器预期误判概率 |

> **注意**：`BloomFilterPenetrateProperties` 的字段名为 `enable`，而 `RedissonAutoConfiguration` 中的 `@ConditionalOnProperty` 使用的是 `name = "enabled"`。因此要实际启用 `cachePenetrationBloomFilter` Bean，必须配置 `framework.cache.redis.bloom-filter.default.enabled: true`；`enable` 字段仅参与配置绑定，不控制 Bean 创建。

### 自动配置 Bean

| Bean | 类型 | 创建条件与说明 |
| --- | --- | --- |
| `redisKeySerializer` | `RedisKeySerializer` | 按 `prefix`、`prefix-charset` 创建 |
| `cachePenetrationBloomFilter` | `RBloomFilter<String>` | `framework.cache.redis.bloom-filter.default.enabled=true` 时创建，并调用 `tryInit` |
| `stringRedisTemplateProxy` | `StringRedisTemplateProxy` | 将 `redisKeySerializer` 设置到 `StringRedisTemplate.keySerializer` 后创建，同时实现 `Cache` 与 `DistributedCache` |

## 扩展与自定义

- `CacheLoader`、`CacheGetFilter`、`CacheGetIfAbsent` 均为函数式接口，可传入自定义加载、过滤与缺失处理逻辑。
- 若不使用自动配置的布隆过滤器 Bean，可自行从 `RedissonClient` 获取 `RBloomFilter<String>` 并传入 `safeGet`/`safePut`。
- 如接入其他缓存后端，可参考 `Cache` 与 `DistributedCache` 自行实现。
- 自动配置中的 Bean 未使用 `@ConditionalOnMissingBean`，替换 Bean 时需注意与默认 Bean 的冲突。
- Redis/Redisson 连接与客户端配置沿用 `redisson-spring-boot-starter` 与 Spring Boot 的标准配置方式。

## 相关文档

- [omega-cache-core-spring-boot-starter](../omega-cache-core-spring-boot-starter/README.md)
- [omega-cache-spring-boot-starter（聚合模块）](../README.md)
- [omega-json-jackson-spring-boot-starter](../../omega-json-spring-boot-starter/omega-json-jackson-spring-boot-starter/README.md)
- [项目根 README](../../README.md)
