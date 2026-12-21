# omega-security-xss-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Servlet Filter 的 XSS 过滤组件，支持清理与转义两种模式以及包含/排除路由配置，默认启用。

## 简介

`omega-security-xss-spring-boot-starter` 通过 `XssFilter` 与 `XssServletRequestWrapper` 对请求参数、查询字符串以及请求体中的 HTML 标签进行处理。自动配置类 `XssAutoConfiguration` 通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 自动加载，并使用 `@ConditionalOnProperty(prefix = "framework.security.xss", name = "enabled", havingValue = "true", matchIfMissing = true)`，因此**默认开启**，无需手动启用。

模块依赖 `omega-web-spring-boot-starter`，适用于 Servlet Web 应用。

## 功能特性

- 默认启用 XSS 过滤，注册 `FilterRegistrationBean<XssFilter>`，匹配 `/*`，仅处理 `DispatcherType.REQUEST`，顺序为 `OrderedConstant.Filter.XSS`（先于日志过滤器执行）。
- 支持 `include-patterns`（仅过滤匹配路由）与 `exclude-patterns`（放行路由，优先级更高）。
- 支持两种处理模式：
  - `CLEAN`（默认）：移除匹配到的 HTML 标签。
  - `ESCAPE`：将匹配到的 HTML 标签进行 HTML 转义。
- 处理范围包括请求体（`GET`、`POST`、`PATCH`、`PUT`）、查询字符串、`getParameter` 与 `getParameterValues`。
- 通过 `XssServletRequestWrapper` 使过滤后的请求体可被再次读取（`getInputStream` / `getReader`）。
- 提供 `framework.security.xss.enabled` 开关，设为 `false` 即可完全关闭自动配置的过滤器。

## 环境要求

- Java 21。
- Spring Boot 3.3.x，且为 Servlet Web 应用。
- 本模块依赖 `omega-web-spring-boot-starter`（其中使用 `WebUtil.isMatch` 进行路径匹配，并传递引入 Web 相关依赖）。

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-security-xss-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

版本来自 `${revision}`（当前 `1.0.0`）；已使用 `omega-bom-spring-boot-starter` 时可省略版本。

## 快速开始

引入依赖后 XSS 过滤默认对所有请求生效，无需额外配置。以下示例调整为转义模式并限制只处理 `/api/**`，同时放行 `/api/public/**`：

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

Controller 正常接收处理后的请求即可：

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

在默认 `CLEAN` 模式下，请求体 `{"content":"<script>alert(1)</script>hello"}` 中的标签会被移除，`content` 变为 `alert(1)hello`；在 `ESCAPE` 模式下，`<b>hello</b>` 会变为 `&lt;b&gt;hello&lt;/b&gt;`。

## 使用示例

### 路由匹配规则

过滤器按以下顺序判断（仅当 `enabled=true` 且请求为 `HttpServletRequest` 时）：

1. `exclude-patterns` 非空且 `request.getServletPath()` 匹配其中任意模式：直接放行，不包装请求。
2. `include-patterns` 非空：
   - 匹配：使用 `XssServletRequestWrapper` 包装请求后继续过滤链；
   - 不匹配：直接放行。
3. `include-patterns` 为空：默认对所有请求使用 `XssServletRequestWrapper` 包装。

路径使用 Spring `PathPatternParser` 匹配（`WebUtil.isMatch`），`/api/**` 等模式均可用。`exclude-patterns` 优先于 `include-patterns`。

### 处理模式

- **`CLEAN`（默认）**：通过正则 `(<[^<]*?>)|(<[\s]*?/[^<]*?>)|(<[^<]*?/[\s]*?>)` 匹配 HTML 标签并从内容中移除。例如 `<script>alert(1)</script>hello` → `alert(1)hello`；标签内的文本不会被删除，仅移除标签本身。
- **`ESCAPE`**：查找上述正则匹配的标签，对每个标签调用 `StringEscapeUtils.escapeHtml4` 转义并移除转义结果中的反斜杠，再替换回原内容。例如 `<b>hello</b>` → `&lt;b&gt;hello&lt;/b&gt;`。

### 包装器处理范围

`XssServletRequestWrapper` 在构造时读取请求体并过滤，字符集取请求的 `characterEncoding`（为空时使用 `UTF-8`）：

- 仅对 `GET`、`POST`、`PATCH`、`PUT` 方法读取并处理请求体；请求体为空时直接返回。
- `getInputStream()` 与 `getReader()` 返回过滤后的请求体内容。
- `getQueryString()`、`getParameter(name)`、`getParameterValues(name)` 的返回值均经过 `handleTag` 处理（空值保持为空）。

### 关闭过滤

```yaml
framework:
  security:
    xss:
      enabled: false
```

设置后 `XssAutoConfiguration` 因条件不满足不会注册 `FilterRegistrationBean`，`XssFilter` 内部也会在 `enabled=false` 时直接放行。

## 配置项

配置前缀为 `framework.security.xss`，由 `XssAutoConfiguration` 通过 `@EnableConfigurationProperties(XssProperties.class)` 启用。

| 配置项 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `framework.security.xss.enabled` | `boolean` / `true` | 是否启用 XSS 过滤；`false` 时不注册过滤器且过滤器直接放行。 |
| `framework.security.xss.include-patterns` | `List<String>` / 空列表 | 拦截路由；非空时仅匹配的路径执行过滤，为空时默认过滤所有路径。 |
| `framework.security.xss.exclude-patterns` | `List<String>` / 空列表 | 放行路由；命中时跳过过滤，优先级高于 `include-patterns`。 |
| `framework.security.xss.mode` | `XssMode` / `CLEAN` | 过滤模式：`CLEAN` 清理标签，`ESCAPE` 转义标签。 |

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

## 扩展与自定义

- **复用包装器**：`XssServletRequestWrapper` 是公开类，可在自定义过滤器中手动 `new XssServletRequestWrapper(request, xssProperties)`。
- **替换过滤器**：自动配置未对 `xssFilter` Bean 添加 `@ConditionalOnMissingBean`，如需完全自定义过滤逻辑，请先设置 `framework.security.xss.enabled=false`，再注册自己的 `FilterRegistrationBean`，避免重复过滤。
- **注入配置**：`XssProperties` 已注册为配置属性 Bean，可在业务 Bean 中注入读取当前配置。
- **注意**：`XssServletRequestWrapper` 仅重写了 `getQueryString`、`getParameter`、`getParameterValues` 以及 `getReader` / `getInputStream`，未覆盖的参数 Map 相关 API 不会经过过滤处理。

## 相关文档

- [项目总览](../../README.md)
- [omega-security-spring-boot-starter 聚合模块](../README.md)
- [omega-security-mask-spring-boot-starter 字段脱敏](../omega-security-mask-spring-boot-starter/README.md)
