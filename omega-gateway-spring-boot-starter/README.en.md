# omega-gateway-spring-boot-starter

[简体中文](README.md) | English

> The Omega Gateway module for reactive Spring Cloud Gateway (WebFlux) applications, providing Request-Id injection, JWT validation, allowlist handling, and unified JSON exception responses.

## Overview

`omega-gateway-spring-boot-starter` targets Spring Cloud Gateway reactive applications built on Java 21, Spring Boot 3.3.x, Spring Cloud 2023.0.x, and Spring Cloud Alibaba. `GatewayAutoConfiguration` registers `RequestIdFilter`, `TokenValidateGlobalFilter`, `GatewayExceptionHandler`, and the `DevToolsController` helper endpoint, and transitively brings in Gateway, LoadBalancer, Nacos Discovery, Actuator, Caffeine, Knife4j Gateway, `omega-core`, `omega-common`, `omega-i18n`, and `omega-json-jackson`.

The auto-configuration is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and uses `@AutoConfigureBefore({WebFluxAutoConfiguration.class, ErrorWebFluxAutoConfiguration.class})` to run before Spring Boot's default WebFlux configuration and error handling. It activates automatically after adding the dependency. This module is based on WebFlux and should be used in a separate application from servlet web modules such as `omega-web-spring-boot-starter`.

## Features

- **Request-Id filter**: `RequestIdFilter` (`@Order(0)`) generates a UUID for requests without a `Request-Id` header and adds it to the request headers for downstream services and error responses.
- **Token validation filter**: `TokenValidateGlobalFilter` (highest precedence) validates `Authorization: Bearer <JWT>` using `JwtUtil.parseToken`, with a global toggle, a method/path allowlist, and a built-in list of documentation paths.
- **Unified exception handling**: `GatewayExceptionHandler` converts `NotFoundException`, `ResponseStatusException`, and unexpected throwables into unified `Result` JSON responses with status 404, the exception's own status, and 500 respectively, returning localized messages according to `Accept-Language`.
- **i18n support**: registers `OmegaLocaleContextResolver` (`LocaleContextResolver`); token validation failures and exception responses resolve multilingual messages through `I18nMessageResolver` and set the `Content-Language` header.
- **Default gateway configuration**: the bundled `default-gateway.yml` sets port `18080`, redirects `/` to `/doc.html`, enables the discovery locator, configures cache defaults, and provides basic Actuator settings.
- **DevTools compatibility**: `DevToolsController` answers Chrome DevTools probes to `/.well-known/appspecific/com.chrome.devtools.json` with `{}`.
- **Built-in favicon**: `static/` contains the transparent line-art kitten icon in the grape-soda palette as `favicon.svg`, `favicon.ico` (multi-size 16/32/48/64), and PNG variants `favicon-16x16` through `favicon-512x512` (16/32/48/64/96/128/144/180/192/256/512), plus the standard aliases `apple-touch-icon.png` (180×180), `android-chrome-192x192.png`, and `android-chrome-512x512.png`. `/favicon.ico` is in the built-in allowlist and is served by Spring Boot WebFlux static resource handling on default browser requests; applications can override it with their own `static/` resources.
- **Documentation aggregation dependency**: includes `knife4j-gateway-spring-boot-starter` so gateway-level API documentation aggregation can be enabled when needed.
- **Utilities**: `ServerUtil` provides helpers for reading request IDs and writing JSON `Result` responses.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project builds against Spring Boot 3.3.13)
- Spring Cloud 2023.0.x (Gateway, LoadBalancer)
- Spring Cloud Alibaba 2023.0.x (when using Nacos Discovery)
- Maven 3.8+

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-gateway-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module is based on `spring-cloud-starter-gateway` (WebFlux); do not combine it with `spring-boot-starter-web` or `omega-web-spring-boot-starter` in the same gateway application.

## Quick Start

Auto-configuration activates after adding the dependency. The example below overrides the default port and root route, and configures a business route, allowlist, and token secret:

```yaml
server:
  port: 8080

spring:
  application:
    name: omega-gateway
  cloud:
    gateway:
      routes:
        - id: user-service
          uri: lb://user-service
          predicates:
            - Path=/api/users/**

framework:
  gateway:
    validate-token: true
    # Required; the gateway only reads the secret from framework.gateway.token-secret
    token-secret: replace-with-a-long-random-secret
    allow-list:
      - method: GET
        path: /public/**
      - path: /actuator/health
```

> Tip: `default-gateway.yml` redirects `/` to `/doc.html` by default and enables the discovery route locator. Override `spring.cloud.gateway.routes` or disable `spring.cloud.gateway.discovery.locator.enabled` if you do not need them.

## Usage

### Token Validation and Allowlist

`TokenValidateGlobalFilter` runs as follows:

1. If `framework.gateway.validate-token` is `false`, every request passes through.
2. If the request path matches the built-in documentation allowlist, it passes through. The built-in list includes `/`, `/doc.html`, `/favicon.ico`, `/swagger-ui.html`, `/swagger-ui/**`, `/v3/api-docs/**`, `/webjars/**`, and prefixed variants `/*/doc/**`, `/*/v2/api-docs/**`, `/*/v3/api-docs/**`, `/*/webjars/**`, `/*/swagger-resources/**`, `/*/swagger-ui.html`.
3. If the request matches an entry in `framework.gateway.allow-list`, it passes through.
   - A blank `method` matches any HTTP method; otherwise method names are compared case-insensitively.
   - `path` is matched with Spring `PathPattern` syntax, such as `/info`, `/info/`, or `/info/**`.
4. The `Authorization` header must start with `Bearer ` and pass `JwtUtil.parseToken(token, tokenSecret)` (valid signature, not expired, non-blank secret). A valid token passes through.
5. A missing or invalid token yields HTTP 401 with a JSON `Result`: `code` is `HttpStatus.UNAUTHORIZED.toString()` (that is, `401 UNAUTHORIZED`), `message` is resolved from `error.gateway.unauthorized` for the request locale (falling back to `Unauthorized`), `requestId` comes from the request header or a generated UUID, and `Content-Language` is set.

Notes:

- The gateway only validates the token; it does not parse user claims or populate user context. Downstream servlet services can use `omega-web-spring-boot-starter`'s `UserTransmitFilter` and `TokenService` to populate `UserContext`.
- The gateway only reads `framework.gateway.token-secret`; it does not fall back to `framework.web.token-secret` or an environment variable. If you also use the web module, configure the same secret on both sides (for example, `framework.gateway.token-secret` on the gateway and the same value in `framework.web.token-secret` or `framework.gateway.token-secret` downstream).
- The `/.well-known/appspecific/com.chrome.devtools.json` endpoint served by `DevToolsController` is not in the built-in allowlist; when token validation is enabled and browsers need direct access, add it to `allow-list` or disable validation.
- When the allowlist is absent or empty, only the built-in documentation paths are exempt from tokens.

Example token issuance (normally done by an authentication service):

```java
String secret = "replace-with-a-long-random-secret";
String jwt = JwtUtil.generateToken(
        Map.of("id", 1001L, "username", "alice"), secret);
// Clients send: Authorization: Bearer <jwt>
```

### Request ID

When the `Request-Id` header is missing or blank, `RequestIdFilter` generates a UUID and adds it to the request header. It only mutates the request (not the response header); the header is forwarded to downstream services and used as `requestId` in the gateway's own error responses. The constant is `HttpHeaderConstant.REQUEST_ID`.

### Exception Handling

`GatewayExceptionHandler` implements `ErrorWebExceptionHandler` with `@Order(-1)`, and the auto-configuration runs before `ErrorWebFluxAutoConfiguration`:

| Exception | HTTP status | Response message (`Result.message`) |
| --- | --- | --- |
| `NotFoundException` | 404 | Resolves `error.gateway.not-found`, falling back to `Not Found` |
| `ResponseStatusException` | The exception's status code | Keeps a non-blank exception `reason`; otherwise resolves the status-specific `error.gateway.*` key (400/401/403/404/405/429/500/503, etc.) |
| Any other `Throwable` | 500 | Resolves `error.gateway.internal-error`, falling back to `Internal Server Error` without exposing internal details |

The response `Content-Type` is always `application/json`, `Content-Language` is set, and the body is written by `ServerUtil.write` as `Result.fail(statusCode.toString(), message).withRequestId(requestId)`. `requestId` comes from the `Request-Id` request header or a newly generated UUID.

### Internationalization (i18n)

This module transitively depends on `omega-i18n-spring-boot-starter`:

- Registers the `LocaleContextResolver` bean `omegaLocaleContextResolver` (`OmegaLocaleContextResolver`), which resolves the locale from `Accept-Language` and supports per-exchange overrides in `ServerWebExchange` attributes.
- `GatewayExceptionHandler` and `TokenValidateGlobalFilter` obtain the locale from the `ServerWebExchange` / `LocaleContextResolver` and resolve `error.gateway.*` messages through `I18nMessageResolver` without relying on ThreadLocal.
- WebFlux responses also set `Content-Language`; the default locale and supported locales are controlled by `framework.i18n.*`; see [i18n module documentation](../omega-i18n-spring-boot-starter/README.en.md).
- The gateway preserves the `Accept-Language` request header when forwarding, allowing downstream services to respond in the same language.

### Default YAML Behavior

`default-gateway.yml` provides these defaults (all overridable):

- `server.port: 18080`
- `spring.cache.type: caffeine`, `spring.cache.spec: maximumSize=500, expireAfterWrite=30s` (literally from the default file; to have Spring Boot bind a Caffeine spec, override with the standard `spring.cache.caffeine.spec` key)
- `spring.cloud.gateway.discovery.locator.enabled: true` and `lower-case-service-id: true`
- A default `root-to-doc` route: requests with `Path=/` are redirected 302 to `/doc.html`, with `order: -1` and `uri` pointing to `http://127.0.0.1:${server.port}`
- Actuator exposes `health,info`, `management.info.git.mode: full`, and metrics tag `application: ${spring.application.name}`

## Configuration Reference

`GatewayConfiguration` binds the prefix `framework.gateway`:

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.gateway.validate-token` | `Boolean` | `true` | Whether token validation is enabled; `false` lets every request through |
| `framework.gateway.token-secret` | `String` | none | JWT validation secret; a valid secret is required when validation is enabled |
| `framework.gateway.allow-list` | `List<HttpEndpoint>` | none (empty) | Allowlist of paths that skip validation |
| `framework.gateway.allow-list[].method` | `String` | none | HTTP method to match; blank matches any method, comparison is case-insensitive |
| `framework.gateway.allow-list[].path` | `String` | none | Path to match using `PathPattern` syntax, such as `/info` or `/info/**` |

The bundled default YAML also contains these keys:

| Property | Default | Description |
| --- | --- | --- |
| `server.port` | `18080` | Default gateway port |
| `spring.cache.type` | `caffeine` | Cache type |
| `spring.cache.spec` | `maximumSize=500, expireAfterWrite=30s` | Cache spec key declared in the default YAML (see note above) |
| `spring.cloud.gateway.discovery.locator.enabled` | `true` | Enables the discovery-based route locator |
| `spring.cloud.gateway.discovery.locator.lower-case-service-id` | `true` | Lowercases service IDs in routes |
| `spring.cloud.gateway.routes` | `root-to-doc` (`/` → 302 `/doc.html`) | Default root redirect route |
| `management.endpoints.web.exposure.include` | `health,info` | Exposed Actuator endpoints |
| `management.info.git.mode` | `full` | Actuator Git information mode |
| `management.metrics.tags.application` | `${spring.application.name}` | Application metrics tag |

## Extension and Customization

- The auto-configured `RequestIdFilter`, `TokenValidateGlobalFilter`, and `GatewayExceptionHandler` beans all use `@ConditionalOnMissingBean`; declare a bean of the same type to replace the default.
- To customize token validation, declare your own `GlobalFilter` bean and inject `GatewayConfiguration` to read the allowlist and secret, or replace the `TokenValidateGlobalFilter` bean directly.
- Define business routes by overriding `spring.cloud.gateway.routes`; the discovery locator and Nacos Discovery follow native Spring Cloud Gateway / Nacos configuration.
- Knife4j Gateway aggregation: the module includes `knife4j-gateway-spring-boot-starter`; its aggregation switch defaults to off and the bundled YAML does not set `knife4j.gateway.*`. Enable and configure it per Knife4j Gateway properties when needed.
- To change the error response format, replace `GatewayExceptionHandler` or reuse `ServerUtil.write` to emit the unified `Result` structure.
- To customize locale resolution, declare your own `LocaleContextResolver` bean to override the default `omegaLocaleContextResolver`.

## Related Documentation

- [Project root README](../README.en.md)
- [Web module omega-web-spring-boot-starter](../omega-web-spring-boot-starter/README.en.md)
- [API documentation module omega-api-doc-spring-boot-starter](../omega-api-doc-spring-boot-starter/README.en.md)
- [Common utilities module omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.en.md)
- [i18n module omega-i18n-spring-boot-starter](../omega-i18n-spring-boot-starter/README.en.md)
