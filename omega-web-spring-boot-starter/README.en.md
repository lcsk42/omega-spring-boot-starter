# omega-web-spring-boot-starter

[简体中文](README.md) | English

> The Omega web module for servlet-based Spring Boot applications, providing unified response wrapping, global exception handling, validation, user context propagation, Feign extensions, and DispatcherServlet warm-up.

## Overview

`omega-web-spring-boot-starter` targets servlet-style Spring MVC applications built on Java 21 and Spring Boot 3.3.x. It auto-configures common web components through `WebAutoConfiguration` and `FeignSupportConfig`, and transitively brings in `omega-json-jackson`, `omega-api-doc`, `omega-common`, `omega-i18n`, OpenFeign, Actuator, Nacos Discovery, Hibernate Validator, LoadBalancer, and Caffeine.

Both auto-configuration classes are registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, so adding the dependency is enough—no manual `@Enable*` annotation is needed. The bundled `classpath:default-web.yml` sets `server.port` to `0` (random port) and narrows the exposed Actuator endpoints; real applications will usually override these defaults in `application.yml`.

## Features

- **Unified responses**: `GlobalResultHandler` wraps non-`Result` return values of `@RestController` methods into `Result<T>` and attaches a `Request-Id`; `@RawResponse` on a class or method skips wrapping.
- **Global exception handling**: `GlobalExceptionHandler` handles validation exceptions, `AbstractException` business exceptions, and uncaught throwables, maps HTTP status codes by error source, and resolves messages through `I18nMessageResolver` using the request locale.
- **Validation**: registers a `MessageSource`-backed `Validator` and provides the `@EnumValue` and `@JsonString` constraints plus `ValidationGroup.Create` / `ValidationGroup.Update` groups, with localized validation messages.
- **i18n integration**: registers an `Accept-Language`-based `OmegaLocaleResolver` and `I18nLocaleFilter`, synchronizes `LocaleContextHolder` / `I18nContext`, and sets the `Content-Language` response header.
- **Enum parameter conversion**: `BaseEnumConverterFactory` converts request parameter strings into enums by `BaseEnum#getValue()`.
- **User context propagation**: `UserTransmitFilter` parses `Authorization: Bearer ...`, resolves a `BaseUserInfoDTO` through the replaceable `TokenService`, stores it in `UserContext`, and clears it after the request.
- **Feign support**: unwraps downstream `Result<T>` responses, forwards request headers (filtering hop-by-hop headers), disables retries, and enables inheritable thread context on `DispatcherServlet`.
- **Startup warm-up**: `InitializeDispatcherServletHandler` calls the hidden `/initialize/dispatcher-servlet` endpoint after startup to reduce first-request latency.
- **Utilities**: `ServletUtil` offers helpers for request bodies, headers, cookies, form detection, and file downloads; `WebUtil` provides `PathPattern` matching and `HandlerMethod` lookup.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project builds against Spring Boot 3.3.13)
- Spring Cloud 2023.0.x (Feign and Nacos Discovery dependencies are brought in transitively)
- Maven 3.8+

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-web-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

You can also import `omega-bom-spring-boot-starter` first and omit `<version>`. This starter transitively provides JSON, API documentation, common utilities, OpenFeign, Actuator, and Nacos Discovery, making it a solid baseline for servlet web services.

## Quick Start

Auto-configuration activates as soon as the dependency is present. Override the default port and configure a JWT secret in `application.yml`:

```yaml
server:
  port: 8080

framework:
  web:
    # Used to parse Authorization: Bearer <JWT>; prefer a random secret of at least 32 bytes
    token-secret: replace-with-a-long-random-secret
```

Write a regular controller; its return value is wrapped into `Result` automatically:

```java
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.web.annotation.RawResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping("/{id}")
    public UserDTO getUser(@PathVariable Long id) {
        return new UserDTO(id, "demo");
    }

    @GetMapping("/raw")
    @RawResponse
    public String raw() {
        return "plain-text-response";
    }
}
```

## Usage

### Unified Responses and @RawResponse

`GlobalResultHandler` applies these rules:

- Only `@RestController` return values are handled; documentation paths (`/doc/**`, `/v2/api-docs/**`, `/v3/api-docs/**`, `/webjars/**`, `/swagger-resources/**`, `/swagger-ui.html`) are skipped.
- Values that are already `Result` are left untouched.
- Controllers or methods annotated with `@RawResponse` are skipped.
- Other values are wrapped as `Result.ok(body)`, using the `Request-Id` request header or a generated UUID as `requestId`.
- A `null` body produces an empty successful `Result`.
- When the return type is `String`, the `Result` is serialized to JSON and the response `Content-Type` is set to `application/json`, avoiding the default `text/plain` output.

### Global Exception Handling

`GlobalExceptionHandler` behaves as follows:

| Exception | HTTP status | Response body |
| --- | --- | --- |
| `MethodArgumentNotValidException` | 400 | `Result.fail(CLIENT_ERROR, message, fieldErrors)`; `message` resolves `error.common.validation.failed`, and `data` maps field names to lists of messages |
| `AbstractException` (`ErrorSourceEnum.CLIENT`) | 400 | `Result.fail(errorCode, localizedMessage)`, resolved from `messageKey` + `messageArgs` with the request locale; a missing key returns the key |
| `AbstractException` (`ErrorSourceEnum.SERVICE`) | 500 | Same as above |
| `AbstractException` (`ErrorSourceEnum.REMOTE`) | 503 | Same as above |
| `AbstractException` (null source) | 500 | Same as above |
| Any other `Throwable` | 500 | Localized `error.common.internal-error` message; internal details are hidden unless `framework.i18n.expose-internal-message=true` |

Responses include a `requestId` when possible: the `Request-Id` header is used first, otherwise a new UUID is generated.

### Internationalization (i18n)

This module transitively depends on `omega-i18n-spring-boot-starter` and auto-registers:

- `localeResolver` (bean named `localeResolver`, type `OmegaLocaleResolver`): parses the request locale from `Accept-Language` with quality weights and default-locale fallback; supports a request-scoped override via `request.setAttribute(OmegaLocaleResolver.LOCALE_OVERRIDE_ATTRIBUTE, locale)`.
- `i18nLocaleFilter` (order `Ordered.HIGHEST_PRECEDENCE + 10`): writes the resolved locale to `LocaleContextHolder` and `I18nContext`, sets the `Content-Language` response header, and cleans up in `finally`.
- `GlobalExceptionHandler` and `Validator` resolve `ErrorCode`, `AbstractException`, validation constraint, and generic error messages through `I18nMessageResolver` / `MessageSource`; all text comes from properties bundles, and exception objects hold no localized literals.

```java
// Clients select a language with the standard header:
// Accept-Language: en-US,en;q=0.9
@GetMapping("/users/{id}")
public Result<UserDTO> getUser(@PathVariable Long id) {
    return Result.ok(userService.getUser(id));
}
```

Missing or unsupported locales fall back to `framework.i18n.default-locale` (default `zh_CN`). See [omega-i18n-spring-boot-starter](../omega-i18n-spring-boot-starter/README.en.md) for full configuration and bundle conventions.

### Validation

If no `Validator` bean exists, `WebAutoConfiguration` registers one backed by `MessageSource`. You can use Jakarta Bean Validation directly together with the annotations and groups from this module:

```java
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import com.lcsk42.frameworks.starter.web.annotation.EnumValue;
import com.lcsk42.frameworks.starter.web.annotation.JsonString;
import com.lcsk42.frameworks.starter.web.validation.ValidationGroup;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum Status implements BaseEnum<Integer> {
    DISABLED(0, "Disabled"),
    ACTIVE(1, "Active");

    private final Integer value;
    private final String description;
}

public class CreateUserRequest {

    @NotBlank(message = "Username must not be blank", groups = ValidationGroup.Create.class)
    private String username;

    @EnumValue(value = Status.class, message = "Invalid status")
    private Integer status;

    @JsonString(message = "Extra must be valid JSON")
    private String extra;
}
```

Use `@Valid` or `@Validated` in controllers:

```java
@PostMapping
public UserDTO create(@Validated(ValidationGroup.Create.class) @RequestBody CreateUserRequest request) {
    // ...
}
```

Constraint details:

- `@EnumValue`: supports `value` (enum class; for `BaseEnum` it compares `BaseEnum#getValue()`, otherwise `toString()`), `enumValues` (explicit allowed string values, taking precedence over `value`), `method` (no-arg accessor used to obtain the compared value), and `message` (default `{validation.enum.invalid}`, resolved by the message source for the current locale). `null` is considered valid; array and `Iterable` values are validated element by element.
- `@JsonString`: blank strings are valid; otherwise `JacksonUtil.isJson` must parse the value as JSON; `message` defaults to `{validation.json.invalid}` and supports i18n.
- `ValidationGroup`: extends `jakarta.validation.groups.Default` and provides the `Create` and `Update` sub-groups.

### User Context and TokenService

`UserTransmitFilter` is registered for `/*` with order `100`. When the `Authorization` header starts with `Bearer `, it calls `TokenService#handlerToken(String)` and stores the returned `BaseUserInfoDTO` in `UserContext`; `UserContext.removeUser()` runs in `finally` after the request.

The default `TokenServiceDefaultImpl` validates signature and expiration through `JwtUtil.parseToken(token, secret)` and reads `id` (`Long`) and `username` from the JWT claims. It returns `BaseUserInfoDTO.empty()` when the token is invalid or the secret is missing. The auto-configured bean resolves the secret in this order:

1. `framework.web.token-secret`
2. `framework.gateway.token-secret`
3. Environment variable `FRAMEWORK_GATEWAY_TOKEN_SECRET`

Issuing and using a token:

```java
String secret = "replace-with-a-long-random-secret";
String jwt = JwtUtil.generateToken(
        Map.of("id", 1001L, "username", "alice"), secret);
// Clients send the header: Authorization: Bearer <jwt>
String authorization = JwtUtil.TOKEN_PREFIX + jwt;

// Read the current user in a controller or service
Long userId = UserContext.getUserId();
BaseUserInfoDTO user = UserContext.getUser();
```

To integrate a custom authentication system, declare your own `TokenService` bean to replace the default (for example, to parse tokens differently or call a remote auth service):

```java
import com.lcsk42.frameworks.starter.convention.model.BaseUserInfoDTO;
import com.lcsk42.frameworks.starter.web.service.TokenService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TokenConfiguration {

    @Bean
    public TokenService tokenService() {
        // The token argument is the full "Bearer <token>" string
        return token -> {
            String rawToken = token.substring("Bearer ".length());
            // Validate and parse rawToken
            return BaseUserInfoDTO.of(1001L, "alice", token);
        };
    }
}
```

### Feign Support

`FeignSupportConfig` is auto-configured and provides:

- **Response decoding**: when a Feign method's return type is not `Result`, `FeignResultDecoder` first decodes the downstream response as `Result`; on success it converts `data` to the declared return type, and on failure it throws `ServiceException` with `BaseErrorCode.SERVICE_FEIGN_ERROR`. If the method itself declares `Result`, it is decoded as-is.
- **Header forwarding**: `RequestInterceptor` copies headers from the current servlet request to the outgoing request, filtering hop-by-hop headers such as `Host`, `Content-Length`, `Transfer-Encoding`, `Connection`, `Keep-Alive`, `TE`, `Trailer`, `Upgrade`, `Proxy-Authenticate`, and `Proxy-Authorization`.
- **No retries**: the `Retryer` bean is `Retryer.NEVER_RETRY`.
- **Inheritable thread context**: a `BeanPostProcessor` sets `DispatcherServlet.threadContextInheritable` to `true` so TransmittableThreadLocal values can propagate to async threads.

```java
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "order-service", path = "/api/orders")
public interface OrderClient {

    // The downstream service returns Result<OrderDTO>; declare OrderDTO here and let FeignResultDecoder unwrap it
    @GetMapping("/{id}")
    OrderDTO getOrder(@PathVariable("id") Long id);
}
```

Note: Feign clients still need `@EnableFeignClients` on your application class.

## Configuration Reference

This module has no `@ConfigurationProperties` class; all configuration comes from the bundled default YAML or keys read directly by `WebAutoConfiguration`:

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `server.port` | `Integer` | `0` | The built-in default YAML sets a random port; override it in real applications |
| `management.endpoints.web.exposure.include` | `String` | `health,info` | Actuator endpoints exposed by the built-in default YAML |
| `management.info.git.mode` | `String` | `full` | Actuator Git information mode |
| `management.metrics.tags.application` | `String` | `${spring.application.name}` | Application tag for metrics |
| `framework.web.token-secret` | `String` | none | JWT secret for user context; primary property |
| `framework.gateway.token-secret` | `String` | none | Fallback secret when `framework.web.token-secret` is empty |
| `FRAMEWORK_GATEWAY_TOKEN_SECRET` | environment variable | none | Fallback secret when both properties above are empty |

i18n settings are provided by `omega-i18n-spring-boot-starter` under `framework.i18n` (for example `framework.i18n.default-locale` and `framework.i18n.supported-locales`); see the [i18n module documentation](../omega-i18n-spring-boot-starter/README.en.md).

`default-web.yml` is loaded via `@PropertySource` and `YamlPropertySourceFactory`; values from `application.yml`, a config center, or command-line arguments override these defaults.

## Extension and Customization

- The following beans use `@ConditionalOnMissingBean` and can be replaced by declaring your own bean of the same type: `GlobalExceptionHandler`, `GlobalResultHandler`, `TokenService`, `Validator`, and `localeResolver` (bean name `localeResolver`).
- `WebConfiguration` implements `WebMvcConfigurer` and forwards `/` to `/actuator`. Add your own `WebMvcConfigurer` for custom root handling, interceptors, and similar behavior.
- Two `RestTemplate` beans are registered: `simpleRestTemplate` (backed by a `SimpleClientHttpRequestFactory` with 5-second connect and read timeouts) and `restTemplate` from Feign support (with JSON converters for `text/html` and `text/plain`). Use `@Qualifier` if you inject by type and need a specific one.
- To disable an auto-configuration, exclude `WebAutoConfiguration` or `FeignSupportConfig` using standard Spring Boot mechanisms.
- `InitializeDispatcherServletController` is hidden from API docs with `@Hidden`; the endpoint path constant is available as `WebAutoConfiguration.INITIALIZE_PATH`.

## Related Documentation

- [Project root README](../README.en.md)
- [API documentation module omega-api-doc-spring-boot-starter](../omega-api-doc-spring-boot-starter/README.en.md)
- [Common utilities module omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.en.md)
- [Conventions module omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
- [i18n module omega-i18n-spring-boot-starter](../omega-i18n-spring-boot-starter/README.en.md)
- [Gateway module omega-gateway-spring-boot-starter](../omega-gateway-spring-boot-starter/README.en.md)
