# omega-log-aop-spring-boot-starter

[简体中文](README.md) | English

> Spring AOP implementation of Omega logging that auto-configures the log filter, business log aspect, and access log aspect.

## Overview

`omega-log-aop-spring-boot-starter` depends on `omega-log-core-spring-boot-starter`. It uses AOP aspects to intercept controller methods annotated with `@Log` and controller methods annotated with Spring MVC mapping annotations (for access logs). It auto-configures after being added; no extra `@EnableAspectJAutoProxy` or manual bean registration is required.

The auto-configuration class `AopLogAutoConfiguration` is registered through `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and activates only in a Servlet web application (`@ConditionalOnWebApplication(type = SERVLET)`).

## Features

- Auto-registers `LogFilter` (`FilterRegistrationBean<LogFilter>`) to wrap requests and responses for repeatable body reads, ordered at `OrderedConstant.Filter.LOG`, mapped to `/*`, and limited to `DispatcherType.REQUEST`.
- `LogAspect` wraps methods annotated with `@Log`, records description, module, and request/response data according to `Include`. If the target method throws, a log is still produced with the error message truncated to 2000 characters.
- `AccessLogAspect` wraps methods annotated with `@RequestMapping`, `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping`, or `@PatchMapping` and emits start/end access log entries.
- Provides `AopLogHandler` (extends `AbstractLogHandler`) and `DefaultLogServiceImpl` (prints logs as JSON) by default.
- All auto-configured beans are annotated with `@ConditionalOnMissingBean`, so you can replace components such as `LogHandler` and `LogService` with custom beans.

## Requirements

- Java 21.
- Spring Boot 3.3.x in a Servlet web application.
- This module already depends on `spring-boot-starter-aop` and `aspectjrt`; no extra AOP dependency is needed.

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-log-aop-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

The version comes from `${revision}` (currently `1.0.0`). Omit it when using `omega-bom-spring-boot-starter`.

> Note: Do not add `omega-log-interceptor-spring-boot-starter` at the same time. The two auto-configurations are not mutually exclusive; with both present, the aspects and interceptor are all active and share the `@ConditionalOnMissingBean` fallbacks for `LogHandler` / `LogService`, so the same request may be recorded twice.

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
@RequestMapping("/api/orders")
@Log(module = "Order management")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Log(value = "Create order", includes = {Include.DESCRIPTION, Include.MODULE, Include.REQUEST_BODY})
    @PostMapping
    public Result<Long> create(@RequestBody OrderCreateRequest request) {
        return Result.ok(orderService.create(request));
    }
}
```

## Usage

### Business logs

- The `LogAspect` pointcut is `@annotation(com.lcsk42.frameworks.starter.log.core.annotation.Log)`, so a method-level `@Log` is required.
- Calls outside a web context or without an `HttpServletResponse` are not recorded; requests whose URI matches `framework.log.exclude-patterns` are also skipped.
- Description precedence is `@Log(value)` > `@Operation(summary)`; module precedence is method `@Log(module)` > class `@Log(module)` > class `@Tag(name)`; `@Hidden` or `@Operation(hidden = true)` skips recording.
- If the target method throws, `LogAspect` stores the exception message (up to 2000 characters) in `LogRecord.errorMessage` and rethrows the original exception; failures in the logging pipeline itself are caught and logged to the application log.

### Access logs

- `AccessLogAspect` intercepts only methods carrying Spring MVC request mapping annotations; it proceeds immediately when there is no web request context.
- Whether access logs are actually written is controlled by `framework.log.access-log.enabled` and `LogHandler.accessLogStart`; excluded routes and built-in documentation paths are skipped.
- The request ID in the access log context comes from the `Request-Id` header, or a standard UUID is generated when absent.

### Capture and masking

- Request body, request parameters, and response body capture rely on the auto-registered `LogFilter` wrapper; multipart requests pass through and SSE responses are not cached.
- When `framework.log.access-log.filter-sensitive=true`, fields in `sensitive-fields` are replaced with `***`; when `truncate=true`, long string values are truncated using `threshold`, `max-length`, and `long-param-suffix`.

## Configuration Reference

The prefix is `framework.log`, enabled by `AopLogAutoConfiguration` through `@EnableConfigurationProperties(LogProperties.class)`.

| Property | Type / Default | Description |
| --- | --- | --- |
| `framework.log.includes` | `Set<Include>` / `REQUEST_HEADERS, REQUEST_PARAM, RESPONSE_HEADERS, RESPONSE_PARAM` | Global include items for log capture. |
| `framework.log.exclude-patterns` | `List<String>` / empty list | Excluded route patterns; matching requests are neither logged by aspects nor wrapped by `LogFilter`. |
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

- **Custom collection handler**: extend `AbstractLogHandler` and register it as a `LogHandler` bean to replace the default `AopLogHandler`.
- **Adjusting captured fields**: prefer `@Log(includes/excludes = ...)` per method; use `framework.log.includes` globally.
- **Replacing aspects**: `logAspect`, `accessLogAspect`, and the other beans are `@ConditionalOnMissingBean`, so you can declare beans of the same types to replace them.

## Related Documentation

- [Project overview](../../README.en.md)
- [omega-log-spring-boot-starter (aggregator)](../README.en.md)
- [omega-log-core-spring-boot-starter (core module)](../omega-log-core-spring-boot-starter/README.en.md)
- [omega-log-interceptor-spring-boot-starter (interceptor implementation)](../omega-log-interceptor-spring-boot-starter/README.en.md)
