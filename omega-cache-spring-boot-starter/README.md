# omega-cache-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 缓存模块聚合入口，统一管理缓存核心契约与 Redisson 实现子模块。

## 简介

`omega-cache-spring-boot-starter` 是一个 `packaging=pom` 的聚合模块，用于组织 Omega 的缓存能力。它自身不包含业务代码，由以下两个子模块组成：

- `omega-cache-core-spring-boot-starter`：统一缓存接口 `Cache`、缓存检索函数式接口以及 Redis 键序列化器。
- `omega-cache-redisson-spring-boot-starter`：基于 `StringRedisTemplate` 与 Redisson 的缓存实现、分布式锁、布隆过滤器与自动配置。

聚合 POM 仅用于 Maven 模块管理，业务项目应直接依赖所需的实现模块。

## 模块组成

| 子模块 | 打包方式 | 说明 |
| --- | --- | --- |
| [omega-cache-core-spring-boot-starter](omega-cache-core-spring-boot-starter/README.md) | `jar` | `Cache` 接口、`CacheLoader`、`CacheGetFilter`、`CacheGetIfAbsent`、`RedisKeySerializer` |
| [omega-cache-redisson-spring-boot-starter](omega-cache-redisson-spring-boot-starter/README.md) | `jar` | `DistributedCache`、`StringRedisTemplateProxy`、Redisson 自动配置、Lua 脚本与布隆过滤器 |

## 功能特性

- **统一的缓存 API**：`Cache` 接口覆盖字符串、对象、过期时间、Hash、ZSet、Set 等常用操作，支持泛型序列化。
- **防穿透/击穿能力**：`DistributedCache` 提供基于 `CacheLoader`、Redisson 分布式锁与 `RBloomFilter` 的 `safeGet`/`safePut`。
- **原子操作**：`putIfAbsent`、`putIfExists`、`putIfAllAbsent` 通过 Lua 脚本在 Redis 中原子执行。
- **可配置键前缀**：`RedisKeySerializer` 为所有 Redis Key 统一添加前缀并指定字符集。
- **开箱即用的自动配置**：引入 Redisson 实现模块后自动注册 `StringRedisTemplateProxy`、键序列化器及可选的布隆过滤器。

## 环境要求

- Java 21
- Spring Boot 3.3.x
- Redis 服务（使用 Redisson 实现时）
- Maven 3.9+

## 引入依赖

聚合模块坐标为 `com.lcsk42:omega-cache-spring-boot-starter:1.0.0`（`packaging=pom`）。使用完整缓存能力时请依赖 Redisson 实现模块：

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-cache-redisson-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如果只需缓存契约接口或自定义缓存后端，可只依赖核心模块：

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-cache-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

引入 `omega-cache-redisson-spring-boot-starter` 后自动配置生效，无需手动开启。配置 Redis 连接与缓存参数后即可注入 `Cache` 或 `DistributedCache`：

```yaml
framework:
  cache:
    redis:
      prefix: ""          # 默认空串，可按需设置如 "omega:"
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

完整的配置项、Lua 原子操作、分布式锁、布隆过滤器与扩展方式请参阅 [omega-cache-redisson-spring-boot-starter 文档](omega-cache-redisson-spring-boot-starter/README.md)。

## 相关文档

- [omega-cache-core-spring-boot-starter](omega-cache-core-spring-boot-starter/README.md)
- [omega-cache-redisson-spring-boot-starter](omega-cache-redisson-spring-boot-starter/README.md)
- [项目根 README](../README.md)
