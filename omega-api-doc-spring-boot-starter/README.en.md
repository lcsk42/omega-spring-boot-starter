# omega-api-doc-spring-boot-starter

[简体中文](README.md) | English

> The Omega API documentation module, built on Knife4j and springdoc, providing ready-to-use OpenAPI 3 defaults, security scheme injection, API grouping helpers, and `BaseEnum` documentation enhancements.

## Overview

`omega-api-doc-spring-boot-starter` depends on `knife4j-openapi3-jakarta-spring-boot-starter` (managed at version 4.5.0 in this project), `omega-core`, and `omega-convention`, and auto-configures API documentation for Spring MVC applications.

`ApiDocAutoConfiguration` is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and uses `@AutoConfiguration(before = SpringDocConfiguration.class)` so it loads before springdoc. Adding the dependency exposes the API documentation at `/doc.html` (Knife4j UI) and `/swagger-ui.html` (springdoc UI) without manual setup. The module does not add `@EnableWebMvc` and does not override your application's Spring MVC configuration.

## Features

- Ships `springdoc` and `knife4j` defaults with Knife4j enhancement and Swagger UI enabled, and registers static resource mappings for `/doc.html`, `/webjars/**`, and `/favicon.ico`.
- Builds an `OpenAPI` metadata bean whose title includes active profiles and service name, with contact and license support.
- Supports OpenAPI security schemes through `framework.api-doc.components` (for example Bearer tokens) and injects them into both the global and per-operation `SecurityRequirement`.
- Replaces `OpenAPIService` with a custom `OpenApiHandler` that enhances tag resolution: when Javadoc is available, the first line of the controller class Javadoc becomes the automatic tag name.
- `BaseEnumParameterHandler` renders accurate enum values, type/format, and description listings for `BaseEnum` request parameters and model properties.
- `ApiDocUtil` provides `GroupedOpenApi` builders, enum value type/format resolution, `@RestController` detection, and enum description map helpers.

## Requirements

- Java 21
- Spring Boot 3.3.x (the project builds against Spring Boot 3.3.13)
- A servlet web application (automatically brought in when using `omega-web-spring-boot-starter`)
- Knife4j 4.5.0 (brought in transitively by this module)

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-api-doc-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module transitively brings in `omega-core-spring-boot-starter`, `omega-convention-spring-boot-starter`, `knife4j-openapi3-jakarta-spring-boot-starter`, `commons-collections4`, and `commons-io`. When using it standalone, make sure your application is a Spring MVC web application (it has `spring-boot-starter-web`).

## Quick Start

The auto-configuration takes effect after the dependency is added. Configure document metadata and security schemes in `application.yml`:

```yaml
framework:
  api-doc:
    name: Omega Demo
    version: 1.0.0
    description: Omega demo service API documentation
    contact:
      name: Omega Team
      email: team@example.com
    license:
      name: MIT
    components:
      security-schemes:
        bearerAuth:
          type: HTTP
          scheme: bearer
          bearer-format: JWT
```

After startup, visit:

- Knife4j UI: `/doc.html`
- springdoc Swagger UI: `/swagger-ui.html`
- OpenAPI JSON: `/v3/api-docs`

## Usage

### Document Metadata and Security Requirements

The `openApi` bean (annotated with `@ConditionalOnMissingBean`) builds `OpenAPI.info` as follows:

- The title is concatenated from: the active profile list (for example `[dev,prod]`, only when profiles are active), a space, `framework.api-doc.name` (when non-blank), a space, and the fixed text `API 文档`. For example, with active profile `dev` and `name=Omega`, the title is `[dev] Omega API 文档`.
- `version` and `description` are written directly to `Info`.
- When configured, `contact` / `license` populate `Contact` (`name`, `email`, `url`) and `License` (`name`, `url`).
- When `components.security-schemes` is non-empty, every scheme name is added to the global `OpenAPI.security`; `GlobalOpenApiCustomizer` also appends the same `SecurityRequirement` to every operation in the document so all endpoints display authentication requirements by default.

### API Grouping

Declare springdoc `GroupedOpenApi` beans with `ApiDocUtil.buildGroupedOpenApi`:

```java
import com.lcsk42.frameworks.starter.apidoc.util.ApiDocUtil;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApiDocGroupConfiguration {

    @Bean
    public GroupedOpenApi userApi() {
        return ApiDocUtil.buildGroupedOpenApi("user", "User API", "/api/users/**");
    }

    @Bean
    public GroupedOpenApi adminApi() {
        // Uses the group name as the display name
        return ApiDocUtil.buildGroupedOpenApi("admin", "/api/admin/**");
    }
}
```

Other `ApiDocUtil` helpers:

| Method | Description |
| --- | --- |
| `buildGroupedOpenApi(String group, String... pathsToMatch)` | Builds a `GroupedOpenApi` using `group` as both group name and display name |
| `buildGroupedOpenApi(String group, String displayName, String... pathsToMatch)` | Builds a `GroupedOpenApi` with explicit group name, display name, and path patterns |
| `getEnumValueTypeAsString(Class<?> enumClass)` | Resolves the OpenAPI type from the `BaseEnum<T>` type argument: `Integer` → `integer`, `Long` → `long`, `Double` → `number`, otherwise `string` |
| `resolveFormat(String enumValueType)` | Maps type to format: `integer` → `int32`, `long` → `int64`, `number` → `double`, otherwise returns the input unchanged |
| `hasRestControllerAnnotation(Class<?> clazz)` | Checks whether the class or its superclasses carry `@RestController` |
| `getDescMap(Class<?> enumClass)` | Returns an ordered `value` to `description` map in enum declaration order |

### BaseEnum Documentation Enhancements

Enums implementing `BaseEnum` are enhanced automatically by `BaseEnumParameterHandler` (which implements both `ParameterCustomizer` and `PropertyCustomizer`):

```java
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;

public enum OrderStatus implements BaseEnum<Integer> {
    CREATED(0, "Created"),
    PAID(1, "Paid");

    private final Integer value;
    private final String description;

    OrderStatus(Integer value, String description) {
        this.value = value;
        this.description = description;
    }

    @Override
    public Integer getValue() {
        return value;
    }

    @Override
    public String getDescription() {
        return description;
    }
}
```

When the enum is used as a query parameter or a request/response model field, the generated documentation shows:

- `enum` contains `getValue().toString()` for each constant, for example `["0", "1"]`.
- `type` and `format` are derived from the `BaseEnum<T>` value type (for example `integer` / `int32`).
- A red HTML span (`<span style='color:red'>...`) is appended to the description showing the value-to-description mapping; if a parameter description already contains `color:red`, the customization is skipped.
- Collection model properties such as `List<Enum>` are also supported by resolving their element type.

### Customizing OpenAPI

For full control, declare your own `OpenAPI` bean or `GlobalOpenApiCustomizer` bean; the default beans from auto-configuration are skipped due to `@ConditionalOnMissingBean`. You can also override `springdoc.*` and `knife4j.*` properties directly:

```yaml
springdoc:
  swagger-ui:
    enabled: false
  api-docs:
    enabled: true
```

## Configuration Reference

### framework.api-doc

`ApiDocProperties` binds the prefix `framework.api-doc`:

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.api-doc.components` | `io.swagger.v3.oas.models.Components` | none | OpenAPI components; when `security-schemes` is configured, security requirements are added globally and to every operation |
| `framework.api-doc.name` | `String` | none | Service name appended to the document title |
| `framework.api-doc.description` | `String` | none | Document description |
| `framework.api-doc.version` | `String` | none | Document version |
| `framework.api-doc.contact.name` | `String` | none | Contact name |
| `framework.api-doc.contact.email` | `String` | none | Contact email |
| `framework.api-doc.contact.url` | `String` | none | Contact URL |
| `framework.api-doc.license.name` | `String` | none | License name |
| `framework.api-doc.license.url` | `String` | none | License URL |
| `framework.api-doc.id` | `String` | none | Reserved; not currently read by auto-configuration |
| `framework.api-doc.url` | `String` | none | Reserved; not currently read by auto-configuration |
| `framework.api-doc.base-package` | `String` | none | Reserved; not currently read by auto-configuration |
| `framework.api-doc.production` | `boolean` | `false` | Reserved; not currently read by auto-configuration |

### Bundled Default YAML (Overridable)

`default-api-doc.yml` provides these springdoc and Knife4j defaults:

| Property | Default | Description |
| --- | --- | --- |
| `springdoc.swagger-ui.enabled` | `true` | Enables Swagger UI |
| `springdoc.swagger-ui.path` | `/swagger-ui.html` | Swagger UI path |
| `springdoc.swagger-ui.tags-sorter` | `alpha` | Sort tags alphabetically |
| `springdoc.swagger-ui.operations-sorter` | `alpha` | Sort operations alphabetically |
| `springdoc.swagger-ui.show-extensions` | `true` | Show extensions |
| `springdoc.api-docs.enabled` | `${springdoc.swagger-ui.enabled}` | Follows the Swagger UI toggle by default |
| `springdoc.api-docs.path` | `/v3/api-docs` | OpenAPI description path |
| `knife4j.enable` | `true` | Enables Knife4j enhancements |

## Extension and Customization

- Override `OpenAPI`: declare a custom `OpenAPI` bean to replace the auto-built metadata; note that `GlobalOpenApiCustomizer` still appends security requirements based on `framework.api-doc.components.security-schemes`.
- Override `GlobalOpenApiCustomizer`: declare a bean of the same type to replace the default global security injection logic.
- Replace the document builder: `ApiDocAutoConfiguration` registers a custom `OpenApiHandler` as the `OpenAPIService` bean; for a different tag/operation generation strategy, exclude this auto-configuration and register a custom `OpenAPIService`, or adjust behavior with springdoc customizers.
- Static resources: the auto-configuration registers `/favicon.ico`, `/doc.html`, and `/webjars/**` through a `WebMvcConfigurer`, with a 5-hour public cache on `/webjars/**`; adjust or exclude this auto-configuration if it conflicts with your setup.
- Enum handling: `BaseEnumParameterHandler` is exposed as a bean and picked up by springdoc as both a parameter and property customizer; no extra registration is needed.

## Related Documentation

- [Project root README](../README.en.md)
- [Web module omega-web-spring-boot-starter](../omega-web-spring-boot-starter/README.en.md)
- [Conventions module omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
- [JSON module omega-json-spring-boot-starter](../omega-json-spring-boot-starter/README.en.md)
