# omega-security-xss-spring-boot-starter

[简体中文](README.md) | English

> Servlet Filter-based XSS filtering with clean and escape modes, include/exclude route patterns, and default-on behavior.

## Overview

`omega-security-xss-spring-boot-starter` uses `XssFilter` and `XssServletRequestWrapper` to process HTML tags in request parameters, query strings, and request bodies. The auto-configuration class `XssAutoConfiguration` is loaded automatically via `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and uses `@ConditionalOnProperty(prefix = "framework.security.xss", name = "enabled", havingValue = "true", matchIfMissing = true)`, so it is **enabled by default** with no manual setup.

The module depends on `omega-web-spring-boot-starter` and targets Servlet web applications.

## Features

- Enabled by default; registers `FilterRegistrationBean<XssFilter>` mapped to `/*`, limited to `DispatcherType.REQUEST`, ordered at `OrderedConstant.Filter.XSS` (runs before the log filter).
- Supports `include-patterns` (filter only matching routes) and `exclude-patterns` (bypass routes, taking precedence).
- Two processing modes:
  - `CLEAN` (default): removes matched HTML tags.
  - `ESCAPE`: HTML-escapes matched HTML tags.
- Covers request bodies (`GET`, `POST`, `PATCH`, `PUT`), query strings, `getParameter`, and `getParameterValues`.
- Uses `XssServletRequestWrapper` so the sanitized request body can be read again via `getInputStream` / `getReader`.
- Provides the `framework.security.xss.enabled` switch; setting it to `false` disables the auto-configured filter entirely.

## Requirements

- Java 21.
- Spring Boot 3.3.x in a Servlet web application.
- Depends on `omega-web-spring-boot-starter` (uses `WebUtil.isMatch` for path matching and transitively brings web dependencies).

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-security-xss-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

The version comes from `${revision}` (currently `1.0.0`). Omit it when using `omega-bom-spring-boot-starter`.

## Quick Start

After adding the dependency, XSS filtering applies to all requests by default and needs no extra configuration. The example below switches to escape mode, limits filtering to `/api/**`, and bypasses `/api/public/**`:

```yaml
framework:
  security:
    xss:
      enabled: true
      mode: ESCAPE
      include-patterns:
        - /api/**
      exclude-patterns:
        - /api/public/**
```

Controllers receive the processed request as usual:

```java
@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    public Result<String> create(@RequestBody CommentRequest request) {
        return Result.ok(commentService.create(request.getContent()));
    }
}
```

In the default `CLEAN` mode, the body `{"content":"<script>alert(1)</script>hello"}` has its tags removed and `content` becomes `alert(1)hello`. In `ESCAPE` mode, `<b>hello</b>` becomes `&lt;b&gt;hello&lt;/b&gt;`.

## Usage

### Route matching rules

The filter decides in this order (only when `enabled=true` and the request is an `HttpServletRequest`):

1. `exclude-patterns` is non-empty and `request.getServletPath()` matches any pattern: pass through without wrapping.
2. `include-patterns` is non-empty:
   - Matches: wrap the request with `XssServletRequestWrapper` and continue the chain.
   - Does not match: pass through.
3. `include-patterns` is empty: wrap every request with `XssServletRequestWrapper`.

Paths are matched with Spring's `PathPatternParser` (`WebUtil.isMatch`), so patterns such as `/api/**` work. `exclude-patterns` takes precedence over `include-patterns`.

### Processing modes

- **`CLEAN` (default)**: removes HTML tags matched by the regex `(<[^<]*?>)|(<[\s]*?/[^<]*?>)|(<[^<]*?/[\s]*?>)`. For example, `<script>alert(1)</script>hello` becomes `alert(1)hello`; text inside tags is kept, only the tags are removed.
- **`ESCAPE`**: finds tags matching the same regex, escapes each tag with `StringEscapeUtils.escapeHtml4`, removes backslashes from the escaped result, and replaces the original tag. For example, `<b>hello</b>` becomes `&lt;b&gt;hello&lt;/b&gt;`.

### Wrapper scope

`XssServletRequestWrapper` reads and filters the request body during construction, using the request's `characterEncoding` (defaulting to `UTF-8`):

- The body is read and processed only for `GET`, `POST`, `PATCH`, and `PUT`; an empty body is returned as-is.
- `getInputStream()` and `getReader()` return the sanitized body.
- The return values of `getQueryString()`, `getParameter(name)`, and `getParameterValues(name)` are processed by `handleTag` (blank values remain blank).

### Disabling the filter

```yaml
framework:
  security:
    xss:
      enabled: false
```

When disabled, `XssAutoConfiguration` does not register the `FilterRegistrationBean`, and `XssFilter` also passes requests through when `enabled=false`.

## Configuration Reference

The prefix is `framework.security.xss`, enabled by `XssAutoConfiguration` through `@EnableConfigurationProperties(XssProperties.class)`.

| Property | Type / Default | Description |
| --- | --- | --- |
| `framework.security.xss.enabled` | `boolean` / `true` | Whether to enable XSS filtering; when `false`, no filter is registered and the filter passes through. |
| `framework.security.xss.include-patterns` | `List<String>` / empty list | Routes to filter; when non-empty, only matching paths are filtered; when empty, all paths are filtered. |
| `framework.security.xss.exclude-patterns` | `List<String>` / empty list | Routes to bypass; matching paths skip filtering and take precedence over `include-patterns`. |
| `framework.security.xss.mode` | `XssMode` / `CLEAN` | Filtering mode: `CLEAN` removes tags, `ESCAPE` escapes tags. |

```yaml
framework:
  security:
    xss:
      enabled: true
      mode: CLEAN
      include-patterns:
        - /api/**
      exclude-patterns:
        - /api/public/**
        - /actuator/**
```

## Extension and Customization

- **Reusing the wrapper**: `XssServletRequestWrapper` is public; you can instantiate `new XssServletRequestWrapper(request, xssProperties)` inside a custom filter.
- **Replacing the filter**: auto-configuration does not annotate the `xssFilter` bean with `@ConditionalOnMissingBean`. To customize filtering completely, set `framework.security.xss.enabled=false` first and then register your own `FilterRegistrationBean` to avoid double filtering.
- **Injecting configuration**: `XssProperties` is registered as a configuration properties bean and can be injected into application beans.
- **Note**: `XssServletRequestWrapper` overrides `getQueryString`, `getParameter`, `getParameterValues`, and `getReader` / `getInputStream`; parameter-map APIs that are not overridden are not sanitized.

## Related Documentation

- [Project overview](../../README.en.md)
- [omega-security-spring-boot-starter (aggregator)](../README.en.md)
- [omega-security-mask-spring-boot-starter (field masking)](../omega-security-mask-spring-boot-starter/README.en.md)
