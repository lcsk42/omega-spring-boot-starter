# omega-excel-fesod-sheet-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Fesod Sheet 的 Omega Excel 实现，提供声明式导入导出、Spring MVC 集成、转换器与校验能力。

## 简介

`omega-excel-fesod-sheet-spring-boot-starter` 将 Fesod Sheet 与 Spring MVC 集成，通过 `@ExcelResponse` 声明式导出 Excel，通过 `@RequestExcelData` 声明式解析上传的 Excel，并提供内置转换器、Bean Validation 校验、编程式导出工具 `ExcelUtil` 与统一错误码。

`ExcelFesodSheetAutoConfiguration` 已注册在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`，引入依赖后自动生效，无需手动开启。本模块没有自定义配置项，所有行为通过注解参数控制。

## 功能特性

- **声明式导出**：`@ExcelResponse` 支持单 Sheet、多 Sheet、`XLSX`/`XLS`/`CSV`、内存模式、固定密码/随机密码、自动列宽及自定义 `WriteHandler`/`Converter`。
- **声明式导入**：`@RequestExcelData` 将 Multipart 文件或请求流中的第一个 Sheet 解析为 `List<T>`，支持自定义表头行数、空行处理与监听器。
- **MVC 自动集成**：自动注册参数解析器 `RequestDataArgumentResolver`，并将 `ExcelReturnValueHandler` 插入到 `RequestResponseBodyMethodProcessor` 之前，确保 `@ExcelResponse` 优先于 `@ResponseBody`。
- **响应处理流程**：`ExcelReturnValueHandler` 仅处理标注 `@ExcelResponse` 的方法，设置附件响应头与 `Content-Type` 后选择首个支持返回结构的 `SheetDataWriteHandler` 写出文件，并将请求标记为已处理。
- **内置转换器**：自动转换 `BaseEnum`（按描述）、`Long` 大数值（超过 15 位转文本）与 `List`（逗号分隔）。
- **导入校验**：基于 Jakarta Validation 校验每一行，记录行号与错误消息；`@ExcelLine` 可将行号写入 `Long` 字段。
- **编程式导出**：`ExcelUtil.export` 可直接将列表写入 `HttpServletResponse`。

## 环境要求

- Java 21
- Spring Boot 3.3.x
- Spring MVC Servlet 环境（模块依赖 `spring-webmvc` 与 `jakarta.servlet-api`）
- Fesod Sheet（`org.apache.fesod:fesod-sheet`，由本模块传递引入）
- 校验依赖由 `omega-convention-spring-boot-starter` 传递提供（Hibernate Validator）

## 引入依赖

Maven 坐标：`com.lcsk42:omega-excel-fesod-sheet-spring-boot-starter:1.0.0`。

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-excel-fesod-sheet-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

本模块同时依赖 `omega-common-spring-boot-starter`、`omega-convention-spring-boot-starter` 与 `omega-i18n-spring-boot-starter`。

## 快速开始

定义导出/导入行模型：

```java
public class UserExcelVO {

    @ExcelProperty("姓名")
    @NotBlank(message = "姓名不能为空")
    private String name;

    @ExcelProperty("状态")
    private Status status; // 实现 BaseEnum<Integer>，读取时按 description 匹配

    @ExcelProperty("ID")
    private Long id; // 超过 15 位时按文本处理

    @ExcelProperty("标签")
    private List<String> tags; // 逗号分隔

    @ExcelLine
    private Long lineNumber; // 导入校验通过后写入行号
}
```

在 Controller 中使用：

```java
@RestController
@RequiredArgsConstructor
public class UserExcelController {

    @GetMapping("/users/export")
    @ExcelResponse(name = "用户报表_{date}", sheets = @Sheet(sheetName = "用户"))
    public List<UserExcelVO> export() {
        return userService.listForExport();
    }

    @PostMapping("/users/import")
    public void importUsers(@RequestExcelData List<UserExcelVO> rows) {
        userService.importRows(rows);
    }
}
```

`@ExcelResponse` 方法返回值必须为 `List`；`@RequestExcelData` 参数必须为 `List` 或其他 `Collection` 类型，泛型参数决定行模型类型。

## 使用示例

### 多 Sheet 导出

```java
@GetMapping("/report/export")
@ExcelResponse(name = "综合报表_{datetime}", sheets = {
        @Sheet(sheetName = "用户"),
        @Sheet(sheetName = "订单")
})
public List<List<?>> exportMulti() {
    List<List<?>> sheets = new ArrayList<>();
    sheets.add(userService.listForExport());
    sheets.add(orderService.listForExport());
    return sheets;
}
```

返回值必须是“列表的列表”，且外层列表长度必须与 `sheets` 数量一致，否则抛出 `EXCEL_SHEET_CONFIG_INVALID`。空的内层列表会生成对应 Sheet（不设置表头类）。

### 密码与响应头

```java
@ExcelResponse(name = "敏感报表_{timestamp}", password = "123456")
public List<UserExcelVO> exportWithPassword() { ... }

@ExcelResponse(name = "敏感报表_{timestamp}", randomPassword = true)
public List<UserExcelVO> exportWithRandomPassword() { ... }
```

- `randomPassword = true` 时生成 32 位无连字符 UUID 作为工作簿密码，并通过响应头 `Excel-Password` 返回（常量 `ExcelConstant.EXCEL_PASSWORD`）。
- `randomPassword = false` 且 `password` 非空时使用指定密码。
- 响应头 `Content-Disposition` 的文件名为模板格式化结果加上 `excelType` 对应扩展名，编码为 UTF-8。
- `Content-Type` 按类型设置：`XLSX` 为 `application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=UTF-8`，`XLS` 为 `application/vnd.ms-excel;charset=UTF-8`，`CSV` 为 `text/csv;charset=UTF-8`。

`name` 模板使用 `TimeStringTemplateUtil` 处理 `{...}` 占位符：支持快捷符 `date`、`time`、`datetime`、`timestamp`、`iso`、`year`、`month`、`day`、`hour`、`minute`、`second`，也支持 JDK 日期时间 pattern（如 `{yyyyMMdd}`）；非法文件名字符会被替换为 `_`。默认值为 `{timestamp}`。

### 导入、校验与自定义监听器

在导入参数上可指定 `fileName`、`headRowNumber`、`ignoreEmptyRow` 与 `readListener`，例如 `@RequestExcelData(fileName = "file", headRowNumber = 1, ignoreEmptyRow = false) List<UserExcelVO> rows`。

- 参数解析器从 `MultipartRequest` 中获取 `fileName` 指定的文件；若请求不是 `MultipartRequest`，则直接读取请求输入流。
- 仅读取第一个 Sheet；`headRowNumber` 指定标题行数，`ignoreEmptyRow` 控制是否跳过空行（默认 `false`）。
- 默认监听器 `DefaultAnalysisEventListener` 对每行执行 Jakarta Validation：校验失败时记录 `ExcelImportErrorMessage`（默认表头 1 行时行号从 2 开始），不设置 `@ExcelLine`；校验通过时将所有 `@ExcelLine` 标注且类型为 `Long` 的字段设置为当前行号。失败行仍会加入返回的数据列表。
- 存在 `WebDataBinderFactory` 与 `ModelAndViewContainer` 时，错误列表会以 `excel` 为名创建 `WebDataBinder`，并将 `BindingResult` 放入 Model（键为 `BindingResult.MODEL_KEY_PREFIX + "excel"`）。

需要自定义解析逻辑时，实现 `ListAnalysisEventListener<T>`（需提供无参构造方法）并通过 `readListener` 指定：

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

### ExcelUtil 编程式导出

```java
ExcelUtil.export(rows, "users", UserExcelVO.class, response);
ExcelUtil.export(rows, "users", "用户", Set.of("lineNumber"), UserExcelVO.class, response);
```

`ExcelUtil.export` 固定导出 `XLSX`，文件名格式为 `<fileName>_<yyyyMMddHHmmss>.xlsx`；支持指定 Sheet 名与排除字段集合。导出异常时会记录日志、调用 `response.reset()` 并抛出携带 `error.excel.export-failed` 消息 Key 的 `ServiceException`，由全局异常处理器按请求语言解析。

### 内置转换器

| 转换器 | 适用类型 | 读取 | 写入 |
| --- | --- | --- | --- |
| `ExcelBaseEnumConverter` | `BaseEnum` | 按 `description` 匹配枚举，未匹配返回 `null` | 写入 `description`，`null` 写空字符串 |
| `ExcelBigNumberConverter` | `Long` | 转为 `Long` | 长度超过 15 位写文本，否则写数值；`null` 写空字符串 |
| `ExcelListConverter` | `List` | 按逗号拆分，空白返回空列表 | 逗号拼接为文本 |
| `ExcelListWriteConverter` | `List` | 按逗号拆分 | Sheet 写入链路使用的逗号拼接转换器 |

`List` 转换器仅适合 `List<基本类型>` 与逗号分隔文本之间的转换。

## 配置项

本模块没有自定义配置项，无需在 `application.yml` 中配置；导出的 `Content-Type`、文件名、Sheet、密码、转换器与处理器均由注解决定。

### `@ExcelResponse`

| 属性 | 类型与默认值 | 说明 |
| --- | --- | --- |
| `name` | `String`，默认 `{timestamp}` | 文件名模板，支持 `{...}` 时间占位符 |
| `excelType` | `ExcelTypeEnum`，默认 `XLSX` | 导出类型，支持 `XLSX`、`XLS`、`CSV` |
| `randomPassword` | `boolean`，默认 `false` | 是否生成随机密码并通过 `Excel-Password` 响应头返回 |
| `password` | `String`，默认 `""` | 固定密码，非空时生效 |
| `sheets` | `Sheet[]`，默认 `@Sheet(sheetName = "Sheet1")` | Sheet 配置，支持多个 |
| `inMemory` | `boolean`，默认 `false` | 是否使用内存模式写出 |
| `writeHandler` | `Class<? extends WriteHandler>[]`，默认 `{}` | 自定义写入处理器，通过无参构造实例化 |
| `converter` | `Class<? extends Converter>[]`，默认 `{}` | 自定义转换器，通过无参构造实例化 |

### `@Sheet`

| 属性 | 类型与默认值 | 说明 |
| --- | --- | --- |
| `sheetNo` | `int`，默认 `-1` | Sheet 序号，负数时不显式指定 |
| `sheetName` | `String`，必填 | Sheet 名称 |
| `includes` | `String[]`，默认 `{}` | 包含字段；当前写入处理器未使用该属性 |
| `excludes` | `String[]`，默认 `{}` | 排除字段；当前写入处理器未使用该属性 |

### `@RequestExcelData`

| 属性 | 类型与默认值 | 说明 |
| --- | --- | --- |
| `fileName` | `String`，默认 `"file"` | Multipart 文件字段名 |
| `ignoreEmptyRow` | `boolean`，默认 `false` | 是否忽略空行 |
| `headRowNumber` | `int`，默认 `1` | 标题行数 |
| `readListener` | `Class<? extends ListAnalysisEventListener<?>>`，默认 `DefaultAnalysisEventListener.class` | 读取监听器，需有无参构造方法 |

### 错误码

`ExcelErrorCode` 实现 `ErrorCode`，错误来源均为 `REMOTE`、业务域均为 `FILE`；`getMessageKey()` 返回 `error.excel.<meaning>`：

| 枚举 | 编号 | 消息 Key |
| --- | --- | --- |
| `EXCEL_SHEET_CONFIG_INVALID` | 1 | `error.excel.sheet-config-invalid` |
| `EXCEL_RETURN_TYPE_NOT_LIST` | 2 | `error.excel.return-type-not-list` |
| `EXCEL_EXPORT_HEADER_MISSING` | 3 | `error.excel.export-header-missing` |

模块内置 `i18n/omega/excel/messages.properties` 与 `messages_zh_CN.properties` 消息包，除上述 Key 外还包含 `error.excel.export-failed`；配合 `omega-i18n-spring-boot-starter` 与 Web/Gateway 全局异常处理器可按请求 `Accept-Language` 返回中文或英文消息。

## 扩展与自定义

- **自定义导出处理器**：实现 `SheetDataWriteHandler` 并注册为 Bean，`ExcelReturnValueHandler` 会按列表顺序选择第一个 `support(returnValue)` 为 `true` 的处理器，可通过 `@Order` 调整顺序。默认的 `SingleSheetDataWriteHandler` 与 `MultiSheetDataWriteHandler` 均标注 `@ConditionalOnMissingBean`（按各自类型生效）；如要替换默认处理器，需提供对应类型的 Bean。`SheetDataWriteHandler` 提供 `check`、`getExcelWriter`、`getWriteSheet` 默认实现。
- **自定义转换器/写入处理器类**：通过 `@ExcelResponse(converter = ..., writeHandler = ...)` 指定，需提供无参构造方法；默认已注册大数值、`BaseEnum`、`List` 转换器与自动列宽 `LongestMatchColumnWidthStyleStrategy`。
- **自定义导入监听器**：继承 `ListAnalysisEventListener<T>` 并实现 `invoke`、`doAfterAllAnalysed`、`listData`、`listErrors`，通过 `@RequestExcelData(readListener = ...)` 使用。
- **校验工具**：可直接调用 `Validators.validate(object)` 执行 Jakarta Validation；其内部使用 Hibernate Validator 的 `ParameterMessageInterpolator`，不依赖可选的 Jakarta EL 实现。
- **行号注入**：在行模型字段上标注 `@ExcelLine`，字段类型必须为 `Long`（包装类型），默认监听器会在校验通过后写入行号。

## 相关文档

- [omega-excel-spring-boot-starter（聚合模块）](../README.md)
- [项目根 README](../../README.md)
