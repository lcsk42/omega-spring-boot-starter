# omega-convention-spring-boot-starter

[简体中文](README.md) | English

> Convention module of Omega, defining the unified response, error codes and exceptions, pagination models, and the BaseEnum enum contract.

## Overview

`omega-convention-spring-boot-starter` provides shared data structures and conventions used across modules, including the unified response `Result`, the error-code and exception system, pagination query/response models, and the `BaseEnum` enum contract. The module contains no auto-configuration classes or Spring beans and has no configuration properties; it can be used directly after adding the dependency.

As the shared enum contract of Omega, `BaseEnum` not only offers `fromValue`, `fromDescription`, and `isValidValue` here, but is also used by other starters such as JSON, Web, API docs, database, and Excel for consistent enum value/description conversion.

## Features

- **Unified response**: `Result<T>` provides success/failure factory methods, a request tracing ID, serialization support, and a fluent request ID setter.
- **Error codes**: `ErrorCode` defines the `SOURCE-DOMAIN-NNN` format (for example `CLIENT-COMMON-001`) and ships with `BaseErrorCode`, `FileErrorCode`, and `SqlErrorCode`.
- **Exception system**: `AbstractException` carries `errorCode`, `errorMessage`, and `errorSourceEnum`; `ClientException`, `ServiceException`, and `RemoteException` represent client, service, and remote errors and can be created automatically through `ErrorCode.toException()`.
- **Enum contract**: `BaseEnum<T>` requires `getValue()` and `getDescription()` and provides static/default methods for lookup by value or description and for value validation.
- **Common models**: `PageQuery` (with defaults and validation annotations), `PageResult`, `IdsRequest`, `LabelValueResult`, and `BaseUserInfoDTO`.
- **OpenAPI annotations**: Model fields carry `@Schema` descriptions for integration with the API documentation module.

## Requirements

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-convention-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

This module is a plain conventions and models library with no auto-configuration and no `application.yml` settings; use its types directly. It transitively depends on `omega-core-spring-boot-starter`.

## Usage

### Implement BaseEnum

```java
@Getter
@AllArgsConstructor
public enum OrderStatus implements BaseEnum<Integer> {

    PENDING(0, "Pending"),
    PAID(1, "Paid");

    private final Integer value;
    private final String description;
}

OrderStatus status = BaseEnum.fromValue(1, OrderStatus.class);
OrderStatus byDesc = BaseEnum.fromDescription("Pending", OrderStatus.class);
boolean valid = OrderStatus.PENDING.isValidValue(1, OrderStatus.class);
```

### Define custom error codes and throw exceptions

```java
@Getter
@AllArgsConstructor
public enum OrderErrorCode implements ErrorCode {

    ORDER_NOT_FOUND(ErrorSourceEnum.CLIENT, BusinessDomainEnum.COMMON,
            ErrorNumber.of(101), "Order not found");

    private final ErrorSourceEnum errorSourceEnum;
    private final BusinessDomainEnum businessDomainEnum;
    private final ErrorNumber errorNumber;
    private final String message;
}

// Error code: CLIENT-COMMON-101
// Creates ClientException / ServiceException / RemoteException based on errorSourceEnum
throw OrderErrorCode.ORDER_NOT_FOUND.toException();

// You can also choose the exception type and custom message explicitly:
// throw new ClientException("Order not found", OrderErrorCode.ORDER_NOT_FOUND);
```

The built-in `BaseErrorCode` enum contains the following generic error codes:

| Enum constant | Code | Description |
| --- | --- | --- |
| `BaseErrorCode.CLIENT_ERROR` | `CLIENT-COMMON-001` | Invalid client request parameters or headers |
| `BaseErrorCode.SERVICE_ERROR` | `SERVICE-COMMON-001` | Internal service execution error |
| `BaseErrorCode.SERVICE_FEIGN_ERROR` | `SERVICE-FEIGN-002` | Feign inter-service call failure |
| `BaseErrorCode.REMOTE_ERROR` | `REMOTE-COMMON-001` | Third-party remote service call failure |

`FileErrorCode` and `SqlErrorCode` provide file-domain and SQL-domain error codes for client, service, and remote sources.

### Use the unified Result response

```java
Result<UserDTO> success = Result.ok(user).withRequestId("req-1");

Result<Void> failed = Result.fail(new ClientException("invalid argument"));
Result<String> custom = Result.fail("CLIENT-COMMON-101", "Order not found", "trace-data");

boolean succeed = success.isSucceed(); // true when code is empty
```

`Result.ok()` produces a successful response with an empty `code`; `Result.fail()` defaults to the code and message of `BaseErrorCode.SERVICE_ERROR`.

### Pagination query and result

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

`PageQuery` validates `current` with `@Min(1)` and `size` with `@Range(min = 1, max = 1000)`; `PageResult` defaults to `size = 10`, `total = 0`, and `records = List.of()`.

### Other common models

```java
BaseUserInfoDTO user = BaseUserInfoDTO.of(1L, "omega", "token");
BaseUserInfoDTO emptyUser = BaseUserInfoDTO.empty();
IdsRequest idsRequest = new IdsRequest();
idsRequest.setIds(List.of(1L, 2L));
```

`LabelValueResult<T>` provides `label`, `value`, `disabled`, and `extra` fields for label/value style responses such as select options.

## Configuration Reference

This module contains no auto-configuration classes or configuration properties and ships no `default-*.yml`; no `application.yml` settings are required.

## Extension and Customization

- Implement `BaseEnum<T>` for business enums to reuse the enum conversion support of other Omega modules.
- Implement `ErrorCode` together with `ErrorNumber` to define business error codes; `ErrorNumber` accepts values from 0 to 999 and formats them as three digits.
- `ClientException`, `ServiceException`, and `RemoteException` all offer constructors for default usage, error code, message, and full arguments; use `ErrorCode.toException()` to create the matching exception for the error source.

## Related Documentation

- [Project Overview](../README.en.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.en.md)
- [omega-design-pattern-spring-boot-starter](../omega-design-pattern-spring-boot-starter/README.en.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.en.md)
