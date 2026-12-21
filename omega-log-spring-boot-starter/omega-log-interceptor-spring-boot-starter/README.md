# omega-log-interceptor-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Spring MVC 拦截器的 Omega 日志实现，自动装配日志过滤器、日志拦截器与默认处理器。

## 简介

`omega-log-interceptor-spring-boot-starter` 依赖 `omega-log-core-spring-boot-starter`，通过实现 `WebMvcConfigurer` 的自动配置类 `InterceptorLogAutoConfiguration` 注册 `LogInterceptor`。与 AOP 实现不同，本模块不创建切面，而是以 Spring MVC `HandlerInterceptor` 的方式记录 `@Log` 业务日志和访问日志。

自动配置类通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 注册，仅在使用 Servlet Web 应用时生效（`@ConditionalOnWebApplication(type = SERVLET)`）。

## 功能特性

- 自动注册 `LogFilter`（`FilterRegistrationBean<LogFilter>`），包装请求与响应以支持重复读取；顺序为 `OrderedConstant.Filter.LOG`，匹配 `/*`，仅处理 `DispatcherType.REQUEST`。
- 将 `LogInterceptor` 注册到 `/**`，排除 `framework.log.exclude-patterns` 配置的路由，拦截器顺序为 `OrderedConstant.Interceptor.LOG`。
- `preHandle` 开始访问日志并（在需要记录时）启动业务日志计时；`afterCompletion` 完成访问日志与业务日志，并交给 `LogService` 处理。
- 默认提供 `InterceptorLogHandler`（继承 `AbstractLogHandler`）与 `DefaultLogServiceImpl`。
- 仅对 `HandlerMethod` 记录业务日志；静态资源等非 Controller 处理器会被跳过业务日志记录。
- 自动配置 Bean 均带有 `@ConditionalOnMissingBean`，可自定义替换 `LogHandler` 与 `LogService`。

## 环境要求

- Java 21。
- Spring Boot 3.3.x，且为 Servlet Web 应用。
- 本模块依赖 `omega-log-core-spring-boot-starter` 与 `spring-webmvc`。

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-log-interceptor-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

版本来自 `${revision}`（当前 `1.0.0`）；已使用 `omega-bom-spring-boot-starter` 时可省略版本。

> 注意：请勿同时引入 `omega-log-aop-spring-boot-starter`。两个自动配置没有互斥条件，同时引入时切面与拦截器会同时生效，并共享按 `@ConditionalOnMissingBean` 回退的 `LogHandler` / `LogService`，同一次请求可能被重复记录。

## 快速开始

引入依赖后自动配置立即生效。默认只采集请求头、请求参数、响应头、响应参数；以下配置可补充描述、模块并开启访问日志：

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
@RequestMapping("/api/products")
@Log(module = "商品管理")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @Log(value = "查询商品", includes = {Include.DESCRIPTION, Include.MODULE})
    @GetMapping("/{id}")
    public ProductView get(@PathVariable Long id) {
        return productService.get(id);
    }
}
```

## 使用示例

### 拦截器执行流程

1. `preHandle` 读取请求头 `Request-Id`（为空时生成标准 UUID），调用 `logHandler.accessLogStart(...)`，并向拦截器内的 `TransmittableThreadLocal` 写入 `LogRecord.Recorder`（仅当 `HandlerMethod` 满足记录条件时）。
2. 目标 Controller 方法执行。
3. `afterCompletion` 调用 `logHandler.accessLogFinish(...)`；若存在 `Recorder`，根据 `LogProperties.includes` 与目标方法/Bean 类型生成 `LogRecord`，再调用 `logService.handle(logRecord)`。最后清理线程上下文。
4. 记录过程发生异常时会记录应用日志并继续抛出；`exclude-patterns` 命中的路由在 MVC 注册阶段已被排除，不会进入拦截器。

### 与 AOP 实现的差异

- 拦截器模式基于 Spring MVC 的 `HandlerInterceptor`，只处理进入 `DispatcherServlet` 的处理器方法；AOP 模式基于方法切面。
- 拦截器模式在 `afterCompletion` 中未把目标异常写入 `LogRecord.errorMessage`；AOP 模式会记录异常消息（最长 2000 字符）。
- 两种模式均要求方法上存在 `@Log` 才会记录业务日志，均遵循 `@Hidden`、`@Operation(hidden = true)`、`@Log(ignore = true)` 等跳过规则。

### 访问日志

- 由 `framework.log.access-log.enabled` 控制是否输出；即使未使用 `@Log`，也可单独开启访问日志。
- 放行路由和内置文档路径（`/doc/**`、`/v2/api-docs/**`、`/v3/api-docs/**`、`/webjars/**`、`/swagger-resources/**`、`/swagger-ui.html`）不会输出访问日志。
- `access-log.print-request=true` 时打印 JSON 请求体参数；`filter-sensitive` 与 `truncate` 分别控制敏感字段替换和超长值截断。

## 配置项

配置前缀为 `framework.log`，由 `InterceptorLogAutoConfiguration` 通过 `@EnableConfigurationProperties(LogProperties.class)` 启用。

| 配置项 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `framework.log.includes` | `Set<Include>` / `REQUEST_HEADERS, REQUEST_PARAM, RESPONSE_HEADERS, RESPONSE_PARAM` | 日志采集的全局包含项。 |
| `framework.log.exclude-patterns` | `List<String>` / 空列表 | 放行路由列表；匹配的请求不进入 `LogInterceptor`，也不被 `LogFilter` 包装。 |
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

- **自定义采集处理器**：继承 `AbstractLogHandler` 并注册为 `LogHandler` Bean，替换默认的 `InterceptorLogHandler`。
- **调整采集范围**：使用方法/类级 `@Log(includes/excludes = ...)` 或修改 `framework.log.includes`。
- **排除路径**：通过 `framework.log.exclude-patterns` 配置，同时作用于拦截器注册与 `LogFilter` 包装。

## 相关文档

- [项目总览](../../README.md)
- [omega-log-spring-boot-starter 聚合模块](../README.md)
- [omega-log-core-spring-boot-starter 核心模块](../omega-log-core-spring-boot-starter/README.md)
- [omega-log-aop-spring-boot-starter AOP 实现](../omega-log-aop-spring-boot-starter/README.md)
