# omega-log-spring-boot-starter

[简体中文](README.md) | English

> Aggregator for the Omega logging module, organizing the core, AOP, and interceptor implementations.

## Overview

`omega-log-spring-boot-starter` uses `packaging=pom`. It contains no Java source and produces no directly consumable jar. Its purpose is to split logging capabilities into focused sub-modules so applications can pick the concrete artifact they need.

The aggregator POM declares a dependency on `omega-core-spring-boot-starter` that the three child modules inherit through their parent POM; it does not bring the child modules in as dependencies. Do not depend on this aggregator to obtain logging features — depend on one of the concrete artifacts below instead.

## Modules

| Module | Description | Documentation |
| --- | --- | --- |
| `omega-log-core-spring-boot-starter` | Logging core: the `@Log` annotation, include enum, configuration properties, request/response wrappers, `LogFilter`, `LogHandler` and `LogService` SPIs, log models, and utilities. **Provides no auto-configuration**. | [中文](omega-log-core-spring-boot-starter/README.md) / [English](omega-log-core-spring-boot-starter/README.en.md) |
| `omega-log-aop-spring-boot-starter` | AOP implementation: records `@Log` business logs and access logs with aspects, and auto-registers `LogFilter`, `LogHandler`, and `LogService`. | [中文](omega-log-aop-spring-boot-starter/README.md) / [English](omega-log-aop-spring-boot-starter/README.en.md) |
| `omega-log-interceptor-spring-boot-starter` | Interceptor implementation: records `@Log` business logs and access logs with a Spring MVC `HandlerInterceptor`, and auto-registers `LogFilter`, `LogHandler`, and `LogService`. | [中文](omega-log-interceptor-spring-boot-starter/README.md) / [English](omega-log-interceptor-spring-boot-starter/README.en.md) |

### Choosing an artifact

- If you only need the log models, annotation, wrappers, filter, or want to integrate `LogHandler` / `LogService` yourself, use `omega-log-core-spring-boot-starter`.
- If you want AOP-based recording of `@Log` business logs and access logs, use `omega-log-aop-spring-boot-starter` (it transitively includes core).
- If you want Spring MVC interceptor-based recording, use `omega-log-interceptor-spring-boot-starter` (it transitively includes core).
- **Choose either the AOP implementation or the interceptor implementation, never both.** The two have no mutual exclusion: when both are present, the aspects and the interceptor are all active and share the `@ConditionalOnMissingBean` handler and log service, so the same request can be recorded twice.

## Requirements

- Java 21 (the root POM sets `java.version=21`).
- Spring Boot 3.3.x (this repository is built against 3.3.13).
- The AOP and interceptor implementations require a Servlet web application (`@ConditionalOnWebApplication(type = SERVLET)`).

## Installation

All Maven coordinates use `groupId=com.lcsk42` and version `${revision}` (currently `1.0.0`). The example below uses the AOP implementation:

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-log-aop-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

For another implementation, replace the `artifactId`:

- Interceptor implementation: `omega-log-interceptor-spring-boot-starter`
- Core module only: `omega-log-core-spring-boot-starter`

If the project already imports `omega-bom-spring-boot-starter`, omit `<version>`.

## Quick Start

No manual opt-in is needed after adding the AOP or interceptor child module; it is auto-configured through `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`. By default only request headers, request parameters, response headers, and response parameters are captured. To extend the captured content and enable access logs, use config such as:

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
    access-log:
      enabled: true
      print-request: true
```

Annotate a controller method with `@Log` to record a business log:

```java
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Log(value = "Get user detail", module = "User management")
    @GetMapping("/{id}")
    public UserView getUser(@PathVariable Long id) {
        return userService.getUser(id);
    }
}
```

## Configuration Reference

Logging properties share the `framework.log` prefix and are enabled by the child module's auto-configuration via `@EnableConfigurationProperties(LogProperties.class)`:

| Property | Description |
| --- | --- |
| `framework.log.includes` | Set of included log details. Defaults to `REQUEST_HEADERS`, `REQUEST_PARAM`, `RESPONSE_HEADERS`, `RESPONSE_PARAM`. |
| `framework.log.exclude-patterns` | List of excluded route patterns. Defaults to empty. |
| `framework.log.access-log.enabled` | Whether to print access logs. Defaults to `false`. |
| `framework.log.access-log.print-request` | Whether access logs print request parameters (parsed from the JSON request body). Defaults to `false`. |
| `framework.log.access-log.truncate` | Whether to truncate overly long parameter values. Defaults to `false`. |
| `framework.log.access-log.threshold` | Character length threshold that triggers truncation. Defaults to `2000`. |
| `framework.log.access-log.max-length` | Maximum number of characters retained after truncation. Defaults to `50`. |
| `framework.log.access-log.long-param-suffix` | Suffix appended after truncation. Defaults to `...`. |
| `framework.log.access-log.filter-sensitive` | Whether to filter sensitive parameters. Defaults to `false`. |
| `framework.log.access-log.sensitive-fields` | Sensitive field names (exact, case-sensitive match). Defaults to empty. |

For full types, defaults, and behavior details, see [omega-log-core-spring-boot-starter](omega-log-core-spring-boot-starter/README.en.md#configuration-reference).

## Extension and Customization

- To persist logs to a database, publish them to MQ, etc., implement `LogService` and register it as a Spring bean. The default `DefaultLogServiceImpl` in auto-configuration is annotated with `@ConditionalOnMissingBean`, so your bean replaces it.
- To customize log collection behavior, extend `AbstractLogHandler`, implement `LogHandler`, and register it as a bean.
- If you depend only on `omega-log-core-spring-boot-starter`, you must register `LogFilter`, the aspect/interceptor, `LogHandler`, and `LogService` yourself.

## Related Documentation

- [Project overview](../README.en.md)
- [omega-log-core-spring-boot-starter (English)](omega-log-core-spring-boot-starter/README.en.md)
- [omega-log-aop-spring-boot-starter (English)](omega-log-aop-spring-boot-starter/README.en.md)
- [omega-log-interceptor-spring-boot-starter (English)](omega-log-interceptor-spring-boot-starter/README.en.md)
