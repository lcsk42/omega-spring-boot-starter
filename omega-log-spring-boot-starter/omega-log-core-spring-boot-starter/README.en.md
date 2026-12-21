# omega-log-core-spring-boot-starter

[简体中文](README.md) | English

> Core module of Omega logging: log annotation, configuration properties, log models, request/response wrappers, filter, and Handler/Service extension points.

## Overview

`omega-log-core-spring-boot-starter` provides the contracts and infrastructure of the Omega logging system, including:

- The `@Log` annotation and `Include` enum;
- `LogProperties` / `AccessLogProperties` (prefix `framework.log`);
- `LogRecord`, `LogRequest`, `LogResponse`, and `AccessLogContext` models;
- `LogFilter` plus `RepeatReadRequestWrapper` and `RepeatReadResponseWrapper` for repeatable request/response reads;
- `LogHandler` / `AbstractLogHandler` and the `LogService` / `DefaultLogServiceImpl` SPIs;
- `LogUtil` utilities and `LogErrorCode` error codes.

This module **provides no auto-configuration** (there is no `AutoConfiguration.imports`) and does not automatically register filters, aspects, or interceptors. For turn-key logging, depend on [omega-log-aop-spring-boot-starter](../omega-log-aop-spring-boot-starter/README.en.md) or [omega-log-interceptor-spring-boot-starter](../omega-log-interceptor-spring-boot-starter/README.en.md), both of which bring this module in transitively.

## Features

- Produces structured business logs from `@Log`, with description and module fallbacks from `@Operation(summary)` and `@Tag(name)`.
- Controls captured details precisely through `Include`: request headers/body/params, IP location, browser, OS, response headers/body/params.
- Wraps requests and responses with `LogFilter` so bodies can be read repeatedly; SSE streaming responses pass through and multipart requests are not buffered.
- Offers a `LogHandler` template and a `LogService` persistence SPI whose default implementation prints pretty JSON to the application log.
- Includes access logging with request parameter masking and long value truncation.

## Requirements

- Java 21.
- Spring Boot 3.3.x (Jakarta Servlet environment).
- Depends on `jakarta.servlet-api`, `spring-web`, `spring-cloud-openfeign-core`, `uap-java`, `commons-io`, `transmittable-thread-local`, plus `omega-convention`, `omega-common`, `omega-json-jackson`, and `omega-i18n` (all declared in this module's POM).

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-log-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

The version comes from the repository's `${revision}` (currently `1.0.0`); omit `<version>` if `omega-bom-spring-boot-starter` is imported.

## Quick Start

Most applications do not depend on this module directly. Instead, add the AOP or interceptor child module, which auto-configures `LogFilter`, `LogHandler`, and `LogService` and registers the aspect or interceptor.

If you only need the models and SPIs (for example, to build your own log collection pipeline), depend on this module alone and manually create/register `LogFilter`, `LogHandler`, or call `LogService` directly. Note that when this module is used alone, `framework.log.*` properties are not bound automatically.

## Usage

### The `@Log` annotation

`@Log` can be placed on methods or classes, but `AbstractLogHandler.isRecord` requires **a method-level `@Log`** for recording to occur. A class-level annotation contributes the module, includes/excludes, and ignore flag (a class-level `@Hidden` also suppresses logging). Precedence rules:

| Attribute | Description |
| --- | --- |
| `value` / `description` | Aliases for the log description. Precedence: method `@Log(value/description)` > `@Operation(summary)`. |
| `module` | Owning module. Precedence: method `@Log(module)` > class `@Log(module)` > class `@Tag(name)`. |
| `includes` | Adds include items on top of the global `framework.log.includes` (class-level applied first, then method-level). |
| `excludes` | Removes include items from the global set (class-level first, method-level second, so method-level can override class-level). |
| `ignore` | Whether to skip logging; `true` on either method or class suppresses recording. |

In addition, `@Operation(hidden = true)` on the method and `@Hidden` on the method or class skip logging. If description or module is not specified, a placeholder message is written prompting you to add `@Log`.

```java
@RestController
@RequestMapping("/api/users")
@Log(module = "User management")
public class UserController {

    @Log(value = "Create user", includes = {Include.DESCRIPTION, Include.MODULE, Include.REQUEST_BODY})
    @PostMapping
    public Result<Void> create(@RequestBody UserCreateRequest request) {
        return Result.ok();
    }
}
```

### Include items

`Include` defines the fields that can be captured. The default set is `REQUEST_HEADERS`, `REQUEST_PARAM`, `RESPONSE_HEADERS`, and `RESPONSE_PARAM` (from `Include.defaultIncludes()`):

| Value | Meaning |
| --- | --- |
| `ALL` | All items; `LogUtil.contains` returns `true` for every check when `ALL` is present. |
| `DESCRIPTION` | Log description. |
| `MODULE` | Owning module. |
| `REQUEST_HEADERS` | Request headers. |
| `REQUEST_BODY` | Raw request body (JSON scenarios). |
| `REQUEST_PARAM` | Request parameters (Map parsed from the JSON request body). |
| `IP_ADDRESS` | IP location (resolved through `mica-ip2region`'s `Ip2regionSearcher`; private IPs return "内网 IP"). |
| `BROWSER` | Browser info (parsed from User-Agent via `uap-java`). |
| `OS` | Operating system info (parsed from User-Agent via `uap-java`). |
| `RESPONSE_HEADERS` | Response headers. |
| `RESPONSE_BODY` | Response body (captured only for non-streaming JSON responses). |
| `RESPONSE_PARAM` | Response parameters (Map parsed from the JSON response body). |

### Log models and Handler / Service SPIs

| Type | Key content |
| --- | --- |
| `LogRecord` | `description`, `module`, `request` (`LogRequest`), `response` (`LogResponse`), `timeTaken` (`Duration`), `timestamp` (`Instant`), `errorMessage`. `toString()` renders pretty JSON. |
| `LogRecord.Recorder` | Created by `LogRecord.start()` / `LogRecord.start(Instant)`; `finish(Instant, Set<Include>)` produces a `LogRecord`. |
| `LogRequest` | Always captures `method`, `url` (including query), and `ip`; conditionally fills `headers`, `body`, `param`, `address`, `browser`, `os`. Construction requires the current web request context. |
| `LogResponse` | `status` plus conditionally filled `headers`, `body`, `param`. |
| `AccessLogContext` | Access log context: `requestId`, `startTime`, `endTime`, `properties`. |
| `LogHandler` | Collection SPI with `isRecord`, `start`, `finish`, `logDescription`, `logModule`, `getIncludes`, `accessLogStart`, `accessLogFinish`. |
| `AbstractLogHandler` | Default implementation: decides whether to record, merges class/method annotations, resolves description/module, and writes access logs through SLF4J. The AOP and interceptor modules provide empty subclasses `AopLogHandler` and `InterceptorLogHandler`. |
| `LogService` | Persistence SPI with a single method `void handle(LogRecord logRecord)`. The default `DefaultLogServiceImpl` logs the pretty JSON of `LogRecord` at INFO. |

### Filter and repeatable wrappers

`LogFilter` extends `OncePerRequestFilter`:

- Skips unparseable URLs and Spring Boot's error path from `ServerProperties` (default `/error`).
- Requests matching `framework.log.exclude-patterns` are not wrapped. All others are wrapped with `RepeatReadRequestWrapper` and `RepeatReadResponseWrapper`; after the chain finishes, the cached response body is copied back to the original response.
- `RepeatReadRequestWrapper` caches non-multipart request bodies (form requests cache their parameters), so repeated `getInputStream()` / `getReader()` calls work; multipart uploads pass through to the original stream.
- `RepeatReadResponseWrapper` caches normal responses; when `Content-Type` contains `text/event-stream` (SSE), it writes directly to the original response without caching.

Capturing request body/params and response body/params therefore relies on `LogFilter` already wrapping the request and response.

### Access logs

Access logging is driven by `LogHandler.accessLogStart` / `accessLogFinish` and configured under `framework.log.access-log`:

- Access logs are skipped when `access-log.enabled=false`; access logs can be enabled even if `@Log` business logs are not used.
- Patterns in `framework.log.exclude-patterns` and built-in documentation paths (`/doc/**`, `/v2/api-docs/**`, `/v3/api-docs/**`, `/webjars/**`, `/swagger-resources/**`, `/swagger-ui.html`) do not produce access logs.
- The request ID is taken from the `Request-Id` header, or a standard UUID is generated when absent.
- With `access-log.print-request=true`, parameters parsed from the JSON request body are printed. With `filter-sensitive=true`, exact case-sensitive matches of Map keys from `sensitive-fields` are replaced with `***` (supports a Map or a List of Maps). With `truncate=true`, string values longer than `threshold` are truncated to at most `max-length` characters and suffixed with `long-param-suffix`. Masking runs before truncation.

## Configuration Reference

The prefix is `framework.log`. These properties are not bound when using the core module alone; they take effect once the AOP or interceptor module is present.

| Property | Type / Default | Description |
| --- | --- | --- |
| `framework.log.includes` | `Set<Include>` / `REQUEST_HEADERS, REQUEST_PARAM, RESPONSE_HEADERS, RESPONSE_PARAM` | Global include items for log capture. |
| `framework.log.exclude-patterns` | `List<String>` / empty list | Excluded route patterns, matched with Spring `PathPattern`. |
| `framework.log.access-log.enabled` | `Boolean` / `false` | Whether to print access logs. |
| `framework.log.access-log.print-request` | `Boolean` / `false` | Whether access logs print request parameters (JSON request body). |
| `framework.log.access-log.truncate` | `Boolean` / `false` | Whether to automatically truncate long parameter values. |
| `framework.log.access-log.threshold` | `int` / `2000` | Character length threshold that triggers truncation; effective only when `truncate=true`. |
| `framework.log.access-log.max-length` | `int` / `50` | Maximum characters retained after truncation; effective only when `truncate=true`. |
| `framework.log.access-log.long-param-suffix` | `String` / `...` | Suffix appended after truncation; effective only when `truncate=true`. |
| `framework.log.access-log.filter-sensitive` | `Boolean` / `false` | Whether to filter sensitive parameters. |
| `framework.log.access-log.sensitive-fields` | `List<String>` / empty list | Sensitive field names for exact, case-sensitive matching. |

```yaml
framework:
  log:
    includes:
      - REQUEST_HEADERS
      - REQUEST_PARAM
      - RESPONSE_HEADERS
      - RESPONSE_PARAM
      - DESCRIPTION
      - MODULE
      - REQUEST_BODY
    exclude-patterns:
      - /actuator/**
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

- **Custom log handling**: implement `LogService` (for example, to persist logs to a database or publish to MQ) and register it as a Spring bean. The default `DefaultLogServiceImpl` in the AOP/interceptor auto-configuration is annotated with `@ConditionalOnMissingBean`, so your bean replaces it.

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

- **Custom collection behavior**: extend `AbstractLogHandler` and override the methods you need to change (such as `getIncludes`, `logDescription`, or `accessLogStart`), then register it as a `LogHandler` bean.
- **Per-endpoint extension**: use `@Log(includes/excludes = ...)` on methods or classes to adjust captured fields without changing global configuration.
- **Error handling**: `LogErrorCode` defines `MISSING_REQUEST`, `READ_REQUEST_BODY_FAILED`, and `MISSING_RESPONSE`. Constructing `LogRequest` without a web request context throws the corresponding exception. The module ships `i18n/omega/log/messages.properties` and `messages_zh_CN.properties` with keys `error.log.missing-request`, `error.log.read-request-body-failed`, and `error.log.missing-response`, allowing localization through `omega-i18n-spring-boot-starter` for the request locale.

## Related Documentation

- [Project overview](../../README.en.md)
- [omega-log-spring-boot-starter (aggregator)](../README.en.md)
- [omega-log-aop-spring-boot-starter (AOP implementation)](../omega-log-aop-spring-boot-starter/README.en.md)
- [omega-log-interceptor-spring-boot-starter (interceptor implementation)](../omega-log-interceptor-spring-boot-starter/README.en.md)
