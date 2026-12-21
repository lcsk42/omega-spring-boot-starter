# omega-log-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 日志模块聚合器：统一组织日志核心、AOP 实现与拦截器实现三个子模块。

## 简介

`omega-log-spring-boot-starter` 的打包方式为 `pom`，本身不包含 Java 源码，也不产出可直接依赖的 jar。它的作用是把日志能力拆分为职责清晰的子模块，业务项目按需选择具体子模块引入即可。

聚合器 POM 声明了 `omega-core-spring-boot-starter` 依赖，供三个子模块通过父 POM 继承；它不会把子模块作为依赖一并引入。因此不要依赖本聚合器来获得日志功能，而是直接依赖下面的具体子模块。

## 模块组成

| 子模块 | 说明 | 文档 |
| --- | --- | --- |
| `omega-log-core-spring-boot-starter` | 日志核心：`@Log` 注解、包含项枚举、配置属性、请求/响应包装器、`LogFilter`、`LogHandler` 与 `LogService` SPI、日志模型和工具类。**不包含自动配置**。 | [中文](omega-log-core-spring-boot-starter/README.md) / [English](omega-log-core-spring-boot-starter/README.en.md) |
| `omega-log-aop-spring-boot-starter` | AOP 实现：基于切面处理 `@Log` 与访问日志，并自动注册 `LogFilter`、`LogHandler`、`LogService`。 | [中文](omega-log-aop-spring-boot-starter/README.md) / [English](omega-log-aop-spring-boot-starter/README.en.md) |
| `omega-log-interceptor-spring-boot-starter` | 拦截器实现：基于 Spring MVC `HandlerInterceptor` 处理 `@Log` 与访问日志，并自动注册 `LogFilter`、`LogHandler`、`LogService`。 | [中文](omega-log-interceptor-spring-boot-starter/README.md) / [English](omega-log-interceptor-spring-boot-starter/README.en.md) |

### 如何选择

- 只需要日志模型、注解、包装器、过滤器，或打算自行集成 `LogHandler` / `LogService`：依赖 `omega-log-core-spring-boot-starter`。
- 希望通过 AOP 切面自动记录 `@Log` 业务日志和访问日志：依赖 `omega-log-aop-spring-boot-starter`（会传递引入 core）。
- 希望通过 Spring MVC 拦截器自动记录：依赖 `omega-log-interceptor-spring-boot-starter`（会传递引入 core）。
- **AOP 实现与拦截器实现请二选一，不要同时引入**。两者没有互斥条件：同时引入时切面与拦截器会同时激活，并共享按 `@ConditionalOnMissingBean` 回退的处理器与日志服务，同一次请求可能被重复记录。

## 环境要求

- Java 21（仓库根 POM 设定 `java.version=21`）。
- Spring Boot 3.3.x（本仓库基于 3.3.13 构建）。
- 使用 AOP 或拦截器实现时，需要 Servlet Web 应用环境（`@ConditionalOnWebApplication(type = SERVLET)`）。

## 引入依赖

Maven 坐标统一为 `groupId=com.lcsk42`，版本为 `${revision}`（当前 `1.0.0`）。以下以 AOP 实现为例：

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-log-aop-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如需其他实现，替换 `artifactId` 即可：

- 拦截器实现：`omega-log-interceptor-spring-boot-starter`
- 仅核心模块：`omega-log-core-spring-boot-starter`

如果项目已引入 `omega-bom-spring-boot-starter`，可以省略 `<version>`。

## 快速开始

引入 AOP 或拦截器子模块后无需手动开启自动配置，子模块会通过 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 自动装配。默认只采集请求头、请求参数、响应头、响应参数；开启访问日志并扩展采集内容可参考以下配置：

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
    access-log:
      enabled: true
      print-request: true
```

在控制器方法上添加 `@Log` 即可记录业务日志：

```java
@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @Log(value = "查询用户详情", module = "用户管理")
    @GetMapping("/{id}")
    public UserView getUser(@PathVariable Long id) {
        return userService.getUser(id);
    }
}
```

## 配置项

日志配置前缀统一为 `framework.log`，由子模块的自动配置通过 `@EnableConfigurationProperties(LogProperties.class)` 启用：

| 配置项 | 说明 |
| --- | --- |
| `framework.log.includes` | 日志包含信息集合，默认包含 `REQUEST_HEADERS`、`REQUEST_PARAM`、`RESPONSE_HEADERS`、`RESPONSE_PARAM`。 |
| `framework.log.exclude-patterns` | 放行路由列表，默认空。 |
| `framework.log.access-log.enabled` | 是否打印访问日志，默认 `false`。 |
| `framework.log.access-log.print-request` | 访问日志是否打印请求参数（解析 JSON 请求体），默认 `false`。 |
| `framework.log.access-log.truncate` | 是否截断超长参数值，默认 `false`。 |
| `framework.log.access-log.threshold` | 触发截断的字符长度阈值，默认 `2000`。 |
| `framework.log.access-log.max-length` | 截断后保留的最大字符长度，默认 `50`。 |
| `framework.log.access-log.long-param-suffix` | 截断后追加的后缀，默认 `...`。 |
| `framework.log.access-log.filter-sensitive` | 是否过滤敏感参数，默认 `false`。 |
| `framework.log.access-log.sensitive-fields` | 敏感字段名列表（精确匹配、区分大小写），默认空。 |

各配置项的完整类型、默认值与行为说明见 [omega-log-core-spring-boot-starter 文档](omega-log-core-spring-boot-starter/README.md#配置项)。

## 扩展与自定义

- 自定义日志落库、投递 MQ 等逻辑：实现 `LogService` 并注册为 Spring Bean，自动配置中的默认 `DefaultLogServiceImpl` 带有 `@ConditionalOnMissingBean`，会被你的 Bean 替换。
- 自定义日志采集行为：继承 `AbstractLogHandler` 实现 `LogHandler` 并注册为 Bean。
- 如果只依赖 `omega-log-core-spring-boot-starter`，则需要自行注册 `LogFilter`、切面/拦截器、`LogHandler` 与 `LogService`。

## 相关文档

- [项目总览](../README.md)
- [omega-log-core-spring-boot-starter 中文文档](omega-log-core-spring-boot-starter/README.md)
- [omega-log-aop-spring-boot-starter 中文文档](omega-log-aop-spring-boot-starter/README.md)
- [omega-log-interceptor-spring-boot-starter 中文文档](omega-log-interceptor-spring-boot-starter/README.md)
