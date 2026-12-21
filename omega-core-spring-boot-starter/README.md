# omega-core-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 基础核心模块，提供 Spring 上下文持有、应用初始化事件、YAML 配置加载、单例容器以及通用常量与工具。

## 简介

`omega-core-spring-boot-starter` 是整个 Omega Starter 体系的基础模块，被规约、设计模式、通用工具等模块依赖。模块通过 Spring Boot 自动配置导入机制注册 `CoreAutoConfiguration`，并以 `Ordered.HIGHEST_PRECEDENCE` 顺序完成初始化，无需手动添加 `@Enable` 注解。

模块提供的能力包括：以静态方式访问 Spring Bean 与配置属性的 `ApplicationContextHolder`、在应用就绪后只发布一次 `ApplicationInitializingEvent` 的 `ApplicationContentPostProcessor`、仅加载首个 YAML 文档的 `YamlPropertySourceFactory`，以及单例容器、缓存键工具、SQL 注入检查和各类通用常量。

## 功能特性

- **Spring 上下文持有**：`ApplicationContextHolder` 同时实现 `BeanFactoryPostProcessor` 和 `ApplicationContextAware`，可在 `@PostConstruct` 等上下文尚未完全就绪的阶段获取 Bean 与配置属性。
- **应用初始化事件**：`ApplicationContentPostProcessor` 监听 `ApplicationReadyEvent`，通过 `AtomicBoolean` 保证只发布一次 `ApplicationInitializingEvent`，供策略选择器等组件集中注册。
- **YAML 配置加载**：`YamlPropertySourceFactory` 可作为 `@PropertySource` 的 `factory`，仅返回 YAML 文件中的第一个文档；没有可加载内容时抛出 `IllegalStateException`。
- **单例容器**：`Singleton` 基于 `ConcurrentHashMap` 提供按 key 存取及按 `Supplier` 延迟创建的能力。
- **通用工具**：`CacheUtil` 负责拼接缓存键与空值判断；`SqlInjectionUtils` 基于正则与关键字检查 SQL 注入风险。
- **通用常量**：`HttpHeaderConstant`、`OrderedConstant`、`RedisKeyConstant`、`StringConstant` 统一维护请求头、过滤器/拦截器顺序、Redis key 前缀及常用字符常量。

## 环境要求

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

引入依赖后无需额外开启自动配置，Spring Boot 会自动加载 `CoreAutoConfiguration` 并注册以下 Bean（均带 `@ConditionalOnMissingBean`，可自行覆盖）：

- `applicationContextHolder`：`ApplicationContextHolder`
- `applicationContentPostProcessor`：`ApplicationContentPostProcessor`

自动配置在 DEBUG 日志中输出 `[Omega] - Auto Configuration 'Core' completed initialization.`。本模块不需要在 `application.yml` 中添加任何配置。

## 使用示例

### 获取 Bean 与配置属性

```java
MyService service = ApplicationContextHolder.getBean(MyService.class);
Map<String, MyHandler> handlers = ApplicationContextHolder.getBeansOfType(MyHandler.class);
String value = ApplicationContextHolder.getProperty("demo.key", "default");
Integer number = ApplicationContextHolder.getProperty("demo.number", Integer.class, 0);
```

> `getProperty` 在 Spring 上下文尚未初始化时返回 `null` 或传入的默认值；`getBeanFactory()` 在上下文未注入时抛出 `RuntimeException`。

### 监听应用初始化事件

```java
@Component
public class OmegaInitListener implements ApplicationListener<ApplicationInitializingEvent> {

    @Override
    public void onApplicationEvent(ApplicationInitializingEvent event) {
        // 应用就绪后执行一次初始化逻辑
    }
}
```

### 使用单例容器与缓存工具

```java
String config = Singleton.get("app-config", () -> "default-value");
Singleton.put("app-config", "updated-value");

String key = CacheUtil.buildKey("framework", "user", "1"); // framework:user:1
boolean blank = CacheUtil.isNullOrBlank("   ");            // true
```

`CacheUtil.buildKey` 会忽略 `null` 或空白片段并用 `:` 连接；`Singleton.get(key, supplier)` 仅在 key 不存在时调用 `supplier`。

### 检查 SQL 注入

```java
boolean risky = SqlInjectionUtils.check("1 or 1=1");       // true
boolean custom = SqlInjectionUtils.check("hello", "hello"); // true
boolean safe = SqlInjectionUtils.check("user_name_123");   // false
```

`SqlInjectionUtils.check(value)` 与 `check(value, customKeyword)` 在怀疑存在注入时返回 `true`；自定义关键字使用 `|` 分隔。

### 加载自定义 YAML 配置

```java
@Configuration
@PropertySource(value = "classpath:custom.yml", factory = YamlPropertySourceFactory.class)
public class CustomYamlConfig {
}
```

> `YamlPropertySourceFactory` 只加载 YAML 中的第一个文档，多文档场景请拆分为多个文件。

## 配置项

本模块没有自定义配置属性，也没有 `default-*.yml` 默认配置文件。

## 扩展与自定义

- `ApplicationContextHolder` 与 `ApplicationContentPostProcessor` 均通过 `@ConditionalOnMissingBean` 注册，如需自定义实现，声明同类型 Bean 即可替换默认实现。
- 其他 Starter 可通过监听 `ApplicationInitializingEvent` 在应用就绪时执行一次性初始化；该事件由 `ApplicationContentPostProcessor` 保证在当前应用上下文中只发布一次。
- `YamlPropertySourceFactory` 可直接复用于需要加载默认 YAML 配置的自动配置类。

## 相关文档

- [项目总览](../README.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
- [omega-design-pattern-spring-boot-starter](../omega-design-pattern-spring-boot-starter/README.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.md)
- [omega-dependencies](../omega-dependencies/README.md)
