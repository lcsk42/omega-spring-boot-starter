# omega-log-core-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 日志核心模块，提供日志注解、配置属性、日志模型、请求/响应包装器、过滤器以及 Handler/Service 扩展点。

## 简介

`omega-log-core-spring-boot-starter` 是 Omega 日志体系的契约与基础设施模块，包含：

- `@Log` 注解与 `Include` 包含项枚举；
- `LogProperties` / `AccessLogProperties` 配置属性（前缀 `framework.log`）；
- `LogRecord`、`LogRequest`、`LogResponse`、`AccessLogContext` 等日志模型；
- `LogFilter` 以及可重复读取请求/响应的 `RepeatReadRequestWrapper`、`RepeatReadResponseWrapper`；
- `LogHandler` / `AbstractLogHandler` 与 `LogService` / `DefaultLogServiceImpl` 扩展点；
- `LogUtil` 工具类与 `LogErrorCode` 错误码。

本模块**不包含自动配置**（没有 `AutoConfiguration.imports`），也不会自动注册过滤器、切面或拦截器。完整开箱即用的日志能力请依赖 [omega-log-aop-spring-boot-starter](../omega-log-aop-spring-boot-starter/README.md) 或 [omega-log-interceptor-spring-boot-starter](../omega-log-interceptor-spring-boot-starter/README.md)，它们会传递引入本模块。

## 功能特性

- 基于 `@Log` 注解生成结构化业务日志，支持从 `@Operation(summary)`、`@Tag(name)` 补齐描述与模块信息。
- 支持按 `Include` 精细控制请求头、请求体、请求参数、IP 归属地、浏览器、操作系统、响应头、响应体、响应参数等采集内容。
- 通过 `LogFilter` 包装请求与响应，使请求体与响应体可被重复读取；支持 SSE 流式响应直通与 multipart 请求透传。
- 提供 `LogHandler` 模板方法与 `LogService` 持久化 SPI，默认实现以格式化 JSON 输出到日志。
- 内置访问日志能力：输出请求开始/结束日志，支持请求参数脱敏与超长参数截断。

## 环境要求

- Java 21。
- Spring Boot 3.3.x（Jakarta Servlet 环境）。
- 依赖 `jakarta.servlet-api`、`spring-web`、`spring-cloud-openfeign-core`、`uap-java`、`commons-io`、`transmittable-thread-local` 以及 `omega-convention`、`omega-common`、`omega-json-jackson`、`omega-i18n`（均由本模块 POM 声明）。

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-log-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

版本取自仓库 `${revision}`（当前为 `1.0.0`）；如已引入 `omega-bom-spring-boot-starter` 可省略 `<version>`。

## 快速开始

大多数业务项目无需直接依赖本模块，而是引入 AOP 或拦截器子模块，由它们自动装配 `LogFilter`、`LogHandler`、`LogService` 并注册切面或拦截器。

如果只需要模型与 SPI（例如自行实现日志采集流程），可以只引入本模块，并在代码中手动创建和注册 `LogFilter`、`LogHandler` 或直接调用 `LogService`。注意：单独依赖本模块时，`framework.log.*` 配置不会被自动绑定。

## 使用示例

### `@Log` 注解

`@Log` 可标注在方法或类上，但 `AbstractLogHandler.isRecord` 要求**方法上存在 `@Log`** 才会记录；类级注解用于提供模块、包含/排除项与忽略标记（类上的 `@Hidden` 也会使日志被跳过）。优先级如下：

| 属性 | 说明 |
| --- | --- |
| `value` / `description` | 互为别名，表示日志描述。优先级：方法上的 `@Log(value/description)` > `@Operation(summary)`。 |
| `module` | 所属模块。优先级：方法上的 `@Log(module)` > 类上的 `@Log(module)` > 类上的 `@Tag(name)`。 |
| `includes` | 在全局 `framework.log.includes` 基础上追加包含项（先应用类级，再应用方法级）。 |
| `excludes` | 在全局包含项基础上移除包含项（同样是类级在前、方法级在后，因此方法级可覆盖类级）。 |
| `ignore` | 是否忽略日志记录；方法级或类级为 `true` 都不会记录。 |

另外，方法上的 `@Operation(hidden = true)`、方法或类上的 `@Hidden` 都会使日志被跳过。未显式声明描述或模块时，会写入对应的提示文案（说明应添加 `@Log` 注解）。

```java
@RestController
@RequestMapping("/api/users")
@Log(module = "用户管理")
public class UserController {

    @Log(value = "新增用户", includes = {Include.DESCRIPTION, Include.MODULE, Include.REQUEST_BODY})
    @PostMapping
    public Result<Void> create(@RequestBody UserCreateRequest request) {
        return Result.ok();
    }
}
```

### 包含项 Include

`Include` 定义日志可采集的字段，默认集合为 `REQUEST_HEADERS`、`REQUEST_PARAM`、`RESPONSE_HEADERS`、`RESPONSE_PARAM`（由 `Include.defaultIncludes()` 提供）：

| 枚举值 | 含义 |
| --- | --- |
| `ALL` | 所有项；`LogUtil.contains` 遇到 `ALL` 时对所有判断返回 `true`。 |
| `DESCRIPTION` | 日志描述。 |
| `MODULE` | 所属模块。 |
| `REQUEST_HEADERS` | 请求头。 |
| `REQUEST_BODY` | 请求体原始字符串（JSON 场景）。 |
| `REQUEST_PARAM` | 请求参数（解析 JSON 请求体得到的 Map）。 |
| `IP_ADDRESS` | IP 归属地（通过 `mica-ip2region` 的 `Ip2regionSearcher` 查询，内网 IP 返回“内网 IP”）。 |
| `BROWSER` | 浏览器信息（通过 `uap-java` 解析 User-Agent）。 |
| `OS` | 操作系统信息（通过 `uap-java` 解析 User-Agent）。 |
| `RESPONSE_HEADERS` | 响应头。 |
| `RESPONSE_BODY` | 响应体（仅非流式且为 JSON 时采集）。 |
| `RESPONSE_PARAM` | 响应参数（由 JSON 响应体解析为 Map）。 |

### 日志模型与 Handler / Service SPI

| 类型 | 关键内容 |
| --- | --- |
| `LogRecord` | `description`、`module`、`request`（`LogRequest`）、`response`（`LogResponse`）、`timeTaken`（`Duration`）、`timestamp`（`Instant`）、`errorMessage`。`toString()` 输出格式化 JSON。 |
| `LogRecord.Recorder` | 通过 `LogRecord.start()` / `LogRecord.start(Instant)` 创建，`finish(Instant, Set<Include>)` 生成 `LogRecord`。 |
| `LogRequest` | 必填 `method`、`url`（含 query）、`ip`；按包含项填充 `headers`、`body`、`param`、`address`、`browser`、`os`。构造时依赖当前 Web 请求上下文。 |
| `LogResponse` | `status`，以及按包含项填充的 `headers`、`body`、`param`。 |
| `AccessLogContext` | 访问日志上下文：`requestId`、`startTime`、`endTime`、`properties`。 |
| `LogHandler` | 采集 SPI，包含 `isRecord`、`start`、`finish`、`logDescription`、`logModule`、`getIncludes`、`accessLogStart`、`accessLogFinish`。 |
| `AbstractLogHandler` | 默认实现：判断是否记录、合并类/方法级注解、解析描述与模块、通过 SLF4J 输出访问日志。AOP/拦截器模块分别提供空子类 `AopLogHandler`、`InterceptorLogHandler`。 |
| `LogService` | 持久化 SPI，仅一个方法 `void handle(LogRecord logRecord)`。默认 `DefaultLogServiceImpl` 以 INFO 级别输出 `LogRecord` 的格式化 JSON。 |

### 过滤器与可重复读写包装器

`LogFilter` 继承 `OncePerRequestFilter`：

- 跳过无法解析的 URL 以及 Spring Boot `ServerProperties` 配置的错误路径（默认 `/error`）。
- 对命中 `framework.log.exclude-patterns` 的请求不做包装；其余请求使用 `RepeatReadRequestWrapper` 包装请求、`RepeatReadResponseWrapper` 包装响应，并在过滤器链执行结束后把缓存响应体复制回原始响应。
- `RepeatReadRequestWrapper` 会缓存非 multipart 请求体（表单请求会缓存参数内容），多次 `getInputStream()` / `getReader()` 均可读取；multipart 上传请求直接透传原始流。
- `RepeatReadResponseWrapper` 缓存普通响应内容；当 `Content-Type` 包含 `text/event-stream`（SSE）时不缓存、直接写入原始响应。

因此请求体、请求参数、响应体、响应参数的采集依赖 `LogFilter` 已包装请求与响应。

### 访问日志

访问日志由 `LogHandler.accessLogStart` / `accessLogFinish` 驱动，受 `framework.log.access-log` 配置控制：

- `access-log.enabled=false` 时不打印访问日志；即使未启用 `@Log` 业务日志，也可以单独开启访问日志。
- `framework.log.exclude-patterns` 以及内置文档路径（`/doc/**`、`/v2/api-docs/**`、`/v3/api-docs/**`、`/webjars/**`、`/swagger-resources/**`、`/swagger-ui.html`）不会输出访问日志。
- 请求 ID 优先取请求头 `Request-Id`，为空时生成标准 UUID。
- `access-log.print-request=true` 时打印从 JSON 请求体解析出的参数；`filter-sensitive=true` 会将 `sensitive-fields` 中精确匹配（区分大小写）的 Map 键替换为 `***`（支持 Map 或 List 中的多个 Map）；`truncate=true` 时字符串值超过 `threshold` 会截断为最多 `max-length` 个字符并追加 `long-param-suffix`。脱敏先于截断执行。

## 配置项

配置前缀为 `framework.log`；单独引入 core 时不会自动绑定，引用 AOP/拦截器子模块后生效。

| 配置项 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `framework.log.includes` | `Set<Include>` / `REQUEST_HEADERS, REQUEST_PARAM, RESPONSE_HEADERS, RESPONSE_PARAM` | 日志采集的全局包含项。 |
| `framework.log.exclude-patterns` | `List<String>` / 空列表 | 放行路由列表，基于 Spring `PathPattern` 匹配。 |
| `framework.log.access-log.enabled` | `Boolean` / `false` | 是否打印访问日志。 |
| `framework.log.access-log.print-request` | `Boolean` / `false` | 是否在访问日志中打印请求参数（JSON 请求体）。 |
| `framework.log.access-log.truncate` | `Boolean` / `false` | 是否自动截断超长参数值。 |
| `framework.log.access-log.threshold` | `int` / `2000` | 触发截断的字符长度阈值，仅 `truncate=true` 时生效。 |
| `framework.log.access-log.max-length` | `int` / `50` | 截断后保留的最大字符长度，仅 `truncate=true` 时生效。 |
| `framework.log.access-log.long-param-suffix` | `String` / `...` | 截断后追加的后缀，仅 `truncate=true` 时生效。 |
| `framework.log.access-log.filter-sensitive` | `Boolean` / `false` | 是否过滤敏感参数。 |
| `framework.log.access-log.sensitive-fields` | `List<String>` / 空列表 | 敏感字段名列表，精确匹配（区分大小写）。 |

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

## 扩展与自定义

- **自定义日志处理**：实现 `LogService`（如写入数据库或投递消息队列）并注册为 Spring Bean；AOP/拦截器自动配置中的默认 `DefaultLogServiceImpl` 带 `@ConditionalOnMissingBean`，会被自定义 Bean 替换。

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

- **自定义采集逻辑**：继承 `AbstractLogHandler` 并覆盖需要调整的方法（如 `getIncludes`、`logDescription`、`accessLogStart`），注册为 `LogHandler` Bean。
- **自定义注解扩展**：可在 `@Log(includes/excludes = ...)` 中按方法或类调整采集字段，无需修改全局配置。
- **错误处理**：`LogErrorCode` 定义了 `MISSING_REQUEST`、`READ_REQUEST_BODY_FAILED`、`MISSING_RESPONSE` 等服务端错误码；缺少 Web 请求上下文构造 `LogRequest` 时会抛出对应异常。模块内置 `i18n/omega/log/messages.properties` 与 `messages_zh_CN.properties`，对应消息 Key 为 `error.log.missing-request`、`error.log.read-request-body-failed`、`error.log.missing-response`，可配合 `omega-i18n-spring-boot-starter` 按请求 Locale 解析。

## 相关文档

- [项目总览](../../README.md)
- [omega-log-spring-boot-starter 聚合模块](../README.md)
- [omega-log-aop-spring-boot-starter（AOP 实现）](../omega-log-aop-spring-boot-starter/README.md)
- [omega-log-interceptor-spring-boot-starter（拦截器实现）](../omega-log-interceptor-spring-boot-starter/README.md)
