# omega-convention-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 统一规约模块，定义统一响应、错误码与异常体系、分页模型以及 BaseEnum 枚举契约。

## 简介

`omega-convention-spring-boot-starter` 提供跨模块共享的通用数据结构与规约，包括统一响应 `Result`、错误码与异常体系、分页查询/响应模型以及枚举契约 `BaseEnum`。模块本身不包含自动配置类和 Spring Bean，也没有配置项，引入依赖后即可直接使用。

`BaseEnum` 作为 Omega 体系共享的枚举契约，除本模块提供的 `fromValue`、`fromDescription`、`isValidValue` 外，还会被 JSON、Web、API 文档、数据库与 Excel 等其他 Starter 用于枚举值与描述的统一转换。

## 功能特性

- **统一响应**：`Result<T>` 支持成功/失败工厂方法、请求追踪 ID、可序列化以及流式设置 `requestId`。
- **错误码体系**：`ErrorCode` 定义 `来源-业务域-三位编号` 格式（例如 `CLIENT-COMMON-001`），只声明错误元数据与国际化 `messageKey`，不保存文案；内置 `BaseErrorCode`、`FileErrorCode`、`SqlErrorCode` 三组错误码枚举，对应中英文文案由 `omega-i18n-spring-boot-starter` 的消息包维护。
- **异常体系**：`AbstractException` 携带 `errorCode`、`errorSourceEnum`、`messageKey` 与 `messageArgs`；`ClientException`、`ServiceException`、`RemoteException` 分别对应客户端、服务端和远程错误，可通过 `ErrorCode.toException()` 自动创建，也可通过 `I18nMessage` 与 `of(...)` 工厂方法构造可国际化的异常。
- **枚举契约**：`BaseEnum<T>` 约定 `getValue()` 与 `getDescription()`，并提供按值/描述查找及值合法性校验的静态方法和默认方法。
- **通用模型**：`PageQuery`（含默认分页与校验注解）、`PageResult`、`IdsRequest`、`LabelValueResult`、`BaseUserInfoDTO`。
- **OpenAPI 注解**：模型字段附带 `@Schema` 描述，便于接入 API 文档模块。

## 环境要求

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-convention-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

本模块是纯规约与模型库，没有自动配置，也无需任何 `application.yml` 配置；直接使用其中的类型即可。模块会传递依赖 `omega-core-spring-boot-starter`。

## 使用示例

### 实现 BaseEnum

```java
@Getter
@AllArgsConstructor
public enum OrderStatus implements BaseEnum<Integer> {

    PENDING(0, "待处理"),
    PAID(1, "已支付");

    private final Integer value;
    private final String description;
}

OrderStatus status = BaseEnum.fromValue(1, OrderStatus.class);
OrderStatus byDesc = BaseEnum.fromDescription("待处理", OrderStatus.class);
boolean valid = OrderStatus.PENDING.isValidValue(1, OrderStatus.class);
```

### 自定义错误码并抛出异常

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

// 错误码格式：CLIENT-COMMON-101
// 根据 errorSourceEnum 自动创建 ClientException / ServiceException / RemoteException
throw OrderErrorCode.ORDER_NOT_FOUND.toException();

// 使用国际化消息 Key 与参数
// throw ServiceException.of("error.file.upload-failed-detail",
//         new Object[] {"report.pdf"}, FileErrorCode.FILE_UPLOAD_FAILED);
// throw ClientException.of(I18nMessage.of("error.order.not-found"), OrderErrorCode.ORDER_NOT_FOUND);
```

内置的 `BaseErrorCode` 包含以下通用错误码：

| 错误码常量 | 编码 | 说明 |
| --- | --- | --- |
| `BaseErrorCode.CLIENT_ERROR` | `CLIENT-COMMON-001` | 客户端请求参数或请求头错误 |
| `BaseErrorCode.SERVICE_ERROR` | `SERVICE-COMMON-001` | 服务端内部执行错误 |
| `BaseErrorCode.SERVICE_FEIGN_ERROR` | `SERVICE-FEIGN-002` | Feign 服务间调用失败 |
| `BaseErrorCode.REMOTE_ERROR` | `REMOTE-COMMON-001` | 第三方远程服务调用失败 |

`FileErrorCode` 与 `SqlErrorCode` 分别提供文件域和 SQL 域的错误码，覆盖客户端、服务端与远程三类来源。

### 使用统一响应 Result

```java
Result<UserDTO> success = Result.ok(user).withRequestId("req-1");

Result<Void> failed = Result.fail("CLIENT-COMMON-101", "订单不存在");
Result<String> custom = Result.fail("CLIENT-COMMON-101", "订单不存在", "trace-data");

boolean succeed = success.isSucceed(); // code 为空时为 true
```

`Result.ok()` 会生成 `code` 为空的成功响应；`Result.fail(...)` 需要显式传入错误码与已解析的本地化消息，消息解析由 Web/Gateway 异常处理器或 `I18nMessageResolver` 完成。

### 分页查询与分页结果

```java
PageQuery query = new PageQuery(); // current = 1, size = 10
query.setCurrent(2L).setSize(20L);

PageResult<OrderVO> page = PageResult.<OrderVO>builder()
        .current(query.getCurrent())
        .size(query.getSize())
        .total(100L)
        .records(orders)
        .build();

PageResult<OrderVO> emptyPage = new PageResult<>(1, 20, 0);
```

`PageQuery` 使用 `@Min(1)` 校验 `current`，使用 `@Range(min = 1, max = 1000)` 校验 `size`；`PageResult` 的默认值为 `size = 10`、`total = 0`、`records = List.of()`。

### 其他常用模型

```java
BaseUserInfoDTO user = BaseUserInfoDTO.of(1L, "omega", "token");
BaseUserInfoDTO emptyUser = BaseUserInfoDTO.empty();
IdsRequest idsRequest = new IdsRequest();
idsRequest.setIds(List.of(1L, 2L));
```

`LabelValueResult<T>` 提供 `label`、`value`、`disabled`、`extra` 字段，可用于下拉选项等键值响应场景。

## 配置项

本模块不包含自动配置类与配置属性，也没有 `default-*.yml`，无需在 `application.yml` 中配置。

## 扩展与自定义

- 实现 `BaseEnum<T>` 定义业务枚举，即可复用 Omega 其他模块的枚举转换能力。
- 实现 `ErrorCode` 并配合 `ErrorNumber` 定义业务错误码；`ErrorNumber` 取值范围为 0–999，并自动格式化为三位数字。
- `ErrorCode#getMessageKey()` 返回稳定的国际化消息 Key；枚举本身不再保存任何文案，所有中文/英文文案统一放在 `i18n/omega/<module>/messages*.properties` 中。
- `ClientException`、`ServiceException`、`RemoteException` 提供无参、`ErrorCode`、`I18nMessage` 以及带 cause 的构造器与 `of(...)` 工厂方法，可根据错误来源使用 `ErrorCode.toException()` 创建对应异常；模块内置的 `BaseErrorCode`、`FileErrorCode`、`SqlErrorCode` 文案已由 `omega-i18n-spring-boot-starter` 提供。

## 相关文档

- [项目总览](../README.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.md)
- [omega-i18n-spring-boot-starter](../omega-i18n-spring-boot-starter/README.md)
- [omega-design-pattern-spring-boot-starter](../omega-design-pattern-spring-boot-starter/README.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.md)
