# omega-common-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 通用模块，汇集分布式 ID、JWT、用户上下文、SpEL 表达式、时间与网络、线程池及 MapStruct 转换等常用工具。

## 简介

`omega-common-spring-boot-starter` 是 Omega 的通用能力模块，依赖 `omega-design-pattern-spring-boot-starter`（间接引入核心与规约模块）。除自动配置一个主任务执行器外，其余能力以静态工具类、接口和构建器形式提供，引入依赖即可使用，无需手动启用。

## 功能特性

- **主任务执行器自动配置**：`CommonAutoConfiguration` 在 `TaskExecutionAutoConfiguration` 之前注册名为 `taskExecutor` 的 `@Primary Executor` Bean，使用 `ThreadPoolBuilder` 默认参数、`default-pool-` 线程名前缀和非守护线程。
- **分布式 ID**：`IdUtil` 提供标准/紧凑 UUID、基于主机名与 MAC 地址计算 workerId、基于 IP 计算 datacenterId 以及 Snowflake 便捷方法；`Snowflake` 生成 64 位 ID（1 位未使用、41 位时间戳、5 位数据中心、5 位机器、12 位序列号，自定义纪元为 `1577808000000L`，即 2020-01-01 00:00:00 UTC+8），`parseId` 可还原各组成部分。
- **JWT**：`JwtUtil` 基于 JJWT 提供生成、解析、校验、获取 Claim、过期判断与刷新能力，支持 `Bearer ` 前缀、默认 10 分钟过期时间以及 `Omega` 签发者。
- **用户上下文**：`UserContext` 基于 `TransmittableThreadLocal` 保存 `BaseUserInfoDTO`，支持 `setUser`、`getUser`、`getUserId`、`removeUser`。
- **SpEL 表达式**：`ExpressionUtils.eval(script, target, method, args...)` 解析 SpEL 表达式，将目标方法参数按名称注入为变量，表达式为空或解析失败时返回 `null`。
- **时间工具**：`LocalDateTimeUtil` 提供时间戳转换与当前时间格式化；`DatePattern` 提供常用日期格式及缓存的 `DateTimeFormatter`；`TimeStringTemplateUtil` 支持在名称模板中使用时间占位符并清理非法文件名字符。
- **网络工具**：`NetworkUtil` 提供 IPv4 转换、内网判断、反向代理 IP 提取与本地地址获取；`IpUtil` 支持内网判断以及基于 `Ip2regionSearcher` 的离线 IP 归属地查询。
- **单词数字编码**：`WordNumberUtil` 在非负 `long` 与 2048 进制单词序列之间编解码；`WordList` 内置简体中文、繁体中文、英语、日语、韩语、法语、捷克语、意大利语、葡萄牙语、西班牙语共 10 种 BIP-39 词表。
- **线程池工具**：`ThreadPoolBuilder`、`ThreadFactoryBuilder` 提供流式构建；`EagerThreadPoolExecutor` + `TaskQueue` 支持快速消费场景；`RejectedProxyUtil` 为拒绝策略增加计数与日志；`GlobalThreadPool`、`ThreadUtil` 提供全局线程池与便捷执行方法。
- **MapStruct 转换接口**：`BaseConverter` 提供日期时间与字符串的默认转换方法，`BiConverter<S, T>` 与 `TriConverter<P, T, V>` 定义双向/三向单对象及列表转换契约。

## 环境要求

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-common-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

引入依赖后 `CommonAutoConfiguration` 自动生效，无需手动启用。模块没有需要配置的属性；其余工具类均可直接静态调用。

`ThreadPoolBuilder` 的默认参数为：核心线程数按 CPU 核数的 20% 利用率计算（即 CPU 核数的 5 倍），最大线程数约为核心线程数的 1.5 倍，保活时间 30 秒，工作队列 `LinkedBlockingQueue(4096)`，拒绝策略 `AbortPolicy`，非守护线程。自动配置的 `taskExecutor` 使用 `default-pool-` 线程名前缀。

## 使用示例

### 用户上下文与 JWT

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
Optional<String> renewed = JwtUtil.refreshToken(header, secret); // 不带 Bearer 前缀的新 token
```

> `parseToken`、`validateToken`、`getClaim`、`getExpirationDate`、`refreshToken` 均要求传入带 `Bearer ` 前缀的请求头值；`generateToken` 返回不带前缀的原始 token。密钥为空时 `generateToken` 抛出 `IllegalArgumentException`，密钥长度需满足 HMAC-SHA 要求。

### 分布式 ID

```java
String uuid = IdUtil.generateStandardUuid();
String compact = IdUtil.generateCompactUuid();
long id = IdUtil.getSnowflakeNextId();
String idString = IdUtil.getSnowflakeNextIdString();

Snowflake snowflake = IdUtil.getSnowflake(); // 通过 Singleton 缓存的单例
SnowflakeIdInfo info = snowflake.parseId(id);

// 显式指定 workerId / datacenterId（取值范围均为 0-31）
Snowflake custom = new Snowflake(IdUtil.generateWorkerId(5), IdUtil.generateDatacenterId(5));
```

`Snowflake` 的默认构造器会自动生成 workerId 与 datacenterId；同一毫秒序列号耗尽时会等待下一毫秒，检测到时钟回拨时抛出 `RuntimeException`。

### SpEL 表达式

```java
Method method = DemoService.class.getMethod("greet", String.class, int.class);
Object value = ExpressionUtils.eval("#name + '-' + #count", target, method, "world", 3); // "world-3"
```

表达式通过 `DefaultParameterNameDiscoverer` 获取方法参数名，并可通过 `#参数名` 引用（目标方法需保留参数名，仓库根 POM 已配置 `-parameters`）；上下文根对象为 `ExpressionInvokeContext`（包含 `method`、`args`、`target`）。空白表达式或解析异常时返回 `null`。

### 时间与模板工具

```java
String now = LocalDateTimeUtil.nowString(DatePattern.NORM_DATE_TIME);
LocalDateTime time = LocalDateTimeUtil.of(System.currentTimeMillis());

String fileName = TimeStringTemplateUtil.format("report-{datetime}.xlsx");
String custom = TimeStringTemplateUtil.format("report-{yyyy-MM-dd}", LocalDateTime.now());
```

`TimeStringTemplateUtil` 支持 `date`、`time`、`datetime`、`timestamp`、`iso`、`year`、`month`、`day`、`hour`、`minute`、`second` 快捷符（大小写不敏感），也可直接使用 JDK 日期时间 pattern；格式化后会将 `\ / : * ? " < > |` 及控制字符替换为 `_`，无效 pattern 会原样保留占位符。

### 单词数字编码

```java
String encoded = WordNumberUtil.encode(ChineseSimplified.INSTANCE, 123456789L);
long decoded = WordNumberUtil.decode(ChineseSimplified.INSTANCE, encoded); // 123456789
```

`WordNumberUtil` 默认使用 `-` 分隔单词，也支持自定义分隔符重载；`WordList` 提供 `getWordList`、`getWord(int)`、`getIndex(String)`。

### 线程池

```java
ThreadPoolExecutor executor = ThreadPoolBuilder.builder()
        .threadFactory("biz-pool", false)
        .corePoolSize(4)
        .maximumPoolSize(8)
        .keepAliveTime(60, TimeUnit.SECONDS)
        .workQueue(new LinkedBlockingQueue<>(1024))
        .rejected(new ThreadPoolExecutor.CallerRunsPolicy())
        .build();

ThreadUtil.execute(() -> { /* 使用全局线程池执行 */ });
Future<String> future = ThreadUtil.submit(() -> "done");
```

`ThreadPoolBuilder.build()` 在未设置自定义线程工厂时要求线程名前缀非空；若 `maximumPoolSize` 小于当前 `corePoolSize`，会自动下调核心线程数。`ThreadFactoryBuilder` 生成的线程名为 `<前缀>-<递增序号>`。`GlobalThreadPool` 在类加载时以 `global` 前缀、非守护线程初始化全局线程池，可通过 `shutdown()` / `shutdown(true)` 关闭。

### 网络工具

```java
boolean inner = NetworkUtil.isInnerIP("192.168.1.1");        // true
long ipNumber = NetworkUtil.ipv4ToLong("127.0.0.1");         // 2130706433
String proxyIp = NetworkUtil.getMultistageReverseProxyIp("unknown, 1.2.3.4"); // 1.2.3.4

boolean innerIpv4 = IpUtil.isInnerIpv4("10.0.0.1");          // true
String region = IpUtil.getIpv4Address("8.8.8.8");            // 依赖容器中的 Ip2regionSearcher Bean
```

`IpUtil.getIpv4Address` 对内网/回环地址返回 `"内网 IP"`，否则通过 `Ip2regionSearcher.memorySearch` 查询并以 `|` 拼接 `国家|区域|省份|城市|ISP`。

### MapStruct 转换接口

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

`BaseConverter` 还提供 `toLong(LocalDateTime)`、`toLocalDateTime(Long)`、`toString(LocalDateTime, DateTimeFormatter)`、`toLocalDateTime(String, DateTimeFormatter)` 等默认方法；`BiConverter` 的方法已标注 `@InheritInverseConfiguration`，可配合 MapStruct 处理器生成实现。

## 配置项

本模块不提供自定义配置属性，也没有 `default-*.yml`，无需在 `application.yml` 中添加配置。

## 扩展与自定义

- 可使用 `ThreadPoolBuilder`、`ThreadFactoryBuilder`、`EagerThreadPoolExecutor`、`TaskQueue`、`RejectedProxyUtil` 创建或增强自定义线程池，或通过 `GlobalThreadPool.init()` / `shutdown` 管理全局线程池生命周期。
- 实现 `WordList` 可接入自定义词汇表；`WordNumberUtil` 要求词表可表示 0-2047 的索引。
- `IpUtil.getIpv4Address` 需要应用上下文中存在 `Ip2regionSearcher` Bean，本模块不会自动注册该 Bean。
- 可扩展 `BaseConverter`、`BiConverter` 或 `TriConverter` 定义业务对象转换接口；模块已包含 `mapstruct` 依赖并提供 `mapstruct-processor`（`provided`）。

## 相关文档

- [项目总览](../README.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
- [omega-design-pattern-spring-boot-starter](../omega-design-pattern-spring-boot-starter/README.md)
