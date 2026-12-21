# omega-web-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega Web 模块，为 Servlet 版 Spring Boot 应用提供统一响应包装、全局异常处理、参数校验、用户上下文透传、Feign 扩展与 DispatcherServlet 预热等通用 Web 能力。

## 简介

`omega-web-spring-boot-starter` 面向基于 Spring MVC 的 Servlet Web 应用，基于 Java 21 与 Spring Boot 3.3.x 构建。模块通过 `WebAutoConfiguration` 与 `FeignSupportConfig` 自动装配常用 Web 组件，并传递引入 `omega-json-jackson`、`omega-api-doc`、`omega-common`、`omega-i18n`、OpenFeign、Actuator、Nacos Discovery、Hibernate Validator、LoadBalancer 与 Caffeine 等依赖。

两个自动配置类均已登记在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`，引入依赖后自动生效，无需手动添加 `@Enable*` 注解。模块内置的 `classpath:default-web.yml` 会将 `server.port` 默认设为 `0`（随机端口）并收窄 Actuator 暴露端点，实际业务项目通常需要在 `application.yml` 中覆盖这些默认值。

## 功能特性

- **统一响应包装**：`GlobalResultHandler` 自动将 `@RestController` 的非 `Result` 返回值包装为 `Result<T>`，并补充 `Request-Id`；支持在类或方法上使用 `@RawResponse` 跳过包装。
- **全局异常处理**：`GlobalExceptionHandler` 统一处理参数校验异常、`AbstractException` 业务异常与未捕获异常，按错误来源映射 HTTP 状态码，并通过 `I18nMessageResolver` 按请求 Locale 解析错误消息。
- **参数校验**：注册基于 `MessageSource` 的 `Validator`，提供 `@EnumValue`、`@JsonString` 校验注解以及 `ValidationGroup.Create` / `ValidationGroup.Update` 分组，校验消息支持国际化。
- **国际化集成**：自动注册基于 `Accept-Language` 的 `OmegaLocaleResolver` 与 `I18nLocaleFilter`，同步 `LocaleContextHolder` / `I18nContext` 并输出 `Content-Language` 响应头。
- **枚举参数转换**：`BaseEnumConverterFactory` 将请求参数中的字符串按 `BaseEnum#getValue()` 转换为对应枚举。
- **用户上下文透传**：`UserTransmitFilter` 解析 `Authorization: Bearer ...`，通过可替换的 `TokenService` 将 `BaseUserInfoDTO` 写入 `UserContext`，并在请求结束后清理。
- **Feign 支持**：自动解包下游 `Result<T>`、透传请求头（过滤逐跳头）、禁用自动重试、设置 `DispatcherServlet` 线程上下文可继承。
- **启动预热**：应用启动后由 `InitializeDispatcherServletHandler` 主动访问隐藏端点 `/initialize/dispatcher-servlet`，降低首个接口的首次响应耗时。
- **通用工具**：`ServletUtil` 提供请求体、Header、Cookie、表单判断与文件下载等辅助方法；`WebUtil` 提供 `PathPattern` 路径匹配与 `HandlerMethod` 获取。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- Spring Cloud 2023.0.x（Feign、Nacos Discovery 相关依赖由本模块传递引入）
- Maven 3.8+

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-web-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

也可以先导入 `omega-bom-spring-boot-starter`，再省略 `<version>`。本模块已传递引入 JSON、API 文档、通用工具、OpenFeign、Actuator 与 Nacos Discovery 等依赖，适合作为单体 Web 服务的基础依赖。

## 快速开始

引入依赖后自动配置立即生效。建议在 `application.yml` 中覆盖默认端口与 JWT 密钥：

```yaml
server:
  port: 8080

framework:
  web:
    # 用于解析 Authorization: Bearer <JWT>，建议使用不少于 32 字节的随机字符串
    token-secret: replace-with-a-long-random-secret
```

编写普通控制器即可，返回值会自动包装为 `Result`：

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

## 使用示例

### 统一响应与 @RawResponse

`GlobalResultHandler` 的生效规则如下：

- 仅处理类上带有 `@RestController` 的返回值；文档路径（`/doc/**`、`/v2/api-docs/**`、`/v3/api-docs/**`、`/webjars/**`、`/swagger-resources/**`、`/swagger-ui.html`）会被跳过。
- 返回值本身为 `Result` 时不再二次包装。
- 控制器类或方法上标注 `@RawResponse` 时不处理。
- 其余返回值包装为 `Result.ok(body)`，并从请求头 `Request-Id` 读取请求标识；未携带时生成 UUID。
- 返回值为 `null` 时返回成功的空 `Result`。
- 返回类型为 `String` 时，将 `Result` 序列化为 JSON 字符串并把响应 `Content-Type` 设置为 `application/json`，避免默认按 `text/plain` 输出。

### 全局异常处理

`GlobalExceptionHandler` 的处理规则：

| 异常类型 | HTTP 状态码 | 响应体 |
| --- | --- | --- |
| `MethodArgumentNotValidException` | 400 | `Result.fail(CLIENT_ERROR, message, fieldErrors)`；`message` 解析 `error.common.validation.failed`，`data` 为字段名到错误消息列表的映射 |
| `AbstractException`（`ErrorSourceEnum.CLIENT`） | 400 | `Result.fail(errorCode, localizedMessage)`，按 `messageKey` + `messageArgs` 与请求 Locale 解析消息；缺失 Key 时返回 Key |
| `AbstractException`（`ErrorSourceEnum.SERVICE`） | 500 | 同上 |
| `AbstractException`（`ErrorSourceEnum.REMOTE`） | 503 | 同上 |
| `AbstractException`（来源为空） | 500 | 同上 |
| 其它 `Throwable` | 500 | `Result.fail(error.common.internal-error 的本地化消息)`；默认不暴露内部异常消息，可通过 `framework.i18n.expose-internal-message=true` 开启 |

上述响应都会尽量携带 `requestId`：优先取请求头 `Request-Id`，缺失时生成新的 UUID。

### 国际化（i18n）

本模块传递依赖 `omega-i18n-spring-boot-starter`，并自动注册以下 Bean：

- `localeResolver`（Bean 名 `localeResolver`，类型 `OmegaLocaleResolver`）：从 `Accept-Language` 解析请求 Locale，支持 `q` 权重与默认 Locale 回退；支持通过 `request.setAttribute(OmegaLocaleResolver.LOCALE_OVERRIDE_ATTRIBUTE, locale)` 在当前请求内覆盖。
- `i18nLocaleFilter`（Order = `Ordered.HIGHEST_PRECEDENCE + 10`）：将解析结果写入 `LocaleContextHolder` 与 `I18nContext`，设置响应头 `Content-Language`，并在 `finally` 中清理。
- `GlobalExceptionHandler` 与 `Validator` 使用 `I18nMessageResolver` / `MessageSource` 解析 `ErrorCode`、`AbstractException`、校验注解与通用错误文案；所有文案来自 properties 消息包，异常对象不保存本地化字面量。

```java
// 客户端通过标准 Header 指定语言
// Accept-Language: en-US,en;q=0.9
@GetMapping("/users/{id}")
public Result<UserDTO> getUser(@PathVariable Long id) {
    return Result.ok(userService.getUser(id));
}
```

未配置语言或语言不受支持时回退到 `framework.i18n.default-locale`（默认 `zh_CN`）。完整国际化配置与消息包规范见 [omega-i18n-spring-boot-starter 文档](../omega-i18n-spring-boot-starter/README.md)。

### 参数校验

`WebAutoConfiguration` 在容器中不存在 `Validator` Bean 时会注册一个绑定 `MessageSource` 的校验器。可直接使用 Jakarta Bean Validation，并配合本模块提供的注解与分组：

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
    DISABLED(0, "禁用"),
    ACTIVE(1, "启用");

    private final Integer value;
    private final String description;
}

public class CreateUserRequest {

    @NotBlank(message = "用户名不能为空", groups = ValidationGroup.Create.class)
    private String username;

    @EnumValue(value = Status.class, message = "状态值无效")
    private Integer status;

    @JsonString(message = "扩展信息必须为有效 JSON")
    private String extra;
}
```

在控制器中使用 `@Valid` 或 `@Validated`：

```java
@PostMapping
public UserDTO create(@Validated(ValidationGroup.Create.class) @RequestBody CreateUserRequest request) {
    // ...
}
```

校验注解说明：

- `@EnumValue`：支持 `value`（枚举类，默认按 `BaseEnum#getValue()` 比较，普通枚举按 `toString()` 比较）、`enumValues`（直接枚举允许的字符串值，优先级高于 `value`）、`method`（调用枚举的无参方法获取比较值）与 `message`（默认 `{validation.enum.invalid}`，由消息源按 Locale 解析）。`null` 值视为通过；字段为数组或 `Iterable` 时会逐元素校验。
- `@JsonString`：空字符串或空白字符串视为通过，否则要求内容能被 `JacksonUtil.isJson` 解析为 JSON；`message` 默认 `{validation.json.invalid}`，支持国际化。
- `ValidationGroup`：继承 `jakarta.validation.groups.Default`，并提供 `Create`、`Update` 两个子分组。

### 用户上下文与 TokenService

`UserTransmitFilter` 以 `/*`、顺序 `100` 注册。当请求头 `Authorization` 以 `Bearer ` 开头时调用 `TokenService#handlerToken(String)`，将返回的 `BaseUserInfoDTO` 写入 `UserContext`；请求结束后在 `finally` 中调用 `UserContext.removeUser()`。

默认实现 `TokenServiceDefaultImpl` 使用 `JwtUtil.parseToken(token, secret)` 校验签名与过期时间，并从 Claim 中读取 `id`（`Long`）和 `username`；Token 无效或密钥缺失时返回 `BaseUserInfoDTO.empty()`。默认 Bean 的密钥按以下顺序查找：

1. `framework.web.token-secret`
2. `framework.gateway.token-secret`
3. 环境变量 `FRAMEWORK_GATEWAY_TOKEN_SECRET`

签发与使用示例：

```java
String secret = "replace-with-a-long-random-secret";
String jwt = JwtUtil.generateToken(
        Map.of("id", 1001L, "username", "alice"), secret);
// 客户端发送请求头：Authorization: Bearer <jwt>
String authorization = JwtUtil.TOKEN_PREFIX + jwt;

// 在 Controller / Service 中读取当前用户
Long userId = UserContext.getUserId();
BaseUserInfoDTO user = UserContext.getUser();
```

如需对接自定义认证体系，声明自己的 `TokenService` Bean 即可覆盖默认实现（例如自行解析 Token 或调用远程鉴权服务）：

```java
import com.lcsk42.frameworks.starter.convention.model.BaseUserInfoDTO;
import com.lcsk42.frameworks.starter.web.service.TokenService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class TokenConfiguration {

    @Bean
    public TokenService tokenService() {
        // 参数 token 为完整的 "Bearer <token>" 字符串
        return token -> {
            String rawToken = token.substring("Bearer ".length());
            // 校验并解析 rawToken
            return BaseUserInfoDTO.of(1001L, "alice", token);
        };
    }
}
```

### Feign 支持

`FeignSupportConfig` 已自动注册，提供以下能力：

- **响应解码**：Feign 接口方法的返回类型不是 `Result` 时，`FeignResultDecoder` 先将下游响应解码为 `Result`；成功时把 `data` 转换为接口声明的返回类型，失败时抛出携带 `BaseErrorCode.SERVICE_FEIGN_ERROR` 的 `ServiceException`。若接口方法本身声明返回 `Result`，则按原样解码。
- **请求头透传**：`RequestInterceptor` 将当前 Servlet 请求的 Header 复制到下游请求，并过滤 `Host`、`Content-Length`、`Transfer-Encoding`、`Connection`、`Keep-Alive`、`TE`、`Trailer`、`Upgrade`、`Proxy-Authenticate`、`Proxy-Authorization` 等逐跳头。
- **禁用重试**：`Retryer` 固定为 `Retryer.NEVER_RETRY`。
- **线程上下文继承**：通过 `BeanPostProcessor` 将 `DispatcherServlet` 的 `threadContextInheritable` 设为 `true`，便于 TransmittableThreadLocal 在异步线程中传递。

```java
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "order-service", path = "/api/orders")
public interface OrderClient {

    // 下游返回 Result<OrderDTO>，此处直接声明为 OrderDTO，由 FeignResultDecoder 自动解包
    @GetMapping("/{id}")
    OrderDTO getOrder(@PathVariable("id") Long id);
}
```

注意：Feign 客户端仍需在启动类上通过 `@EnableFeignClients` 启用。

## 配置项

本模块没有 `@ConfigurationProperties` 类，配置均来自内置默认 YAML 或 `WebAutoConfiguration` 直接读取的属性：

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `server.port` | `Integer` | `0` | 内置默认 YAML 设为随机端口，业务项目应覆盖为实际端口 |
| `management.endpoints.web.exposure.include` | `String` | `health,info` | 内置默认 YAML 暴露的 Actuator 端点 |
| `management.info.git.mode` | `String` | `full` | Actuator Git 信息展示模式 |
| `management.metrics.tags.application` | `String` | `${spring.application.name}` | 指标标签中的应用名 |
| `framework.web.token-secret` | `String` | 无 | 用户上下文 JWT 密钥，首选配置项 |
| `framework.gateway.token-secret` | `String` | 无 | `framework.web.token-secret` 为空时的回退密钥 |
| `FRAMEWORK_GATEWAY_TOKEN_SECRET` | 环境变量 | 无 | 前两项均为空时的回退密钥 |

国际化相关配置由 `omega-i18n-spring-boot-starter` 提供（前缀 `framework.i18n`，例如 `framework.i18n.default-locale`、`framework.i18n.supported-locales`），详见 [国际化模块文档](../omega-i18n-spring-boot-starter/README.md)。

`default-web.yml` 由 `@PropertySource` + `YamlPropertySourceFactory` 加载，`application.yml`、配置中心或命令行参数中的同名配置会覆盖这些默认值。

## 扩展与自定义

- 以下 Bean 均带有 `@ConditionalOnMissingBean`，声明同类型 Bean 即可覆盖默认实现：`GlobalExceptionHandler`、`GlobalResultHandler`、`TokenService`、`Validator`、`localeResolver`（Bean 名 `localeResolver`）。
- `WebConfiguration` 实现了 `WebMvcConfigurer`，会把根路径 `/` 转发到 `/actuator`；如业务需要自定义根路径行为或拦截器，可自行声明 `WebMvcConfigurer`。
- 模块注册了两个 `RestTemplate` Bean：`simpleRestTemplate`（基于连接/读取超时均为 5 秒的 `SimpleClientHttpRequestFactory`）和 Feign 配置中的 `restTemplate`（额外支持 `text/html`、`text/plain` 的 JSON 转换）。按类型注入时如需明确指定，可使用 `@Qualifier`。
- 如需禁用某个自动配置，可按 Spring Boot 标准方式排除对应类：`WebAutoConfiguration` 或 `FeignSupportConfig`。
- `InitializeDispatcherServletController` 使用 `@Hidden` 隐藏于接口文档，端点路径常量可通过 `WebAutoConfiguration.INITIALIZE_PATH` 获取。

## 相关文档

- [项目根 README](../README.md)
- [API 文档模块 omega-api-doc-spring-boot-starter](../omega-api-doc-spring-boot-starter/README.md)
- [通用工具模块 omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.md)
- [工程规约模块 omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
- [国际化模块 omega-i18n-spring-boot-starter](../omega-i18n-spring-boot-starter/README.md)
- [网关模块 omega-gateway-spring-boot-starter](../omega-gateway-spring-boot-starter/README.md)
