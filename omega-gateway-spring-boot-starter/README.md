# omega-gateway-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega Gateway 模块，为基于 Spring Cloud Gateway（WebFlux）的响应式网关提供 Request-Id 注入、JWT Token 校验、白名单放行与统一 JSON 异常处理。

## 简介

`omega-gateway-spring-boot-starter` 面向 Spring Cloud Gateway 响应式网关应用，基于 Java 21、Spring Boot 3.3.x、Spring Cloud 2023.0.x 与 Spring Cloud Alibaba 构建。模块通过 `GatewayAutoConfiguration` 自动注册 `RequestIdFilter`、`TokenValidateGlobalFilter`、`GatewayExceptionHandler` 以及辅助端点 `DevToolsController`，并传递引入 Gateway、LoadBalancer、Nacos Discovery、Actuator、Caffeine、Knife4j Gateway、`omega-core`、`omega-common`、`omega-i18n` 与 `omega-json-jackson`。

自动配置类登记在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中，并以 `@AutoConfigureBefore({WebFluxAutoConfiguration.class, ErrorWebFluxAutoConfiguration.class})` 优先于 Spring Boot 默认的 WebFlux 配置与错误处理配置。引入依赖后自动生效，无需手动开启。注意本模块基于 WebFlux，应与 Servlet Web 模块（如 `omega-web-spring-boot-starter`）分别用于不同应用。

## 功能特性

- **Request-Id 过滤器**：`RequestIdFilter`（`@Order(0)`）为缺少 `Request-Id` 请求头的请求生成 UUID 并写回请求头，供下游服务与异常响应使用。
- **Token 校验过滤器**：`TokenValidateGlobalFilter`（最高优先级）基于 `JwtUtil.parseToken` 校验 `Authorization: Bearer <JWT>`，支持全局开关与按方法/路径配置的白名单，并内置放行文档路径。
- **统一异常处理**：`GatewayExceptionHandler` 将 `NotFoundException`、`ResponseStatusException` 与未知异常转换为统一 `Result` JSON 响应，状态码分别为 404、原异常状态码与 500，并按请求 `Accept-Language` 返回本地化消息。
- **国际化支持**：自动注册 `OmegaLocaleContextResolver`（`LocaleContextResolver`），Token 校验失败与异常响应均通过 `I18nMessageResolver` 解析多语言消息，并返回 `Content-Language` 响应头。
- **默认网关配置**：内置 `default-gateway.yml`，包含默认端口 `18080`、根路径 `/` 重定向到 `/doc.html`、开启服务发现路由定位器、缓存默认配置与 Actuator 基础配置。
- **开发工具兼容**：`DevToolsController` 响应 Chrome DevTools 对 `/.well-known/appspecific/com.chrome.devtools.json` 的探测请求，返回 `{}`。
- **内置图标**：`static/` 下内置葡萄汽水配色的透明简笔小猫 `favicon.svg`、`favicon.ico`（16/32/48/64 多尺寸）以及 PNG 变体 `favicon-16x16` 至 `favicon-512x512`（16/32/48/64/96/128/144/180/192/256/512），并提供 `apple-touch-icon.png`（180×180）、`android-chrome-192x192.png` 与 `android-chrome-512x512.png` 标准别名；`/favicon.ico` 已在内置放行列表中，浏览器默认请求由 Spring Boot WebFlux 静态资源处理自动返回，应用可通过自身 `static/` 资源覆盖。
- **文档聚合依赖**：引入 `knife4j-gateway-spring-boot-starter`，便于按需启用网关层 API 文档聚合。
- **工具类**：`ServerUtil` 提供读取 requestId 与写出 JSON `Result` 响应的辅助方法。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- Spring Cloud 2023.0.x（Gateway、LoadBalancer）
- Spring Cloud Alibaba 2023.0.x（使用 Nacos Discovery 时）
- Maven 3.8+

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-gateway-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

本模块基于 `spring-cloud-starter-gateway`（WebFlux），不要与 `spring-boot-starter-web` / `omega-web-spring-boot-starter` 引入到同一个网关应用中。

## 快速开始

引入依赖后自动配置生效。以下示例覆盖默认端口、关闭默认根路径重定向路由，并配置业务路由、白名单与 Token 密钥：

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
    # 必须配置；网关仅从 framework.gateway.token-secret 读取密钥
    token-secret: replace-with-a-long-random-secret
    allow-list:
      - method: GET
        path: /public/**
      - path: /actuator/health
```

> 提示：`default-gateway.yml` 默认把 `/` 重定向到 `/doc.html`，并开启服务发现路由定位器。如果不需要，可在 `application.yml` 中覆盖 `spring.cloud.gateway.routes` 或关闭 `spring.cloud.gateway.discovery.locator.enabled`。

## 使用示例

### Token 校验与白名单

`TokenValidateGlobalFilter` 的执行顺序如下：

1. 若 `framework.gateway.validate-token` 为 `false`，直接放行所有请求。
2. 若请求路径命中内置文档放行列表，直接放行。内置列表包括 `/`、`/doc.html`、`/favicon.ico`、`/swagger-ui.html`、`/swagger-ui/**`、`/v3/api-docs/**`、`/webjars/**` 以及带一级前缀的 `/*/doc/**`、`/*/v2/api-docs/**`、`/*/v3/api-docs/**`、`/*/webjars/**`、`/*/swagger-resources/**`、`/*/swagger-ui.html`。
3. 若请求命中 `framework.gateway.allow-list` 中的一项，则放行。
   - `method` 为空时匹配任意 HTTP 方法，否则忽略大小写比较方法名。
   - `path` 使用 Spring `PathPattern` 语法匹配，即 `/info`、`/info/`、`/info/**` 等。
4. 读取请求头 `Authorization`，要求其以 `Bearer ` 开头且可通过 `JwtUtil.parseToken(token, tokenSecret)` 校验（签名正确、未过期、密钥非空）。校验通过则放行。
5. 校验失败或缺失 Token 时返回 HTTP 401，响应体为 JSON `Result`：`code` 为 `HttpStatus.UNAUTHORIZED.toString()`（即 `401 UNAUTHORIZED`），`message` 由 `error.gateway.unauthorized` 按请求 Locale 解析（默认回退 `Unauthorized`），`requestId` 取自请求头或重新生成，并设置 `Content-Language`。

说明：

- 网关只负责校验 Token，不会解析用户信息或写入上下文；下游 Servlet 服务可配合 `omega-web-spring-boot-starter` 的 `UserTransmitFilter` 与 `TokenService` 读取 `UserContext`。
- 网关仅读取 `framework.gateway.token-secret`，不会读取 `framework.web.token-secret` 或环境变量。若同时使用 Web 模块，请确保两端密钥一致（例如网关配置 `framework.gateway.token-secret`，下游服务配置相同的 `framework.web.token-secret` 或 `framework.gateway.token-secret`）。
- `DevToolsController` 提供的 `/.well-known/appspecific/com.chrome.devtools.json` 不在内置放行列表中；开启 Token 校验时如需浏览器直接访问，请将其加入 `allow-list` 或关闭校验。
- 白名单未配置或为空时，仅内置文档路径无需 Token。

签发 Token 的示例（通常由认证服务完成）：

```java
String secret = "replace-with-a-long-random-secret";
String jwt = JwtUtil.generateToken(
        Map.of("id", 1001L, "username", "alice"), secret);
// 客户端发送：Authorization: Bearer <jwt>
```

### 请求标识（Request-Id）

`RequestIdFilter` 会在请求头不存在或为空时生成 UUID 并添加到请求头 `Request-Id`（仅修改请求头，不会在响应头中回写）。该请求头会随路由转发到下游服务，并在网关自身的错误响应中作为 `requestId` 返回。复用到的常量来自 `HttpHeaderConstant.REQUEST_ID`。

### 异常处理

`GatewayExceptionHandler` 实现了 `ErrorWebExceptionHandler`，顺序为 `@Order(-1)`，且自动配置类在 `ErrorWebFluxAutoConfiguration` 之前加载。处理规则：

| 异常类型 | HTTP 状态码 | 响应消息（`Result.message`） |
| --- | --- | --- |
| `NotFoundException` | 404 | 解析 `error.gateway.not-found`，默认回退 `Not Found` |
| `ResponseStatusException` | 异常自带状态码 | 保留非空异常 `reason`；为空时按状态码解析对应 `error.gateway.*` Key（400/401/403/404/405/429/500/503 等） |
| 其它 `Throwable` | 500 | 解析 `error.gateway.internal-error`，默认回退 `Internal Server Error`，不暴露内部异常消息 |

响应 `Content-Type` 固定为 `application/json`，写入 `Content-Language` 响应头，响应体通过 `ServerUtil.write` 写出为 `Result.fail(statusCode.toString(), message).withRequestId(requestId)`；`requestId` 优先取请求头 `Request-Id`，缺失时生成新的 UUID。

### 国际化（i18n）

本模块传递依赖 `omega-i18n-spring-boot-starter`：

- 自动注册 `LocaleContextResolver` Bean `omegaLocaleContextResolver`（类型 `OmegaLocaleContextResolver`），基于 `Accept-Language` 解析 Locale 并支持在 `ServerWebExchange` 属性中覆盖。
- `GatewayExceptionHandler` 与 `TokenValidateGlobalFilter` 从 `ServerWebExchange` / `LocaleContextResolver` 获取 Locale，通过 `I18nMessageResolver` 解析 `error.gateway.*` 消息，不依赖 ThreadLocal。
- WebFlux 响应同样设置 `Content-Language`，默认 Locale 与支持语言由 `framework.i18n.*` 配置控制，详见 [国际化模块文档](../omega-i18n-spring-boot-starter/README.md)。
- 网关转发时保持 `Accept-Language` 请求头透传，下游服务可按相同语言返回响应。

### 默认 YAML 行为

`default-gateway.yml` 提供以下开箱默认值（均可被业务配置覆盖）：

- `server.port: 18080`
- `spring.cache.type: caffeine`、`spring.cache.spec: maximumSize=500, expireAfterWrite=30s`（原样来自默认文件；如需由 Spring Boot 绑定 Caffeine 规格，可按标准键 `spring.cache.caffeine.spec` 覆盖）
- `spring.cloud.gateway.discovery.locator.enabled: true` 与 `lower-case-service-id: true`
- 默认路由 `root-to-doc`：`Path=/` 的请求以 302 重定向到 `/doc.html`，路由 `order: -1`，`uri` 指向 `http://127.0.0.1:${server.port}`
- Actuator 暴露 `health,info`，`management.info.git.mode: full`，指标标签 `application: ${spring.application.name}`

## 配置项

`GatewayConfiguration` 绑定前缀 `framework.gateway`：

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.gateway.validate-token` | `Boolean` | `true` | 是否开启 Token 校验；设为 `false` 后所有请求直接放行 |
| `framework.gateway.token-secret` | `String` | 无 | JWT 校验密钥；开启校验时必须配置有效密钥 |
| `framework.gateway.allow-list` | `List<HttpEndpoint>` | 无（空） | 免校验白名单 |
| `framework.gateway.allow-list[].method` | `String` | 无 | 匹配的 HTTP 方法；为空时匹配任意方法，比较时忽略大小写 |
| `framework.gateway.allow-list[].path` | `String` | 无 | 匹配的路径，使用 `PathPattern` 语法，如 `/info`、`/info/**` |

内置默认 YAML 中还包含以下常用键（来自 `default-gateway.yml`）：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `server.port` | `18080` | 网关默认端口 |
| `spring.cache.type` | `caffeine` | 缓存类型 |
| `spring.cache.spec` | `maximumSize=500, expireAfterWrite=30s` | 默认 YAML 中声明的缓存规格键（见上方说明） |
| `spring.cloud.gateway.discovery.locator.enabled` | `true` | 开启基于服务发现的路由定位器 |
| `spring.cloud.gateway.discovery.locator.lower-case-service-id` | `true` | 路由中的服务 ID 转为小写 |
| `spring.cloud.gateway.routes` | `root-to-doc`（`/` → 302 `/doc.html`） | 默认根路径重定向路由 |
| `management.endpoints.web.exposure.include` | `health,info` | Actuator 暴露端点 |
| `management.info.git.mode` | `full` | Actuator Git 信息模式 |
| `management.metrics.tags.application` | `${spring.application.name}` | 指标应用标签 |

## 扩展与自定义

- `RequestIdFilter`、`TokenValidateGlobalFilter`、`GatewayExceptionHandler` 的自动配置 Bean 均带有 `@ConditionalOnMissingBean`，声明同类型 Bean 即可替换默认实现。
- 自定义 Token 校验逻辑时，可声明自己的 `GlobalFilter` Bean，并注入 `GatewayConfiguration` 读取白名单与密钥；或直接替换 `TokenValidateGlobalFilter` Bean。
- 可通过覆盖 `spring.cloud.gateway.routes` 定义业务路由；服务发现路由定位器与 Nacos Discovery 配置遵循 Spring Cloud Gateway / Nacos 原生配置方式。
- Knife4j Gateway 聚合：模块引入了 `knife4j-gateway-spring-boot-starter`，其聚合开关默认关闭且本模块默认 YAML 未设置 `knife4j.gateway.*`，需要时按 Knife4j Gateway 配置项自行开启。
- 如需调整错误响应格式，可替换 `GatewayExceptionHandler` 或直接复用 `ServerUtil.write` 输出统一的 `Result` 结构。
- 如需自定义 Locale 解析逻辑，声明自定义 `LocaleContextResolver` Bean 即可覆盖默认的 `omegaLocaleContextResolver`。

## 相关文档

- [项目根 README](../README.md)
- [Web 模块 omega-web-spring-boot-starter](../omega-web-spring-boot-starter/README.md)
- [API 文档模块 omega-api-doc-spring-boot-starter](../omega-api-doc-spring-boot-starter/README.md)
- [通用工具模块 omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.md)
- [国际化模块 omega-i18n-spring-boot-starter](../omega-i18n-spring-boot-starter/README.md)
