# omega-excel-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega Excel 模块聚合入口，统一管理基于 Fesod Sheet 的 Excel 导入导出能力。

## 简介

`omega-excel-spring-boot-starter` 是一个 `packaging=pom` 的聚合模块，用于组织 Omega 的 Excel 能力。它本身不包含业务代码，当前包含一个实现子模块：

- `omega-excel-fesod-sheet-spring-boot-starter`：基于 Fesod Sheet 的 Excel 导入导出实现，提供 `@ExcelResponse`、`@RequestExcelData` 注解、Spring MVC 集成、转换器、校验与工具类。

聚合 POM 仅用于 Maven 模块管理，业务项目应直接依赖具体实现模块。

## 模块组成

| 子模块 | 打包方式 | 说明 |
| --- | --- | --- |
| [omega-excel-fesod-sheet-spring-boot-starter](omega-excel-fesod-sheet-spring-boot-starter/README.md) | `jar` | Fesod Sheet 实现：导出、导入、转换器、校验、MVC 集成与 `ExcelUtil` |

## 功能特性

- **声明式导出**：在 Controller 方法上标注 `@ExcelResponse`，自动设置响应头并写出 Excel 文件。
- **声明式导入**：在 Controller 参数上标注 `@RequestExcelData`，将上传的 Excel 解析为 `List<T>`。
- **多 Sheet 与样式**：支持多 Sheet 导出、随机/固定密码、自动列宽，以及自定义 `WriteHandler` 与 `Converter`。
- **内置转换器**：自动处理 `BaseEnum`（按描述转换）、大数值（超过 15 位转字符串）与 `List`（逗号分隔）。
- **Bean Validation 校验**：导入时使用 Jakarta Validation 校验每一行，并收集行号与错误信息。
- **工具类与错误码**：提供 `ExcelUtil.export` 编程式导出和 `ExcelErrorCode` 错误码。

## 环境要求

- Java 21
- Spring Boot 3.3.x
- Spring MVC Servlet 环境（`spring-webmvc` 与 `jakarta.servlet-api`）
- Fesod Sheet（`org.apache.fesod:fesod-sheet`，由实现模块传递引入）
- Maven 3.9+

## 引入依赖

聚合模块坐标为 `com.lcsk42:omega-excel-spring-boot-starter:1.0.0`（`packaging=pom`）。请依赖具体实现模块：

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-excel-fesod-sheet-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

引入实现模块后自动配置生效，无需手动添加 `@Enable*` 注解。示例：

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

更多注解属性、多 Sheet 导出、导入校验、转换器行为与扩展方式请参阅 [omega-excel-fesod-sheet-spring-boot-starter 文档](omega-excel-fesod-sheet-spring-boot-starter/README.md)。

## 相关文档

- [omega-excel-fesod-sheet-spring-boot-starter](omega-excel-fesod-sheet-spring-boot-starter/README.md)
- [项目根 README](../README.md)
