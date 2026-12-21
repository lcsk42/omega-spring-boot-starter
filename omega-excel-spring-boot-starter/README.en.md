# omega-excel-spring-boot-starter

[简体中文](README.md) | English

> Aggregator module for Omega Excel that manages Fesod Sheet-based Excel import/export capabilities.

## Overview

`omega-excel-spring-boot-starter` is a `packaging=pom` aggregator module that organizes Omega's Excel capabilities. It contains no production code itself and currently has one implementation sub-module:

- `omega-excel-fesod-sheet-spring-boot-starter`: Fesod Sheet-based Excel import/export implementation providing `@ExcelResponse` and `@RequestExcelData`, Spring MVC integration, converters, validation, and utilities.

The aggregator POM is only used for Maven module management. Business projects should depend directly on the concrete implementation module.

## Modules

| Sub-module | Packaging | Description |
| --- | --- | --- |
| [omega-excel-fesod-sheet-spring-boot-starter](omega-excel-fesod-sheet-spring-boot-starter/README.en.md) | `jar` | Fesod Sheet implementation: export, import, converters, validation, MVC integration, and `ExcelUtil` |

## Features

- **Declarative export**: annotate a controller method with `@ExcelResponse` to set response headers and write the Excel file automatically.
- **Declarative import**: annotate a controller parameter with `@RequestExcelData` to parse an uploaded Excel file into `List<T>`.
- **Multiple sheets and styling**: supports multi-sheet export, random/fixed passwords, automatic column widths, and custom `WriteHandler`/`Converter` classes.
- **Built-in converters**: handles `BaseEnum` (by description), big numbers (strings when longer than 15 digits), and `List` (comma-separated) automatically.
- **Bean Validation**: validates every imported row with Jakarta Validation and collects row numbers and error messages.
- **Utilities and error codes**: provides programmatic export through `ExcelUtil.export` and error codes in `ExcelErrorCode`.

## Requirements

- Java 21
- Spring Boot 3.3.x
- A Spring MVC Servlet environment (`spring-webmvc` and `jakarta.servlet-api`)
- Fesod Sheet (`org.apache.fesod:fesod-sheet`, brought in transitively by the implementation module)
- Maven 3.9+

## Installation

The aggregator coordinates are `com.lcsk42:omega-excel-spring-boot-starter:1.0.0` (`packaging=pom`). Depend on the concrete implementation module:

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-excel-fesod-sheet-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

After adding the implementation module, auto-configuration activates without any `@Enable*` annotation. Example:

```java
@RestController
@RequiredArgsConstructor
public class UserExcelController {

    @GetMapping("/users/export")
    @ExcelResponse(name = "users_{date}")
    public List<UserExcelVO> export() {
        return userService.listForExport();
    }

    @PostMapping("/users/import")
    public void importUsers(@RequestExcelData List<UserExcelVO> rows) {
        userService.importRows(rows);
    }
}
```

For annotation attributes, multi-sheet export, import validation, converter behavior, and extension points, see the [omega-excel-fesod-sheet-spring-boot-starter documentation](omega-excel-fesod-sheet-spring-boot-starter/README.en.md).

## Related Documentation

- [omega-excel-fesod-sheet-spring-boot-starter](omega-excel-fesod-sheet-spring-boot-starter/README.en.md)
- [Project root README](../README.en.md)
