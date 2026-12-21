# omega-i18n-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 国际化（i18n）基础设施：基于 Spring `MessageSource` 提供统一消息源、Locale 解析与上下文传播、错误码消息 Key 解析及模块化消息包管理。

## 简介

`omega-i18n-spring-boot-starter` 是整个 Omega Starter 体系的国际化基础模块，遵循 Spring Boot 与 HTTP 标准，提供以下核心能力：

- 统一装配 Spring `MessageSource`，自动合并**应用消息包**与**框架模块消息包**。
- 默认基于 `Accept-Language` 解析请求 Locale，支持 `q` 权重、语言回退与默认 Locale。
- 提供 `I18nMessageResolver`、`I18nUtil`、`I18nContext`、`I18nTaskDecorator`，覆盖 Web、WebFlux、异步线程与 MQ 等场景。
- 配合 `omega-convention` 的 `ErrorCode.getMessageKey()`、`I18nMessage` 与 `AbstractException`，让业务异常在响应边界按请求语言解析。
- 通过 `i18n/omega/<module>/messages*.properties` 规范实现模块自治的消息资源管理，避免不同 Starter 之间的类路径冲突。

## 功能特性

- **标准消息源**：基于 `ResourceBundleMessageSource` 实现 `OmegaMessageSource`，支持 UTF-8、`MessageFormat` 参数、缓存与标准 `spring.messages.*` 配置。
- **框架消息包自动发现**：自动扫描 `classpath*:i18n/omega/*/messages.properties`，也可通过 `framework.i18n.basenames` 显式追加。
- **应用消息优先**：`spring.messages.basename` 中的业务消息包排在框架消息包之前，允许业务项目覆盖框架默认文案。
- **Locale 回退链**：请求 Locale -> 框架默认 Locale -> 基准 `messages.properties` -> 调用方 `defaultMessage` / Key，缺失 Key 不会抛出 500。异常文案只来自 properties，不在枚举或异常中保留字面量消息。
- **上下文传播**：`I18nContext` 基于 `TransmittableThreadLocal` 传递 Locale，`I18nTaskDecorator` 可用于异步线程池。
- **可覆盖与可关闭**：支持业务自定义 `MessageSource`、`I18nMessageResolver`，并可通过 `framework.i18n.enabled=false` 关闭自动配置。
- **默认安全策略**：未预期异常默认不直接向客户端暴露内部异常消息。

## 环境要求

- Java 21
- Spring Boot 3.3.x
- Maven 3.8+

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-i18n-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如已导入 `omega-bom-spring-boot-starter`，可省略 `<version>`。

`omega-web-spring-boot-starter` 与 `omega-gateway-spring-boot-starter` 已传递依赖本模块，并分别提供 Servlet 与 WebFlux 集成。

## 快速开始

引入依赖后自动配置生效，无需手动添加 `@Enable*` 注解。默认配置如下：

```yaml
framework:
  i18n:
    enabled: true
    default-locale: zh_CN
    supported-locales:
      - zh_CN
      - en_US
    scan-modules: true
    expose-internal-message: false
```

也可以在 `application.yml` 中追加应用自定义消息包或调整标准 Spring 消息配置：

```yaml
spring:
  messages:
    basename: messages
    encoding: UTF-8
    fallback-to-system-locale: false
    cache-duration: 30s

framework:
  i18n:
    basenames:
      - i18n/omega/custom/messages
```

## 使用示例

### 定义错误码国际化 Key

`ErrorCode` 只声明错误元数据与稳定的国际化消息 Key，不保存文案：

```java
@Getter
@AllArgsConstructor
public enum OrderErrorCode implements ErrorCode {
    ORDER_NOT_FOUND(ErrorSourceEnum.CLIENT, BusinessDomainEnum.COMMON,
            ErrorNumber.of(101), "error.order.not-found");

    private final ErrorSourceEnum errorSourceEnum;
    private final BusinessDomainEnum businessDomainEnum;
    private final ErrorNumber errorNumber;
    private final String messageKey;
}
```

在消息文件中提供对应文案：

```properties
# i18n/omega/order/messages.properties
error.order.not-found=Order not found

# i18n/omega/order/messages_zh_CN.properties
error.order.not-found=订单不存在
```

### 抛出可国际化的业务异常

```java
// 使用错误码自身对应的消息 Key
throw OrderErrorCode.ORDER_NOT_FOUND.toException();

// 使用错误码 Key + 运行时参数
throw ServiceException.of(FileErrorCode.FILE_UPLOAD_FAILED, "avatar.png");

// 使用自定义 Key + 参数
throw ClientException.of("error.file.not-found-detail", new Object[] {"a.txt"},
        BaseErrorCode.CLIENT_ERROR);

// 使用自定义 Key 与指定 ErrorCode
throw new ClientException(I18nMessage.of("error.order.not-found"),
        OrderErrorCode.ORDER_NOT_FOUND);
```

### 主动解析消息

```java
String message = I18nUtil.getMessage("error.order.not-found", new Object[] {orderId});
String localized = I18nUtil.getMessage("error.order.not-found", new Object[] {orderId},
        Locale.US);
```

### 异步线程上下文

```java
I18nContext.setLocale(Locale.SIMPLIFIED_CHINESE);
try {
    I18nUtil.getMessage("error.order.not-found");
} finally {
    I18nContext.clear();
}

// 或使用作用域方法，自动恢复/清理上下文
I18nContext.runWithLocale(Locale.US, () -> {
    // ...
});

// 线程池场景
ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
executor.setTaskDecorator(new I18nTaskDecorator());
```

## 消息资源规范

### 目录与命名

```text
src/main/resources/i18n/omega/<module>/messages.properties
src/main/resources/i18n/omega/<module>/messages_zh_CN.properties
```

- `messages.properties`：基准/英文 fallback，必须包含完整 Key。
- `messages_zh_CN.properties`：简体中文。
- 禁止使用根目录 `messages.properties` 作为框架消息文件，避免与业务应用冲突。
- 每个模块的 `messages.properties` 与 `messages_zh_CN.properties` Key 集合应保持一致。

### Key 命名约定

- 错误消息：`error.<domain>.<subject>.<reason>`，例如 `error.file.upload-failed-detail`。
- 校验消息：`validation.<constraint>.<reason>`，例如 `validation.enum.invalid`。
- 通用消息：`message.<domain>.<meaning>`。
- 使用 `MessageFormat` 占位符 `{0}`、`{1}`，禁止运行时拼接 Key。

## 配置项

| 配置项 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `framework.i18n.enabled` | `boolean` / `true` | 是否启用 Omega 国际化自动配置 |
| `framework.i18n.default-locale` | `String` / `zh_CN` | 默认 Locale，支持 `zh_CN`、`zh-CN`、`en_US` 等格式 |
| `framework.i18n.supported-locales` | `List<String>` / `[zh_CN, en_US]` | 支持的 Locale 列表，不匹配时回退默认 Locale |
| `framework.i18n.basenames` | `List<String>` / 空 | 额外追加的消息包 basename |
| `framework.i18n.scan-modules` | `boolean` / `true` | 是否自动扫描 `classpath*:i18n/omega/*/messages.properties` |
| `framework.i18n.expose-internal-message` | `boolean` / `false` | 未预期异常是否直接暴露异常消息 |
| `spring.messages.basename` | `String` / `messages` | 应用消息包 basename，优先于框架消息包 |
| `spring.messages.encoding` | `Charset` / `UTF-8` | 消息文件编码 |
| `spring.messages.fallback-to-system-locale` | `boolean` / `false` | 是否回退系统 Locale |
| `spring.messages.cache-duration` | `Duration` / 无 | 消息包缓存时间 |

## 扩展与自定义

- **自定义 `MessageSource`**：业务声明名为 `messageSource` 的 Bean 时，本模块自动退避；`I18nMessageResolver` 会使用业务提供的消息源。
- **自定义解析器**：实现并注册自定义 `I18nMessageResolver` Bean 即可覆盖默认实现。
- **自定义 Locale 解析**：在 `omega-web` 中覆盖名为 `localeResolver` 的 Bean；在 `omega-gateway` 中覆盖 `LocaleContextResolver` Bean。
- **禁用自动配置**：设置 `framework.i18n.enabled=false`，或按 Spring Boot 标准排除 `OmegaI18nAutoConfiguration`。
- **缺失 Key 处理**：优先尝试请求 Locale 与默认 Locale，再使用调用方 `defaultMessage`；仍缺失时返回 Key 并输出一次 WARN 日志。

## 相关文档

- [项目根 README](../README.md)
- [规约模块 omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
- [Web 模块 omega-web-spring-boot-starter](../omega-web-spring-boot-starter/README.md)
- [Gateway 模块 omega-gateway-spring-boot-starter](../omega-gateway-spring-boot-starter/README.md)
- [核心模块 omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.md)
