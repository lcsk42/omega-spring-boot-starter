# omega-excel-fesod-sheet-spring-boot-starter

[简体中文](README.md) | English

> Fesod Sheet-based Excel implementation for Omega, providing declarative import/export, Spring MVC integration, converters, and validation.

## Overview

`omega-excel-fesod-sheet-spring-boot-starter` integrates Fesod Sheet with Spring MVC. It exports Excel files declaratively through `@ExcelResponse`, parses uploaded Excel files declaratively through `@RequestExcelData`, and provides built-in converters, Bean Validation support, the programmatic `ExcelUtil`, and unified error codes.

`ExcelFesodSheetAutoConfiguration` is registered in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`, so it activates automatically once the dependency is added. This module has no custom configuration properties; all behavior is controlled through annotation attributes.

## Features

- **Declarative export**: `@ExcelResponse` supports single/multiple sheets, `XLSX`/`XLS`/`CSV`, in-memory mode, fixed or random passwords, automatic column widths, and custom `WriteHandler`/`Converter` classes.
- **Declarative import**: `@RequestExcelData` parses the first sheet from a Multipart file or request stream into `List<T>`, with configurable header row count, empty-row handling, and listener.
- **Automatic MVC integration**: registers `RequestDataArgumentResolver` as an argument resolver and inserts `ExcelReturnValueHandler` before `RequestResponseBodyMethodProcessor`, ensuring `@ExcelResponse` takes precedence over `@ResponseBody`.
- **Response handling flow**: `ExcelReturnValueHandler` only handles methods annotated with `@ExcelResponse`; it sets the attachment response headers and `Content-Type`, delegates to the first `SheetDataWriteHandler` that supports the return structure to write the file, and marks the request as handled.
- **Built-in converters**: automatically converts `BaseEnum` (by description), big `Long` values (text when longer than 15 digits), and `List` (comma-separated).
- **Import validation**: validates each row with Jakarta Validation and records row numbers and error messages; `@ExcelLine` writes the row number into a `Long` field.
- **Programmatic export**: `ExcelUtil.export` writes a list directly to `HttpServletResponse`.

## Requirements

- Java 21
- Spring Boot 3.3.x
- A Spring MVC Servlet environment (the module depends on `spring-webmvc` and `jakarta.servlet-api`)
- Fesod Sheet (`org.apache.fesod:fesod-sheet`, brought in transitively by this module)
- Validation dependencies are provided transitively by `omega-convention-spring-boot-starter` (Hibernate Validator)

## Installation

Maven coordinates: `com.lcsk42:omega-excel-fesod-sheet-spring-boot-starter:1.0.0`.

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-excel-fesod-sheet-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This module also depends on `omega-common-spring-boot-starter`, `omega-convention-spring-boot-starter`, and `omega-i18n-spring-boot-starter`.

## Quick Start

Define the row model for export/import:

```java
public class UserExcelVO {

    @ExcelProperty("Name")
    @NotBlank(message = "Name is required")
    private String name;

    @ExcelProperty("Status")
    private Status status; // implements BaseEnum<Integer>; read by description

    @ExcelProperty("ID")
    private Long id; // treated as text when longer than 15 digits

    @ExcelProperty("Tags")
    private List<String> tags; // comma-separated

    @ExcelLine
    private Long lineNumber; // filled with the row number after validation passes
}
```

Use it in a controller:

```java
@RestController
@RequiredArgsConstructor
public class UserExcelController {

    @GetMapping("/users/export")
    @ExcelResponse(name = "users_{date}", sheets = @Sheet(sheetName = "Users"))
    public List<UserExcelVO> export() {
        return userService.listForExport();
    }

    @PostMapping("/users/import")
    public void importUsers(@RequestExcelData List<UserExcelVO> rows) {
        userService.importRows(rows);
    }
}
```

A method annotated with `@ExcelResponse` must return a `List`; a parameter annotated with `@RequestExcelData` must be a `List` or other `Collection`, whose generic element type determines the row model class.

## Usage

### Multi-sheet export

```java
@GetMapping("/report/export")
@ExcelResponse(name = "report_{datetime}", sheets = {
        @Sheet(sheetName = "Users"),
        @Sheet(sheetName = "Orders")
})
public List<List<?>> exportMulti() {
    List<List<?>> sheets = new ArrayList<>();
    sheets.add(userService.listForExport());
    sheets.add(orderService.listForExport());
    return sheets;
}
```

The return value must be a list of lists, and the outer list size must equal the number of `sheets`; otherwise `EXCEL_SHEET_CONFIG_INVALID` is thrown. An empty inner list produces the corresponding sheet without a header class.

### Passwords and response headers

```java
@ExcelResponse(name = "confidential_{timestamp}", password = "123456")
public List<UserExcelVO> exportWithPassword() { ... }

@ExcelResponse(name = "confidential_{timestamp}", randomPassword = true)
public List<UserExcelVO> exportWithRandomPassword() { ... }
```

- When `randomPassword = true`, a 32-character UUID without hyphens is generated as the workbook password and returned in the `Excel-Password` response header (`ExcelConstant.EXCEL_PASSWORD`).
- When `randomPassword = false` and `password` is non-blank, the specified password is used.
- The `Content-Disposition` filename is the formatted template result plus the extension for `excelType`, encoded as UTF-8.
- `Content-Type` is set by type: `XLSX` uses `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=UTF-8`, `XLS` uses `application/vnd.ms-excel;charset=UTF-8`, and `CSV` uses `text/csv;charset=UTF-8`.

The `name` template is processed by `TimeStringTemplateUtil` using `{...}` placeholders: supported shortcuts are `date`, `time`, `datetime`, `timestamp`, `iso`, `year`, `month`, `day`, `hour`, `minute`, and `second`; JDK date/time patterns (such as `{yyyyMMdd}`) are also supported. Illegal filename characters are replaced with `_`. The default is `{timestamp}`.

### Import, validation, and custom listeners

On the import parameter you can specify `fileName`, `headRowNumber`, `ignoreEmptyRow`, and `readListener`, for example `@RequestExcelData(fileName = "file", headRowNumber = 1, ignoreEmptyRow = false) List<UserExcelVO> rows`.

- The argument resolver obtains the file named by `fileName` from a `MultipartRequest`; if the request is not a `MultipartRequest`, it reads the request input stream directly.
- Only the first sheet is read; `headRowNumber` specifies the header row count, and `ignoreEmptyRow` controls whether empty rows are skipped (default `false`).
- The default `DefaultAnalysisEventListener` runs Jakarta Validation on every row: validation failures are recorded as `ExcelImportErrorMessage` (row numbers start at 2 with the default single header row) and `@ExcelLine` is not set; when validation passes, every field annotated with `@ExcelLine` whose type is `Long` receives the current row number. Invalid rows are still added to the returned data list.
- When `WebDataBinderFactory` and `ModelAndViewContainer` are available, a `WebDataBinder` named `excel` is created for the error list, and its `BindingResult` is placed in the model under `BindingResult.MODEL_KEY_PREFIX + "excel"`.

For custom parsing logic, extend `ListAnalysisEventListener<T>` (provide a no-arg constructor) and specify it with `readListener`:

```java
public class UserImportListener extends ListAnalysisEventListener<UserExcelVO> {

    private final List<UserExcelVO> data = new ArrayList<>();
    private final List<ExcelImportErrorMessage> errors = new ArrayList<>();

    @Override
    public void invoke(UserExcelVO row, AnalysisContext context) { data.add(row); }
    @Override
    public void doAfterAllAnalysed(AnalysisContext context) { }
    @Override
    public List<UserExcelVO> listData() { return data; }
    @Override
    public List<ExcelImportErrorMessage> listErrors() { return errors; }
}
```

```java
@PostMapping("/users/import/custom")
public void importCustom(
        @RequestExcelData(readListener = UserImportListener.class)
        List<UserExcelVO> rows) {
    userService.importRows(rows);
}
```

### Programmatic export with ExcelUtil

```java
ExcelUtil.export(rows, "users", UserExcelVO.class, response);
ExcelUtil.export(rows, "users", "Users", Set.of("lineNumber"), UserExcelVO.class, response);
```

`ExcelUtil.export` always exports `XLSX` with a filename of `<fileName>_<yyyyMMddHHmmss>.xlsx`, and supports a sheet name and a set of excluded field names. On failure it logs the error, calls `response.reset()`, and throws a `ServiceException` carrying the `error.excel.export-failed` message key, which the global exception handler resolves for the request language.

### Built-in converters

| Converter | Java type | Reading | Writing |
| --- | --- | --- | --- |
| `ExcelBaseEnumConverter` | `BaseEnum` | Matches by `description`; returns `null` if not found | Writes `description`; writes an empty string for `null` |
| `ExcelBigNumberConverter` | `Long` | Converts to `Long` | Writes text when longer than 15 digits, otherwise a numeric value; writes an empty string for `null` |
| `ExcelListConverter` | `List` | Splits by comma; returns an empty list for blank input | Joins with commas as text |
| `ExcelListWriteConverter` | `List` | Splits by comma | Comma-joining converter used in the sheet write path |

The `List` converters are only suitable for converting between `List` of basic types and comma-separated text.

## Configuration Reference

This module has no custom configuration properties and requires no `application.yml` entries. The export content type, filename, sheets, password, converters, and handlers are determined by annotations.

### `@ExcelResponse`

| Attribute | Type and default | Description |
| --- | --- | --- |
| `name` | `String`, default `{timestamp}` | Filename template supporting `{...}` time placeholders |
| `excelType` | `ExcelTypeEnum`, default `XLSX` | Export type: `XLSX`, `XLS`, or `CSV` |
| `randomPassword` | `boolean`, default `false` | Generates a random password and returns it in the `Excel-Password` header |
| `password` | `String`, default `""` | Fixed password used when non-blank |
| `sheets` | `Sheet[]`, default `@Sheet(sheetName = "Sheet1")` | Sheet configurations; multiple sheets supported |
| `inMemory` | `boolean`, default `false` | Whether to write in memory |
| `writeHandler` | `Class<? extends WriteHandler>[]`, default `{}` | Custom write handlers instantiated via no-arg constructors |
| `converter` | `Class<? extends Converter>[]`, default `{}` | Custom converters instantiated via no-arg constructors |

### `@Sheet`

| Attribute | Type and default | Description |
| --- | --- | --- |
| `sheetNo` | `int`, default `-1` | Sheet index; negative means not explicitly specified |
| `sheetName` | `String`, required | Sheet name |
| `includes` | `String[]`, default `{}` | Included fields; currently not used by the write handlers |
| `excludes` | `String[]`, default `{}` | Excluded fields; currently not used by the write handlers |

### `@RequestExcelData`

| Attribute | Type and default | Description |
| --- | --- | --- |
| `fileName` | `String`, default `"file"` | Multipart file field name |
| `ignoreEmptyRow` | `boolean`, default `false` | Whether to ignore empty rows |
| `headRowNumber` | `int`, default `1` | Number of header rows |
| `readListener` | `Class<? extends ListAnalysisEventListener<?>>`, default `DefaultAnalysisEventListener.class` | Read listener; must have a no-arg constructor |

### Error codes

`ExcelErrorCode` implements `ErrorCode`; all entries use `REMOTE` as the error source and `FILE` as the business domain, and `getMessageKey()` returns `error.excel.<meaning>`:

| Enum | Number | Message key |
| --- | --- | --- |
| `EXCEL_SHEET_CONFIG_INVALID` | 1 | `error.excel.sheet-config-invalid` |
| `EXCEL_RETURN_TYPE_NOT_LIST` | 2 | `error.excel.return-type-not-list` |
| `EXCEL_EXPORT_HEADER_MISSING` | 3 | `error.excel.export-header-missing` |

The module ships `i18n/omega/excel/messages.properties` and `messages_zh_CN.properties` (also including `error.excel.export-failed`). Together with `omega-i18n-spring-boot-starter` and the Web/Gateway exception handlers, responses are localized according to `Accept-Language`.

## Extension and Customization

- **Custom export handlers**: implement `SheetDataWriteHandler` and register it as a bean; `ExcelReturnValueHandler` picks the first handler in list order whose `support(returnValue)` returns `true`, and the order can be adjusted with `@Order`. The default `SingleSheetDataWriteHandler` and `MultiSheetDataWriteHandler` are annotated with `@ConditionalOnMissingBean` (each for its own type); to replace a default handler, provide a bean of that type. `SheetDataWriteHandler` provides default implementations of `check`, `getExcelWriter`, and `getWriteSheet`.
- **Custom converter/write-handler classes**: specify them through `@ExcelResponse(converter = ..., writeHandler = ...)`; they need no-arg constructors. By default, big-number, `BaseEnum`, and `List` converters plus `LongestMatchColumnWidthStyleStrategy` are registered.
- **Custom import listeners**: extend `ListAnalysisEventListener<T>` and implement `invoke`, `doAfterAllAnalysed`, `listData`, and `listErrors`, then use it via `@RequestExcelData(readListener = ...)`.
- **Validation utility**: call `Validators.validate(object)` directly for Jakarta Validation. It uses Hibernate Validator's `ParameterMessageInterpolator` and does not depend on an optional Jakarta EL implementation.
- **Row number injection**: annotate a model field with `@ExcelLine`; the field type must be `Long` (boxed), and the default listener writes the row number after validation passes.

## Related Documentation

- [omega-excel-spring-boot-starter (aggregator)](../README.en.md)
- [Project root README](../../README.en.md)
