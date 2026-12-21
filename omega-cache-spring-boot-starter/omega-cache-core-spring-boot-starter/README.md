# omega-cache-core-spring-boot-starter

[English](README.en.md) | 简体中文

> 缓存核心契约模块，定义统一的 Cache 接口、检索回调与 Redis 键序列化器。

## 简介

`omega-cache-core-spring-boot-starter` 提供 Omega 缓存模块的底层抽象，不包含自动配置或具体缓存实现。它定义了与底层缓存系统无关的 `Cache` 接口、三个函数式回调接口，以及用于统一拼接 Redis Key 前缀的 `RedisKeySerializer`。

本模块依赖 `spring-boot-starter-data-redis`、`jakarta.validation-api` 与 `omega-json-jackson-spring-boot-starter`；具体 Redis 实现由 `omega-cache-redisson-spring-boot-starter` 提供。

## 功能特性

- **统一缓存接口 `Cache`**：
  - 基础键值操作：`get`、`getOrDefault`、`put`、`putIfAbsent`、`putIfExists`、`putIfAllAbsent`、`delete`、`exists`。
  - 计数与过期：`incr`、`decr`、`expire`、`ttl`（默认返回毫秒）。
  - Hash：`hSet`、`hGet`、`hExists`、`hDelete`。
  - ZSet：`zAdd`、`zScore`、`zRank`、`zSize`、`zRemove`、`zRemoveRangeByScore`、`zRemoveRangeByRank`、`zRangeByScore`、`zCountRangeByScore`、`zSum`。
  - Set：`sAdd`、`sRemove`、`sMembers`、`sIsMember`、`sSize`。
  - 原生实例：`getInstance()` 返回底层缓存组件。
- **默认方法**：提供基于 `getDefaultTimeOut()` 的默认重载，以及 `get(key)`、`getOrDefault(key, defaultValue)`、`hGet(key)`、`sMembers(key)`、`zRangeByScore(key, min, max)` 等便捷重载。
- **函数式回调**：`CacheLoader<T>`、`CacheGetFilter<T>`、`CacheGetIfAbsent<T>` 供缓存加载、过滤与缺失处理使用。
- **键序列化器**：`RedisKeySerializer` 实现 Spring Data Redis 的 `RedisSerializer<String>` 与 `InitializingBean`，统一为 Key 添加前缀。

## 环境要求

- Java 21
- Spring Boot 3.3.x

## 引入依赖

Maven 坐标：`com.lcsk42:omega-cache-core-spring-boot-starter:1.0.0`。

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-cache-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

本模块不包含自动配置，引入后不会自动注册 `Cache` Bean，需要配合 `omega-cache-redisson-spring-boot-starter` 或自定义实现使用。

## 快速开始

注入由实现模块提供的 `Cache` Bean 后即可使用：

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

`Cache` 方法的参数上带有 Jakarta Validation 注解（如 `@NotBlank`、`@NotNull`），方法定义清晰表达了键不可为空等约束。

## 使用示例

### 函数式回调

```java
CacheLoader<UserDTO> loader = () -> userMapper.selectById(1L);
CacheGetFilter<String> filter = key -> deletedKeys.contains(key);
CacheGetIfAbsent<String> onAbsent = key -> log.warn("缓存未命中: {}", key);
```

- `CacheLoader<T>`：`T get()`，在缓存未命中时加载数据。
- `CacheGetFilter<T>`：`boolean filter(T param)`，返回 `true` 表示该值应被过滤（视为无效）。
- `CacheGetIfAbsent<T>`：`void accept(T param)`，在缓存未命中或结果无效时执行回调。

这些回调由 `DistributedCache` 的 `get`/`safeGet` 方法消费，详见 [omega-cache-redisson-spring-boot-starter](../omega-cache-redisson-spring-boot-starter/README.md)。

### RedisKeySerializer

```java
RedisKeySerializer serializer = new RedisKeySerializer("omega:", "UTF-8");
serializer.afterPropertiesSet();

byte[] bytes = serializer.serialize("user:1"); // omega:user:1
String key = serializer.deserialize(bytes);    // omega:user:1
```

- `serialize(key)` 返回 `keyPrefix + key` 按指定字符集编码的字节数组。
- `deserialize(bytes)` 按相同字符集解码，不会移除前缀；`bytes` 为 `null` 时返回 `null`。
- 未调用 `afterPropertiesSet()` 时，首次使用会解析 `charsetName`；`charsetName` 为 `null` 时回退为 UTF-8。

## 配置项

本模块没有自有配置项。`RedisKeySerializer` 的前缀与字符集由 `omega-cache-redisson-spring-boot-starter` 根据 `framework.cache.redis.prefix` 与 `framework.cache.redis.prefix-charset` 构造。

## 扩展与自定义

- 实现 `Cache` 接口即可接入其他缓存后端（例如本地缓存）；实现时需自行管理序列化与过期策略。
- `Cache` 中的默认方法委托给带 `Duration` 重载或带 `Class<T>` 重载，自定义实现只需实现核心抽象方法。
- `CacheLoader`、`CacheGetFilter`、`CacheGetIfAbsent` 均为函数式接口，可直接使用 Lambda 或方法引用。

## 相关文档

- [omega-cache-spring-boot-starter（聚合模块）](../README.md)
- [omega-cache-redisson-spring-boot-starter](../omega-cache-redisson-spring-boot-starter/README.md)
- [项目根 README](../../README.md)
