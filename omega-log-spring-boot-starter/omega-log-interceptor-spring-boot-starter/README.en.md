# omega-log-interceptor-spring-boot-starter

[简体中文](README.md) | English

> Spring MVC interceptor implementation of Omega logging that auto-configures the log filter, log interceptor, and default handler.

## Overview

`omega-log-interceptor-spring-boot-starter` depends on `omega-log-core-spring-boot-starter` and registers `LogInterceptor` through `InterceptorLogAutoConfiguration`, an auto-configuration implementing `WebMvcConfigurer`. Unlike the AOP implementation, this module creates no aspects; it records `@Log` business logs and access logs through a Spring MVC `HandlerInterceptor`.

The auto-configuration class is registered via `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and activates only in a Servlet web application (`@ConditionalOnWebApplication(type = SERVLET)`).

## Features

- Auto-registers `LogFilter` (`FilterRegistrationBean<LogFilter>`) to wrap requests and responses for repeatable reads; order `OrderedConstant.Filter.LOG`, mapped to `/*`, limited to `DispatcherType.REQUEST`.
- Registers `LogInterceptor` for `/**`, excluding routes from `framework.log.exclude-patterns`, with interceptor order `OrderedConstant.Interceptor.LOG`.
- `preHandle` starts the access log and (when recording is needed) starts business log timing; `afterCompletion` finishes both and passes the result to `LogService`.
- Provides `InterceptorLogHandler` (extends `AbstractLogHandler`) and `DefaultLogServiceImpl` by default.
- Records business logs only for `HandlerMethod`; non-controller handlers such as static resources are skipped.
- Auto-configured beans are annotated with `@ConditionalOnMissingBean`, so `LogHandler` and `LogService` can be replaced.

## Requirements

- Java 21.
- Spring Boot 3.3.x in a Servlet web application.
- This module depends on `omega-log-core-spring-boot-starter` and `spring-webmvc`.

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-log-interceptor-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

The version comes from `${revision}` (currently `1.0.0`). Omit it when using `omega-bom-spring-boot-starter`.

> Note: Do not add `omega-log-aop-spring-boot-starter` at the same time. The two auto-configurations are not mutually exclusive; with both present, the aspects and interceptor are all active and share the `@ConditionalOnMissingBean` fallbacks for `LogHandler` / `LogService`, so the same request may be recorded twice.

## Quick Start

Auto-configuration takes effect as soon as the dependency is added. By default only request headers, request parameters, response headers, and response parameters are captured. The configuration below adds description and module and enables access logging:

```yaml
framework:
  log:
    includes:
      - DESCRIPTION
      - MODULE
      - REQUEST_HEADERS
      - REQUEST_PARAM
      - RESPONSE_HEADERS
      - RESPONSE_PARAM
    exclude-patterns:
      - /actuator/**
    access-log:
      enabled: true
      print-request: true
```

Add `@Log` to a controller method:

```java
@RestController
@RequestMapping("/api/products")
@Log(module = "Product management")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Log(value = "Get product", includes = {Include.DESCRIPTION, Include.MODULE})
    @GetMapping("/{id}")
    public ProductView get(@PathVariable Long id) {
        return productService.get(id);
    }
}
```

## Usage

### Interceptor flow

1. `preHandle` reads the `Request-Id` header (or generates a standard UUID when empty), calls `logHandler.accessLogStart(...)`, and stores a `LogRecord.Recorder` in the interceptor's `TransmittableThreadLocal` only if the `HandlerMethod` qualifies for recording.
2. The target controller method executes.
3. `afterCompletion` calls `logHandler.accessLogFinish(...)`. If a `Recorder` exists, it builds a `LogRecord` from `LogProperties.includes` and the target method/bean type, then calls `logService.handle(logRecord)`. The thread-local context is cleaned afterward.
4. Errors in the logging flow are logged to the application log and rethrown. Routes matching `exclude-patterns` are excluded when the interceptor is registered and never reach it.

### Differences from the AOP implementation

- Interceptor mode uses Spring MVC's `HandlerInterceptor` and handles only handler methods dispatched through `DispatcherServlet`; AOP mode uses method aspects.
- Interceptor mode does not write the target exception into `LogRecord.errorMessage` in `afterCompletion`; AOP mode records the exception message (up to 2000 characters).
- Both modes require a method-level `@Log` to record business logs and both honor skip rules such as `@Hidden`, `@Operation(hidden = true)`, and `@Log(ignore = true)`.

### Access logs

- Controlled by `framework.log.access-log.enabled`; access logs can be enabled without using `@Log` at all.
- Excluded routes and built-in documentation paths (`/doc/**`, `/v2/api-docs/**`, `/v3/api-docs/**`, `/webjars/**`, `/swagger-resources/**`, `/swagger-ui.html`) produce no access logs.
- With `access-log.print-request=true`, JSON request body parameters are printed; `filter-sensitive` and `truncate` control sensitive-field replacement and long value truncation.

## Configuration Reference

The prefix is `framework.log`, enabled by `InterceptorLogAutoConfiguration` through `@EnableConfigurationProperties(LogProperties.class)`.

| Property | Type / Default | Description |
| --- | --- | --- |
| `framework.log.includes` | `Set<Include>` / `REQUEST_HEADERS, REQUEST_PARAM, RESPONSE_HEADERS, RESPONSE_PARAM` | Global include items for log capture. |
| `framework.log.exclude-patterns` | `List<String>` / empty list | Excluded route patterns; matching requests bypass `LogInterceptor` and are not wrapped by `LogFilter`. |
| `framework.log.access-log.enabled` | `Boolean` / `false` | Whether to print access logs. |
| `framework.log.access-log.print-request` | `Boolean` / `false` | Whether access logs print request parameters (JSON request body). |
| `framework.log.access-log.truncate` | `Boolean` / `false` | Whether to automatically truncate long parameter values. |
| `framework.log.access-log.threshold` | `int` / `2000` | Character length threshold that triggers truncation. |
| `framework.log.access-log.max-length` | `int` / `50` | Maximum characters retained after truncation. |
| `framework.log.access-log.long-param-suffix` | `String` / `...` | Suffix appended after truncation. |
| `framework.log.access-log.filter-sensitive` | `Boolean` / `false` | Whether to filter sensitive parameters. |
| `framework.log.access-log.sensitive-fields` | `List<String>` / empty list | Sensitive field names (exact, case-sensitive match). |

```yaml
framework:
  log:
    includes:
      - DESCRIPTION
      - MODULE
      - REQUEST_HEADERS
      - REQUEST_PARAM
      - REQUEST_BODY
      - RESPONSE_HEADERS
      - RESPONSE_PARAM
      - RESPONSE_BODY
    exclude-patterns:
      - /actuator/**
      - /internal/**
    access-log:
      enabled: true
      print-request: true
      truncate: true
      threshold: 2000
      max-length: 50
      long-param-suffix: "..."
      filter-sensitive: true
      sensitive-fields:
        - password
        - token
```

## Extension and Customization

- **Custom log persistence**: implement `LogService` and register it as a bean to replace the default `DefaultLogServiceImpl`.

```java
@Component
public class MyLogService implements LogService {

    private static final Logger log = LoggerFactory.getLogger(MyLogService.class);

    @Override
    public void handle(LogRecord logRecord) {
        log.info("[AUDIT] module={}, description={}, duration={}",
                logRecord.getModule(), logRecord.getDescription(), logRecord.getTimeTaken());
    }
}
```

- **Custom collection handler**: extend `AbstractLogHandler` and register it as a `LogHandler` bean to replace the default `InterceptorLogHandler`.
- **Adjusting captured fields**: use method/class-level `@Log(includes/excludes = ...)` or change `framework.log.includes`.
- **Excluding paths**: configure `framework.log.exclude-patterns`; it applies to both interceptor registration and `LogFilter` wrapping.

## Related Documentation

- [Project overview](../../README.en.md)
- [omega-log-spring-boot-starter (aggregator)](../README.en.md)
- [omega-log-core-spring-boot-starter (core module)](../omega-log-core-spring-boot-starter/README.en.md)
- [omega-log-aop-spring-boot-starter (AOP implementation)](../omega-log-aop-spring-boot-starter/README.en.md)
