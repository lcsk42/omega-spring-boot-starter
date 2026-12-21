# omega-log-aop-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Spring AOP 的 Omega 日志实现，自动装配日志过滤器、业务日志切面与访问日志切面。

## 简介

`omega-log-aop-spring-boot-starter` 依赖 `omega-log-core-spring-boot-starter`，通过 AOP 切面拦截带有 `@Log` 注解的控制器方法，以及带有 Spring MVC 映射注解的控制器方法（用于访问日志）。引入后自动装配，无需额外的 `@EnableAspectJAutoProxy` 或手动注册 Bean。

自动配置类 `AopLogAutoConfiguration` 通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 注册，仅在使用 Servlet Web 应用时生效（`@ConditionalOnWebApplication(type = SERVLET)`）。

## 功能特性

- 自动注册 `LogFilter`（`FilterRegistrationBean<LogFilter>`），包装请求与响应以支持重复读取请求体和响应体，过滤器顺序为 `OrderedConstant.Filter.LOG`，匹配 `/*`，仅处理 `DispatcherType.REQUEST`。
- `LogAspect` 环绕 `@Log` 注解的方法，记录描述、模块及按 `Include` 采集的请求/响应信息；目标方法抛出异常时仍会生成日志并写入截断至 2000 字符的错误信息。
- `AccessLogAspect` 环绕标注了 `@RequestMapping`、`@GetMapping`、`@PostMapping`、`@PutMapping`、`@DeleteMapping`、`@PatchMapping` 的方法，输出访问日志的开始与结束记录。
- 默认提供 `AopLogHandler`（继承 `AbstractLogHandler`）与 `DefaultLogServiceImpl`（以 JSON 打印日志）。
- 所有自动配置 Bean 均带有 `@ConditionalOnMissingBean`，可通过自定义 Bean 替换 `LogHandler`、`LogService` 等组件。

## 环境要求

- Java 21。
- Spring Boot 3.3.x，且为 Servlet Web 应用。
- 本模块已依赖 `spring-boot-starter-aop` 与 `aspectjrt`，无需额外引入 AOP 依赖。

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-log-aop-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

版本来自 `${revision}`（当前 `1.0.0`）；已使用 `omega-bom-spring-boot-starter` 时可省略版本。

> 注意：请勿同时引入 `omega-log-interceptor-spring-boot-starter`。两个自动配置没有互斥条件，同时引入时切面与拦截器会同时生效，并共享按 `@ConditionalOnMissingBean` 回退的 `LogHandler` / `LogService`，同一次请求可能被重复记录。

## 快速开始

引入依赖后自动配置立即生效。默认只采集请求头、请求参数、响应头、响应参数；如下配置可补充描述、模块并开启访问日志：

```yaml
framework:
  log:
    includes:
      - DESCRIPTION
      - MODULE
      - REQUEST_HEADERS
      - REQUEST_PARAM
      - RESPONSE_HEADERS
      - RESPONSE_PARAM
    exclude-patterns:
      - /actuator/**
    access-log:
      enabled: true
      print-request: true
```

在控制器方法上添加 `@Log`：

```java
@RestController
@RequestMapping("/api/orders")
@Log(module = "订单管理")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @Log(value = "创建订单", includes = {Include.DESCRIPTION, Include.MODULE, Include.REQUEST_BODY})
    @PostMapping
    public Result<Long> create(@RequestBody OrderCreateRequest request) {
        return Result.ok(orderService.create(request));
    }
}
```

## 使用示例

### 业务日志

- `LogAspect` 的切点是 `@annotation(com.lcsk42.frameworks.starter.log.core.annotation.Log)`，因此业务日志要求方法上存在 `@Log`。
- 非 Web 环境、没有 `HttpServletResponse` 的调用不会记录；请求 URI 匹配 `framework.log.exclude-patterns` 时也不会记录。
- 描述优先级为 `@Log(value)` > `@Operation(summary)`；模块优先级为方法 `@Log(module)` > 类 `@Log(module)` > 类 `@Tag(name)`；`@Hidden` 或 `@Operation(hidden = true)` 会跳过记录。
- 目标方法抛出异常时，`LogAspect` 会把异常消息（最长 2000 字符）写入 `LogRecord.errorMessage` 后继续抛出原异常，日志记录流程本身的异常会被捕获并记录到应用日志。

### 访问日志

- `AccessLogAspect` 仅拦截带有 Spring MVC 请求映射注解的方法；没有 Web 请求上下文时直接放行。
- 是否真正输出访问日志由 `framework.log.access-log.enabled` 和 `LogHandler.accessLogStart` 决定；放行路由与内置文档路径不会输出访问日志。
- 访问日志上下文中的请求 ID 取自请求头 `Request-Id`，为空时生成标准 UUID。

### 采集与脱敏

- 请求体、请求参数和响应体采集依赖自动注册的 `LogFilter` 包装；multipart 请求直接透传，SSE 响应不缓存。
- `framework.log.access-log.filter-sensitive=true` 时，`sensitive-fields` 中的字段会替换为 `***`；`truncate=true` 时超长字符串会按 `threshold`、`max-length`、`long-param-suffix` 截断。

## 配置项

配置前缀为 `framework.log`，由 `AopLogAutoConfiguration` 通过 `@EnableConfigurationProperties(LogProperties.class)` 启用。

| 配置项 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `framework.log.includes` | `Set<Include>` / `REQUEST_HEADERS, REQUEST_PARAM, RESPONSE_HEADERS, RESPONSE_PARAM` | 日志采集的全局包含项。 |
| `framework.log.exclude-patterns` | `List<String>` / 空列表 | 放行路由列表；匹配的请求不被切面记录，也不被 `LogFilter` 包装。 |
| `framework.log.access-log.enabled` | `Boolean` / `false` | 是否打印访问日志。 |
| `framework.log.access-log.print-request` | `Boolean` / `false` | 是否在访问日志中打印请求参数（JSON 请求体）。 |
| `framework.log.access-log.truncate` | `Boolean` / `false` | 是否自动截断超长参数值。 |
| `framework.log.access-log.threshold` | `int` / `2000` | 触发截断的字符长度阈值。 |
| `framework.log.access-log.max-length` | `int` / `50` | 截断后保留的最大字符长度。 |
| `framework.log.access-log.long-param-suffix` | `String` / `...` | 截断后追加的后缀。 |
| `framework.log.access-log.filter-sensitive` | `Boolean` / `false` | 是否过滤敏感参数。 |
| `framework.log.access-log.sensitive-fields` | `List<String>` / 空列表 | 敏感字段名列表（精确匹配、区分大小写）。 |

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
    exclude-patterns:
      - /actuator/**
      - /internal/**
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

- **自定义日志持久化**：实现 `LogService` 并注册为 Bean，替换默认的 `DefaultLogServiceImpl`。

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

- **自定义采集处理器**：继承 `AbstractLogHandler` 并注册为 `LogHandler` Bean，替换默认的 `AopLogHandler`。
- **调整采集范围**：优先使用 `@Log(includes/excludes = ...)`；全局调整使用 `framework.log.includes`。
- **替换切面**：`logAspect`、`accessLogAspect` 等 Bean 均为 `@ConditionalOnMissingBean`，可声明同类型 Bean 进行替换。

## 相关文档

- [项目总览](../../README.md)
- [omega-log-spring-boot-starter 聚合模块](../README.md)
- [omega-log-core-spring-boot-starter 核心模块](../omega-log-core-spring-boot-starter/README.md)
- [omega-log-interceptor-spring-boot-starter 拦截器实现](../omega-log-interceptor-spring-boot-starter/README.md)
