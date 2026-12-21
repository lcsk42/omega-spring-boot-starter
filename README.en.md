# Omega Spring Boot Starter

[简体中文](README.md) | English

> A collection of ready-to-use Spring Boot 3 starters that package common enterprise capabilities—foundation utilities, web infrastructure, caching, database access, file storage, Excel, logging, messaging, distributed governance, security, and cryptography—into independently consumable auto-configuring modules.

## Overview

Omega Spring Boot Starter is a multi-module Maven project built on Java 21, Spring Boot 3.3.13, Spring Cloud 2023.0.6, and Spring Cloud Alibaba 2023.0.3.2. It centers on Spring Boot auto-configuration, consistent configuration namespaces, unified response and exception models, and replaceable extension points so application teams can bootstrap a stable and consistent foundation quickly.

Key characteristics:

- **Ready to use**: Each starter is auto-configured through `AutoConfiguration.imports`; no manual `@Enable*` annotations are required.
- **Sensible defaults**: Modules ship with practical defaults that applications can override in `application.yml`.
- **Extensible by design**: Core beans use `@ConditionalOnMissingBean`, and default implementations can be replaced with custom beans or SPI implementations.
- **Consistent conventions**: Configuration uses the `framework.*` prefix; responses, errors, exceptions, and enums follow `Result<T>`, `ErrorCode`, `AbstractException`, and `BaseEnum<T>`.
- **Pluggable implementations**: Caching, databases, file storage, logging, security, and cryptography separate core contracts from provider implementations so you can choose only what you need.

## Requirements

- JDK 21 (required)
- Maven 3.8+
- Spring Boot 3.3.x
- Spring Cloud 2023.0.x (when using Gateway, Feign, or Nacos Discovery)
- Spring Cloud Alibaba 2023.0.x (when using Nacos features)

## Quick Start

### 1. Import the BOM

It is recommended to manage all Omega starter versions with `omega-bom-spring-boot-starter`:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>com.lcsk42</groupId>
            <artifactId>omega-bom-spring-boot-starter</artifactId>
            <version>1.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

### 2. Add the Required Starter

For example, add `omega-web-spring-boot-starter` to a web application:

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-web-spring-boot-starter</artifactId>
</dependency>
```

`omega-web-spring-boot-starter` transitively brings in JSON, API documentation, common utilities, OpenFeign, Actuator, Nacos Discovery, and related dependencies, making it a good baseline for servlet-based web services.

### 3. Write a Controller

```java
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    @GetMapping("/{id}")
    public Result<UserResponse> getUser(@PathVariable Long id) {
        return Result.ok(new UserResponse(id, "demo"));
    }
}
```

When you return a `Result`, it is serialized as-is. For any other return value from a `@RestController` that is not annotated with `@RawResponse`, `GlobalResultHandler` wraps it into a `Result` and attaches a `requestId`.

### 4. Override Default Configuration

Each module loads built-in defaults from `classpath:default-*.yml`. For example, the Web module defaults to `server.port=0`, which can be overridden in `application.yml`:

```yaml
server:
  port: 8080
```

All module-specific configuration lives under `framework.*`; see each module's documentation for its complete configuration reference.

## Module Overview

### Foundation

| Module | Description |
| --- | --- |
| [`omega-core-spring-boot-starter`](omega-core-spring-boot-starter/README.en.md) | Core infrastructure: Spring context holder, `Singleton`, YAML property source factory, application initialization event, and shared constants. |
| [`omega-convention-spring-boot-starter`](omega-convention-spring-boot-starter/README.en.md) | Shared conventions: `Result<T>`, `ErrorCode`, exception hierarchy, `BaseEnum<T>`, and pagination models. |
| [`omega-i18n-spring-boot-starter`](omega-i18n-spring-boot-starter/README.en.md) | i18n infrastructure: unified `MessageSource`, `Accept-Language` locale resolution, message-key lookup for errors, context propagation, and modular bundles. |
| [`omega-design-pattern-spring-boot-starter`](omega-design-pattern-spring-boot-starter/README.en.md) | Design-pattern support: strategy selector and chain-of-responsibility context abstractions. |
| [`omega-common-spring-boot-starter`](omega-common-spring-boot-starter/README.en.md) | Common utilities: Snowflake IDs, JWT, time/SpEL/IP/network helpers, thread pools, `UserContext`, MapStruct converters, and more. |
| [`omega-test-spring-boot-starter`](omega-test-spring-boot-starter/README.en.md) | Test dependency aggregation and testing support. |

### Web & Gateway

| Module | Description |
| --- | --- |
| [`omega-json-spring-boot-starter`](omega-json-spring-boot-starter/README.en.md) | JSON aggregator containing the [core contract](omega-json-spring-boot-starter/omega-json-core-spring-boot-starter/README.en.md) and the [Jackson implementation](omega-json-spring-boot-starter/omega-json-jackson-spring-boot-starter/README.en.md), with custom serialization for `BaseEnum`, large numbers, and more. |
| [`omega-web-spring-boot-starter`](omega-web-spring-boot-starter/README.en.md) | Web essentials: unified response wrapping, global exception handling, validation, user context propagation, Feign support, and DispatcherServlet warm-up. |
| [`omega-api-doc-spring-boot-starter`](omega-api-doc-spring-boot-starter/README.en.md) | Knife4j/springdoc defaults, API grouping utilities, and enum parameter documentation support. |
| [`omega-gateway-spring-boot-starter`](omega-gateway-spring-boot-starter/README.en.md) | Spring Cloud Gateway (WebFlux) filters, token validation, allowlists, and global exception handling. |

### Data & Storage

| Module | Description |
| --- | --- |
| [`omega-cache-spring-boot-starter`](omega-cache-spring-boot-starter/README.en.md) | Caching aggregator containing the [cache core contract](omega-cache-spring-boot-starter/omega-cache-core-spring-boot-starter/README.en.md) and the [Redisson implementation](omega-cache-spring-boot-starter/omega-cache-redisson-spring-boot-starter/README.en.md), supporting TTL, distributed locks, Bloom filters, and more. |
| [`omega-database-spring-boot-starter`](omega-database-spring-boot-starter/README.en.md) | Database aggregator containing [query core annotations](omega-database-spring-boot-starter/omega-database-core-spring-boot-starter/README.en.md), the [MyBatis-Plus implementation](omega-database-spring-boot-starter/omega-database-mybatis-plus-spring-boot-starter/README.en.md), and the [MyBatis-Flex implementation](omega-database-spring-boot-starter/omega-database-mybatis-flex-spring-boot-starter/README.en.md). |
| [`omega-file-spring-boot-starter`](omega-file-spring-boot-starter/README.en.md) | File storage aggregator containing the [core SPI](omega-file-spring-boot-starter/omega-file-core-spring-boot-starter/README.en.md), [local storage](omega-file-spring-boot-starter/omega-file-local-spring-boot-starter/README.en.md), [AWS S3](omega-file-spring-boot-starter/omega-file-aws-spring-boot-starter/README.en.md), [Aliyun OSS](omega-file-spring-boot-starter/omega-file-aliyun-spring-boot-starter/README.en.md), and [SFTP](omega-file-spring-boot-starter/omega-file-sftp-spring-boot-starter/README.en.md). |
| [`omega-excel-spring-boot-starter`](omega-excel-spring-boot-starter/README.en.md) | Excel import/export based on Fesod Sheet, including the [Fesod Sheet implementation](omega-excel-spring-boot-starter/omega-excel-fesod-sheet-spring-boot-starter/README.en.md) with `@ExcelResponse`, `@RequestExcelData`, converters, and validators. |

### Messaging & Integration

| Module | Description |
| --- | --- |
| [`omega-mq-spring-boot-starter`](omega-mq-spring-boot-starter/README.en.md) | Message-queue aggregator containing the [RocketMQ implementation](omega-mq-spring-boot-starter/omega-mq-rocket-spring-boot-starter/README.en.md), with a shared producer template and naming utilities. |
| [`omega-message-spring-boot-starter`](omega-message-spring-boot-starter/README.en.md) | Messaging aggregator containing [mail support](omega-message-spring-boot-starter/omega-message-mail-spring-boot-starter/README.en.md) and [WebSocket support](omega-message-spring-boot-starter/omega-message-websocket-spring-boot-starter/README.en.md). |

### Cross-Cutting Concerns

| Module | Description |
| --- | --- |
| [`omega-log-spring-boot-starter`](omega-log-spring-boot-starter/README.en.md) | Logging aggregator containing [log core](omega-log-spring-boot-starter/omega-log-core-spring-boot-starter/README.en.md), [AOP logging](omega-log-spring-boot-starter/omega-log-aop-spring-boot-starter/README.en.md), and [interceptor logging](omega-log-spring-boot-starter/omega-log-interceptor-spring-boot-starter/README.en.md). |
| [`omega-idempotent-spring-boot-starter`](omega-idempotent-spring-boot-starter/README.en.md) | Idempotency control for HTTP endpoints and MQ consumers using `@Idempotent` and Redisson. |
| [`omega-rate-limiter-spring-boot-starter`](omega-rate-limiter-spring-boot-starter/README.en.md) | Rate limiting using `@RateLimiter` and Redisson. |
| [`omega-security-spring-boot-starter`](omega-security-spring-boot-starter/README.en.md) | Security aggregator containing [field masking](omega-security-spring-boot-starter/omega-security-mask-spring-boot-starter/README.en.md) (`@JsonMask`) and [XSS filtering](omega-security-spring-boot-starter/omega-security-xss-spring-boot-starter/README.en.md). |
| [`omega-crypto-spring-boot-starter`](omega-crypto-spring-boot-starter/README.en.md) | Cryptography aggregator containing the [crypto core](omega-crypto-spring-boot-starter/omega-crypto-core-spring-boot-starter/README.en.md) (AES/RSA/Base64) and [API encryption support](omega-crypto-spring-boot-starter/omega-crypto-api-spring-boot-starter/README.en.md) (`@ApiEncrypt`). |

### Dependency Management

| Module | Description |
| --- | --- |
| [`omega-bom-spring-boot-starter`](omega-bom-spring-boot-starter/README.en.md) | Importable BOM that manages versions of all Omega starters. |
| [`omega-dependencies`](omega-dependencies/README.en.md) | Internal parent POM that centralizes third-party dependency versions, plugin versions, and plugin configuration. |

## Conventions

### Auto-Configuration

- Every auto-configuration is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`.
- Built-in defaults are loaded from `classpath:default-*.yml` via `@PropertySource` and `YamlPropertySourceFactory`; user configuration overrides the defaults.
- Default beans can be replaced via `@ConditionalOnMissingBean`, and feature toggles use `@ConditionalOnProperty`.
- On completion, auto-configurations log `[Omega] - Auto Configuration '<Name>' completed initialization.` at `DEBUG` level.

### Configuration Namespace

Module configuration uses the `framework.*` prefix, for example:

- `framework.api-doc`
- `framework.cache.redis`
- `framework.database.mybatis-plus`
- `framework.database.mybatis-flex`
- `framework.file.upload`
- `framework.gateway`
- `framework.json.jackson`
- `framework.log`
- `framework.message.mail`
- `framework.message.web-socket`
- `framework.rate-limiter`
- `framework.security.xss`
- `framework.crypto.api-crypto`
- `framework.i18n`

Refer to each module's documentation and the `@ConfigurationProperties` classes / `default-*.yml` files for the complete list and defaults.

### Internationalization (i18n)

- All framework messages are resolved through `OmegaMessageSource` and `I18nMessageResolver` from `omega-i18n-spring-boot-starter`, using standard `Accept-Language` negotiation with `zh_CN` as the default locale and `zh_CN` / `en_US` supported out of the box.
- Module messages live in `i18n/omega/<module>/messages.properties` and `messages_zh_CN.properties`, are discovered automatically, and are merged with the application's `spring.messages.basename` bundles.
- `ErrorCode.getMessageKey()` supplies message keys; `AbstractException` carries `messageKey` and runtime arguments; `GlobalExceptionHandler` and `GatewayExceptionHandler` resolve messages at the response boundary using the request locale, while logs remain technical.
- The Web module registers `OmegaLocaleResolver` and `I18nLocaleFilter` and sets `Content-Language`; Gateway uses a WebFlux `LocaleContextResolver`; async work propagates locale via `I18nContext` and `I18nTaskDecorator`.

### Shared Models and Error Handling

- `BaseEnum<T>` is the shared contract for business enums and is wired into Jackson, MyBatis-Plus, Spring MVC, Fesod Excel, and API documentation.
- `ErrorCode` generates codes in `SOURCE-DOMAIN-NNN` format (for example, `CLI-ORDER-101`). `toException()` maps the error source to `ClientException`, `ServiceException`, or `RemoteException`.
- `GlobalExceptionHandler` converts business exceptions into `Result` responses and maps HTTP status codes according to the error source.
- `GlobalResultHandler` automatically wraps non-`Result` returns from `@RestController` methods into `Result`. Use `@RawResponse` to bypass wrapping.

### Context and Extension Points

- `UserTransmitFilter` parses the bearer token from `Authorization: Bearer ...`, resolves `BaseUserInfoDTO` through the replaceable `TokenService`, stores it in `UserContext`, and clears it after the request completes.
- File storage discovers `FileService` implementations via `ServiceLoader`; when multiple implementations are present, select one with `framework.file.upload.file-upload-type`.
- The strategy selector `AbstractStrategyChoose` and the chain context `AbstractChainContext` register strategy/handler beans after application initialization completes.

## Build and Test

JDK 21 is required. Run the following Maven commands from the repository root:

```bash
# Build and install all modules
mvn clean install

# Build one starter and its internal dependencies
mvn -pl omega-common-spring-boot-starter -am clean install

# Run all tests
mvn test

# Run a single test class or method
mvn -pl omega-common-spring-boot-starter test -Dtest=JwtUtilTest

# Format a module (Spotless also runs automatically during the compile phase)
mvn -pl omega-common-spring-boot-starter spotless:apply
```

> Some starters contain nested submodules (for example, `omega-file-spring-boot-starter` and `omega-database-spring-boot-starter`). Use `-pl <submodule-path> -am` to build one individually.

## Module Documentation

Every Maven module directory contains bilingual documentation:

- Chinese: `README.md`
- English: `README.en.md`

Use the [Module Overview](#module-overview) above to open the documentation for each module, including detailed features, configuration references, and complete usage examples.
