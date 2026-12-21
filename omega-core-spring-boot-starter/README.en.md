# omega-core-spring-boot-starter

[简体中文](README.md) | English

> Foundation module of Omega, providing static Spring context access, an application initializing event, YAML property loading, a singleton registry, and shared constants and utilities.

## Overview

`omega-core-spring-boot-starter` is the foundation of the Omega starter family and is depended on by the convention, design-pattern, and common modules. It registers `CoreAutoConfiguration` through Spring Boot's auto-configuration imports mechanism and initializes it with `Ordered.HIGHEST_PRECEDENCE`; no manual `@Enable` annotation is required.

The module provides `ApplicationContextHolder` for static access to Spring beans and properties, `ApplicationContentPostProcessor` which publishes `ApplicationInitializingEvent` exactly once after the application is ready, `YamlPropertySourceFactory` which loads only the first YAML document, a singleton container, cache-key utilities, SQL injection checking, and shared constants.

## Features

- **Spring context holder**: `ApplicationContextHolder` implements both `BeanFactoryPostProcessor` and `ApplicationContextAware`, allowing beans and properties to be accessed even during early lifecycle phases such as `@PostConstruct`.
- **Application initializing event**: `ApplicationContentPostProcessor` listens to `ApplicationReadyEvent` and uses an `AtomicBoolean` to publish `ApplicationInitializingEvent` only once, so components such as the strategy selector can register themselves in one place.
- **YAML property loading**: `YamlPropertySourceFactory` can be used as the `factory` of `@PropertySource`; it returns only the first document in a YAML file and throws `IllegalStateException` when nothing can be loaded.
- **Singleton registry**: `Singleton` is backed by a `ConcurrentHashMap` and supports retrieval by key as well as lazy creation through a `Supplier`.
- **Utilities**: `CacheUtil` builds cache keys and checks null/blank values; `SqlInjectionUtils` detects potential SQL injection using regular expressions and keywords.
- **Shared constants**: `HttpHeaderConstant`, `OrderedConstant`, `RedisKeyConstant`, and `StringConstant` centralize headers, filter/interceptor orders, Redis key prefixes, and common character constants.

## Requirements

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

After adding the dependency, no extra activation is needed. Spring Boot loads `CoreAutoConfiguration` automatically and registers the following beans (both guarded by `@ConditionalOnMissingBean`, so they can be overridden):

- `applicationContextHolder`: `ApplicationContextHolder`
- `applicationContentPostProcessor`: `ApplicationContentPostProcessor`

At DEBUG level the auto-configuration logs `[Omega] - Auto Configuration 'Core' completed initialization.`. This module does not require any entries in `application.yml`.

## Usage

### Access beans and properties

```java
MyService service = ApplicationContextHolder.getBean(MyService.class);
Map<String, MyHandler> handlers = ApplicationContextHolder.getBeansOfType(MyHandler.class);
String value = ApplicationContextHolder.getProperty("demo.key", "default");
Integer number = ApplicationContextHolder.getProperty("demo.number", Integer.class, 0);
```

> `getProperty` returns `null` or the supplied default when the Spring context has not been initialized yet; `getBeanFactory()` throws `RuntimeException` when neither the bean factory nor the application context has been injected.

### Listen to the application initializing event

```java
@Component
public class OmegaInitListener implements ApplicationListener<ApplicationInitializingEvent> {

    @Override
    public void onApplicationEvent(ApplicationInitializingEvent event) {
        // Run one-time initialization logic after the application is ready
    }
}
```

### Use the singleton registry and cache utilities

```java
String config = Singleton.get("app-config", () -> "default-value");
Singleton.put("app-config", "updated-value");

String key = CacheUtil.buildKey("framework", "user", "1"); // framework:user:1
boolean blank = CacheUtil.isNullOrBlank("   ");            // true
```

`CacheUtil.buildKey` ignores `null` or blank segments and joins the rest with `:`; `Singleton.get(key, supplier)` invokes `supplier` only when the key is absent.

### Check for SQL injection

```java
boolean risky = SqlInjectionUtils.check("1 or 1=1");       // true
boolean custom = SqlInjectionUtils.check("hello", "hello"); // true
boolean safe = SqlInjectionUtils.check("user_name_123");   // false
```

`SqlInjectionUtils.check(value)` and `check(value, customKeyword)` return `true` when injection is suspected; custom keywords are separated by `|`.

### Load custom YAML configuration

```java
@Configuration
@PropertySource(value = "classpath:custom.yml", factory = YamlPropertySourceFactory.class)
public class CustomYamlConfig {
}
```

> `YamlPropertySourceFactory` loads only the first document of a YAML file; split multi-document YAML into separate files.

## Configuration Reference

This module defines no custom configuration properties and ships no `default-*.yml` file.

## Extension and Customization

- Both `ApplicationContextHolder` and `ApplicationContentPostProcessor` are registered with `@ConditionalOnMissingBean`; declare a bean of the same type to replace the default implementation.
- Other starters can listen to `ApplicationInitializingEvent` to perform one-time initialization after the application is ready; `ApplicationContentPostProcessor` guarantees it is published only once per application context.
- `YamlPropertySourceFactory` can be reused directly by auto-configuration classes that need to load default YAML files.

## Related Documentation

- [Project Overview](../README.en.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
- [omega-design-pattern-spring-boot-starter](../omega-design-pattern-spring-boot-starter/README.en.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.en.md)
- [omega-dependencies](../omega-dependencies/README.en.md)
