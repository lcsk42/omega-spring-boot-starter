# Omega Spring Boot Starter

[English](README.en.md) | 简体中文

> 一套面向 Spring Boot 3 的开箱即用 Starter 集合，将企业级应用常用的基础底座、Web、缓存、数据库、文件存储、Excel、日志、消息、分布式治理、安全与加解密能力封装为可独立引入的自动配置模块。

## 项目简介

Omega Spring Boot Starter 采用多模块 Maven 架构，基于 Java 21、Spring Boot 3.3.13、Spring Cloud 2023.0.6 与 Spring Cloud Alibaba 2023.0.3.2 构建。项目以 Spring Boot 自动配置为核心，约定统一的配置命名空间、统一响应与异常模型，以及可替换的扩展点，帮助业务项目快速搭建稳定、一致的工程基础设施。

项目的主要特点：

- **开箱即用**：每个 Starter 通过 `AutoConfiguration.imports` 自动装配，无需手动添加 `@Enable*` 注解。
- **默认配置友好**：模块内置合理的默认配置，业务项目可通过 `application.yml` 按需覆盖。
- **易于扩展**：核心 Bean 均使用 `@ConditionalOnMissingBean`，可通过自定义 Bean 或 SPI 替换默认实现。
- **统一工程约定**：统一使用 `framework.*` 配置前缀、`Result<T>` 响应模型、`ErrorCode` 错误码、`AbstractException` 异常体系与 `BaseEnum<T>` 枚举契约。
- **多实现架构**：缓存、数据库、文件存储、日志、安全、加解密等能力将核心契约与具体实现拆分，按需选择依赖。

## 环境要求

- JDK 21（必须）
- Maven 3.8+
- Spring Boot 3.3.x
- Spring Cloud 2023.0.x（使用 Gateway、Feign、Nacos Discovery 等模块时）
- Spring Cloud Alibaba 2023.0.x（使用 Nacos 相关功能时）

## 快速开始

### 1. 引入 BOM

推荐通过 `omega-bom-spring-boot-starter` 统一管理所有 Omega Starter 的版本：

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

### 2. 引入所需 Starter

例如在 Web 服务中引入 `omega-web-spring-boot-starter`：

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-web-spring-boot-starter</artifactId>
</dependency>
```

`omega-web-spring-boot-starter` 已传递引入 JSON、API 文档、通用工具、OpenFeign、Actuator、Nacos Discovery 等依赖，适合作为单体 Web 服务的基础依赖。

### 3. 编写 Controller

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

返回 `Result` 时响应会被原样写出；对于未标注 `@RawResponse` 的普通 `@RestController` 返回值，`GlobalResultHandler` 会自动包装为 `Result` 并补充 `requestId`。

### 4. 覆盖默认配置

各模块会通过 `classpath:default-*.yml` 加载默认配置。例如 Web 模块默认 `server.port=0`，实际项目可在 `application.yml` 中覆盖：

```yaml
server:
  port: 8080
```

各模块的配置前缀统一位于 `framework.*` 下，具体配置项请参考对应模块文档。

## 模块总览

### 基础底座

| 模块 | 说明 |
| --- | --- |
| [`omega-core-spring-boot-starter`](omega-core-spring-boot-starter/README.md) | 核心基础设施：Spring 上下文持有、`Singleton`、YAML 属性源工厂、应用初始化事件及通用常量。 |
| [`omega-convention-spring-boot-starter`](omega-convention-spring-boot-starter/README.md) | 工程规约：`Result<T>`、`ErrorCode`、业务异常体系、`BaseEnum<T>` 与分页模型。 |
| [`omega-i18n-spring-boot-starter`](omega-i18n-spring-boot-starter/README.md) | 国际化基础设施：统一 `MessageSource`、`Accept-Language` Locale 解析、错误码消息 Key 解析、上下文传播与模块化消息包。 |
| [`omega-design-pattern-spring-boot-starter`](omega-design-pattern-spring-boot-starter/README.md) | 设计模式支撑：策略选择器与责任链上下文等通用抽象。 |
| [`omega-common-spring-boot-starter`](omega-common-spring-boot-starter/README.md) | 通用工具：雪花 ID、JWT、时间/SpEL/IP/网络工具、线程池、`UserContext`、MapStruct 转换器等。 |
| [`omega-test-spring-boot-starter`](omega-test-spring-boot-starter/README.md) | 测试依赖聚合与测试辅助支持。 |

### Web 与网关

| 模块 | 说明 |
| --- | --- |
| [`omega-json-spring-boot-starter`](omega-json-spring-boot-starter/README.md) | JSON 能力聚合模块，包含 [核心契约](omega-json-spring-boot-starter/omega-json-core-spring-boot-starter/README.md) 与 [Jackson 实现](omega-json-spring-boot-starter/omega-json-jackson-spring-boot-starter/README.md)，支持 `BaseEnum`、大数字等自定义序列化。 |
| [`omega-web-spring-boot-starter`](omega-web-spring-boot-starter/README.md) | Web 通用能力：统一响应包装、全局异常处理、参数校验、用户上下文透传、Feign 支持与 DispatcherServlet 预热。 |
| [`omega-api-doc-spring-boot-starter`](omega-api-doc-spring-boot-starter/README.md) | 基于 Knife4j/springdoc 的接口文档默认配置、接口分组工具与枚举参数文档支持。 |
| [`omega-gateway-spring-boot-starter`](omega-gateway-spring-boot-starter/README.md) | Spring Cloud Gateway（WebFlux）过滤器、Token 校验、白名单与全局异常处理。 |

### 数据与存储

| 模块 | 说明 |
| --- | --- |
| [`omega-cache-spring-boot-starter`](omega-cache-spring-boot-starter/README.md) | 缓存能力聚合模块，包含 [缓存核心契约](omega-cache-spring-boot-starter/omega-cache-core-spring-boot-starter/README.md) 与 [Redisson 实现](omega-cache-spring-boot-starter/omega-cache-redisson-spring-boot-starter/README.md)，支持 TTL、分布式锁、布隆过滤器等。 |
| [`omega-database-spring-boot-starter`](omega-database-spring-boot-starter/README.md) | 数据库能力聚合模块，包含 [查询核心注解](omega-database-spring-boot-starter/omega-database-core-spring-boot-starter/README.md)、[MyBatis-Plus 实现](omega-database-spring-boot-starter/omega-database-mybatis-plus-spring-boot-starter/README.md) 与 [MyBatis-Flex 实现](omega-database-spring-boot-starter/omega-database-mybatis-flex-spring-boot-starter/README.md)。 |
| [`omega-file-spring-boot-starter`](omega-file-spring-boot-starter/README.md) | 文件存储能力聚合模块，包含 [核心 SPI](omega-file-spring-boot-starter/omega-file-core-spring-boot-starter/README.md)、[本地存储](omega-file-spring-boot-starter/omega-file-local-spring-boot-starter/README.md)、[AWS S3](omega-file-spring-boot-starter/omega-file-aws-spring-boot-starter/README.md)、[阿里云 OSS](omega-file-spring-boot-starter/omega-file-aliyun-spring-boot-starter/README.md) 与 [SFTP](omega-file-spring-boot-starter/omega-file-sftp-spring-boot-starter/README.md)。 |
| [`omega-excel-spring-boot-starter`](omega-excel-spring-boot-starter/README.md) | 基于 Fesod Sheet 的 Excel 导入导出能力，包含 [Fesod Sheet 实现](omega-excel-spring-boot-starter/omega-excel-fesod-sheet-spring-boot-starter/README.md)，支持 `@ExcelResponse`、`@RequestExcelData`、转换器与校验器。 |

### 消息与集成

| 模块 | 说明 |
| --- | --- |
| [`omega-mq-spring-boot-starter`](omega-mq-spring-boot-starter/README.md) | 消息队列能力聚合模块，包含 [RocketMQ 实现](omega-mq-spring-boot-starter/omega-mq-rocket-spring-boot-starter/README.md)，提供统一发送模板与命名工具。 |
| [`omega-message-spring-boot-starter`](omega-message-spring-boot-starter/README.md) | 消息能力聚合模块，包含 [邮件能力](omega-message-spring-boot-starter/omega-message-mail-spring-boot-starter/README.md) 与 [WebSocket 能力](omega-message-spring-boot-starter/omega-message-websocket-spring-boot-starter/README.md)。 |

### 横切能力

| 模块 | 说明 |
| --- | --- |
| [`omega-log-spring-boot-starter`](omega-log-spring-boot-starter/README.md) | 日志能力聚合模块，包含 [日志核心](omega-log-spring-boot-starter/omega-log-core-spring-boot-starter/README.md)、[AOP 日志](omega-log-spring-boot-starter/omega-log-aop-spring-boot-starter/README.md) 与 [拦截器日志](omega-log-spring-boot-starter/omega-log-interceptor-spring-boot-starter/README.md)。 |
| [`omega-idempotent-spring-boot-starter`](omega-idempotent-spring-boot-starter/README.md) | 基于 `@Idempotent` 与 Redisson 的接口/MQ 幂等控制。 |
| [`omega-rate-limiter-spring-boot-starter`](omega-rate-limiter-spring-boot-starter/README.md) | 基于 `@RateLimiter` 与 Redisson 的限流能力。 |
| [`omega-security-spring-boot-starter`](omega-security-spring-boot-starter/README.md) | 安全能力聚合模块，包含 [字段脱敏](omega-security-spring-boot-starter/omega-security-mask-spring-boot-starter/README.md)（`@JsonMask`）与 [XSS 过滤](omega-security-spring-boot-starter/omega-security-xss-spring-boot-starter/README.md)。 |
| [`omega-crypto-spring-boot-starter`](omega-crypto-spring-boot-starter/README.md) | 加解密能力聚合模块，包含 [加解密核心](omega-crypto-spring-boot-starter/omega-crypto-core-spring-boot-starter/README.md)（AES/RSA/Base64）与 [API 加解密过滤](omega-crypto-spring-boot-starter/omega-crypto-api-spring-boot-starter/README.md)（`@ApiEncrypt`）。 |

### 依赖管理

| 模块 | 说明 |
| --- | --- |
| [`omega-bom-spring-boot-starter`](omega-bom-spring-boot-starter/README.md) | 可导入的 BOM，统一管理所有 Omega Starter 依赖版本。 |
| [`omega-dependencies`](omega-dependencies/README.md) | 内部父 POM，集中管理第三方依赖版本、插件版本与插件配置。 |

## 设计约定

### 自动配置

- 每个自动配置类注册在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中。
- 模块默认配置通过 `@PropertySource` + `YamlPropertySourceFactory` 加载 `classpath:default-*.yml`，用户配置会覆盖默认值。
- 可通过 `@ConditionalOnMissingBean` 覆盖默认 Bean，通过 `@ConditionalOnProperty` 控制功能开关。
- 自动配置初始化完成后会在 `DEBUG` 日志中输出 `[Omega] - Auto Configuration '<Name>' completed initialization.`。

### 配置命名

模块配置统一使用 `framework.*` 前缀，例如：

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

完整配置项及默认值以各模块文档和源码中的 `@ConfigurationProperties` / `default-*.yml` 为准。

### 国际化（i18n）

- 统一使用 `omega-i18n-spring-boot-starter` 提供的 `OmegaMessageSource` 与 `I18nMessageResolver`，基于标准 `Accept-Language` 协商语言，默认 Locale 为 `zh_CN`，支持 `zh_CN`、`en_US`。
- 框架消息包按模块放置在 `i18n/omega/<module>/messages.properties` 与 `messages_zh_CN.properties` 中，自动发现并与应用的 `spring.messages.basename` 合并。
- `ErrorCode` 通过 `getMessageKey()` 提供消息 Key，`AbstractException` 携带 `messageKey` 与运行时参数，在 `GlobalExceptionHandler` / `GatewayExceptionHandler` 响应边界按请求 Locale 解析；日志保持技术语言。
- Web 模块注册 `OmegaLocaleResolver` 与 `I18nLocaleFilter`，响应携带 `Content-Language`；Gateway 使用 WebFlux `LocaleContextResolver`；异步场景通过 `I18nContext` 与 `I18nTaskDecorator` 传播 Locale。

### 统一模型与错误处理

- `BaseEnum<T>` 是所有业务枚举的共享契约，统一接入 Jackson、MyBatis-Plus、Spring MVC、Fesod Excel 与 API 文档转换。
- `ErrorCode` 按 `SOURCE-DOMAIN-NNN` 规则生成错误码（例如 `CLI-ORDER-101`），`toException()` 根据错误来源映射为 `ClientException`、`ServiceException` 或 `RemoteException`。
- `GlobalExceptionHandler` 将业务异常转换为 `Result`，并按错误来源映射 HTTP 状态码。
- `GlobalResultHandler` 自动将 `@RestController` 的非 `Result` 返回值包装为 `Result`；需要原始响应时使用 `@RawResponse` 跳过包装。

### 上下文与扩展点

- `UserTransmitFilter` 解析 `Authorization: Bearer ...` 中的 Token，通过可替换的 `TokenService` 将 `BaseUserInfoDTO` 写入 `UserContext`，请求结束后自动清理。
- 文件存储通过 `ServiceLoader` 发现 `FileService` 实现；存在多个实现时由 `framework.file.upload.file-upload-type` 指定。
- 策略模式 `AbstractStrategyChoose` 与责任链 `AbstractChainContext` 在应用初始化完成后自动注册容器中的策略/处理器 Bean。

## 构建与测试

项目要求使用 JDK 21 构建。Maven 多模块命令均在仓库根目录执行：

```bash
# 构建并安装全部模块
mvn clean install

# 构建指定 Starter 及其依赖的内部模块
mvn -pl omega-common-spring-boot-starter -am clean install

# 运行全部测试
mvn test

# 运行单个测试类 / 测试方法
mvn -pl omega-common-spring-boot-starter test -Dtest=JwtUtilTest

# 格式化指定模块（Spotless，compile 阶段也会自动执行）
mvn -pl omega-common-spring-boot-starter spotless:apply
```

> 说明：部分模块包含嵌套子模块（如 `omega-file-spring-boot-starter`、`omega-database-spring-boot-starter`），可使用 `-pl <子模块路径> -am` 单独构建。

## 模块文档

每个 Maven 模块目录下均提供中英文文档：

- 中文：`README.md`
- English：`README.en.md`

可从上方[模块总览](#模块总览)进入对应模块文档查看详细特性、配置项与完整使用示例。
