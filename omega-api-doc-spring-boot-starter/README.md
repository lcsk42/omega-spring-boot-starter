# omega-api-doc-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega API 文档模块，基于 Knife4j 与 springdoc 提供开箱即用的 OpenAPI 3 文档默认配置、安全方案注入、接口分组工具与 `BaseEnum` 枚举文档增强。

## 简介

`omega-api-doc-spring-boot-starter` 依赖 `knife4j-openapi3-jakarta-spring-boot-starter`（项目统一管理版本 4.5.0）以及 `omega-core`、`omega-convention`，面向 Spring MVC 应用提供接口文档自动配置。

自动配置类 `ApiDocAutoConfiguration` 登记在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中，并使用 `@AutoConfiguration(before = SpringDocConfiguration.class)` 确保在 springdoc 之前加载。引入依赖后即可通过 `/doc.html`（Knife4j UI）与 `/swagger-ui.html`（springdoc UI）访问接口文档，无需手动开启。模块不会添加 `@EnableWebMvc`，不会覆盖业务应用的 Spring MVC 配置。

## 功能特性

- 内置 `springdoc`、`knife4j` 默认配置，默认启用 Knife4j 增强与 Swagger UI，并注册 `/doc.html`、`/webjars/**`、`/favicon.ico` 静态资源映射。
- 自动构建 `OpenAPI` 元信息 Bean，标题包含激活的 profile 与服务名称，支持联系人与许可协议配置。
- 支持通过 `framework.api-doc.components` 配置安全方案（如 Bearer Token），并自动将其注入全局与每个接口的 `SecurityRequirement`。
- 自定义 `OpenApiHandler` 接管 `OpenAPIService`，增强标签解析：当 Javadoc 可用时优先使用控制器类 Javadoc 首行作为自动标签名。
- `BaseEnumParameterHandler` 为实现了 `BaseEnum` 的请求参数与模型属性生成准确的枚举值列表、类型/格式与中文描述展示。
- `ApiDocUtil` 提供 `GroupedOpenApi` 分组构建、枚举值类型/格式解析、`@RestController` 检测与枚举描述映射等工具方法。

## 环境要求

- Java 21
- Spring Boot 3.3.x（项目基于 Spring Boot 3.3.13）
- Servlet Web 应用（使用 `omega-web-spring-boot-starter` 时本模块会被自动传递引入）
- Knife4j 4.5.0（由本模块传递引入）

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-api-doc-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

本模块传递引入 `omega-core-spring-boot-starter`、`omega-convention-spring-boot-starter`、`knife4j-openapi3-jakarta-spring-boot-starter`、`commons-collections4` 与 `commons-io`。单独使用本模块时，请确保业务工程本身是 Spring MVC Web 应用（具备 `spring-boot-starter-web`）。

## 快速开始

引入依赖后自动生效。可在 `application.yml` 中配置文档元信息与安全方案：

```yaml
framework:
  api-doc:
    name: Omega Demo
    version: 1.0.0
    description: Omega 示例服务接口文档
    contact:
      name: Omega Team
      email: team@example.com
    license:
      name: MIT
    components:
      security-schemes:
        bearerAuth:
          type: HTTP
          scheme: bearer
          bearer-format: JWT
```

启动应用后访问：

- Knife4j 文档界面：`/doc.html`
- springdoc Swagger UI：`/swagger-ui.html`
- OpenAPI JSON：`/v3/api-docs`

## 使用示例

### 文档元信息与安全要求

`openApi` Bean（带 `@ConditionalOnMissingBean`）会按以下规则生成 `OpenAPI.info`：

- 标题依次拼接：激活 profile 列表（如 `[dev,prod]`，仅当存在激活 profile 时添加）、空格、`framework.api-doc.name`（非空时添加）、空格、固定文本 `API 文档`。例如激活 `dev` 且 `name=Omega` 时标题为 `[dev] Omega API 文档`。
- `version` 与 `description` 直接写入 `Info`。
- 配置了 `contact` / `license` 时，对应写入 `Contact`（`name`、`email`、`url`）与 `License`（`name`、`url`）。
- 当 `components.security-schemes` 非空时，会把所有安全方案名称加入全局 `OpenAPI.security`；同时 `GlobalOpenApiCustomizer` 会为文档中的每个操作追加相同的 `SecurityRequirement`，使所有接口在文档中默认展示鉴权要求。

### 接口分组

使用 `ApiDocUtil.buildGroupedOpenApi` 声明 springdoc 的 `GroupedOpenApi` Bean：

```java
import com.lcsk42.frameworks.starter.apidoc.util.ApiDocUtil;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ApiDocGroupConfiguration {

    @Bean
    public GroupedOpenApi userApi() {
        return ApiDocUtil.buildGroupedOpenApi("user", "用户接口", "/api/users/**");
    }

    @Bean
    public GroupedOpenApi adminApi() {
        // 分组名与显示名相同
        return ApiDocUtil.buildGroupedOpenApi("admin", "/api/admin/**");
    }
}
```

`ApiDocUtil` 其它工具方法：

| 方法 | 说明 |
| --- | --- |
| `buildGroupedOpenApi(String group, String... pathsToMatch)` | 以 `group` 同时作为显示名构建 `GroupedOpenApi` |
| `buildGroupedOpenApi(String group, String displayName, String... pathsToMatch)` | 指定分组名、显示名与路径匹配规则 |
| `getEnumValueTypeAsString(Class<?> enumClass)` | 根据 `BaseEnum<T>` 泛型参数解析 OpenAPI 类型：`Integer` → `integer`、`Long` → `long`、`Double` → `number`，其余为 `string` |
| `resolveFormat(String enumValueType)` | 将类型映射为格式：`integer` → `int32`、`long` → `int64`、`number` → `double`，其余原样返回 |
| `hasRestControllerAnnotation(Class<?> clazz)` | 检查类或其父类是否带有 `@RestController` |
| `getDescMap(Class<?> enumClass)` | 按枚举声明顺序返回 `value` 到 `description` 的有序映射 |

### BaseEnum 枚举文档增强

实现 `BaseEnum` 的枚举会被 `BaseEnumParameterHandler`（同时实现 `ParameterCustomizer` 与 `PropertyCustomizer`）自动增强：

```java
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;

public enum OrderStatus implements BaseEnum<Integer> {
    CREATED(0, "已创建"),
    PAID(1, "已支付");

    private final Integer value;
    private final String description;

    OrderStatus(Integer value, String description) {
        this.value = value;
        this.description = description;
    }

    @Override
    public Integer getValue() {
        return value;
    }

    @Override
    public String getDescription() {
        return description;
    }
}
```

在接口中使用该枚举作为查询参数或请求/响应模型字段后，文档会展示：

- `enum` 列表为各枚举常量的 `getValue().toString()`，例如 `["0", "1"]`。
- `type` 与 `format` 由 `BaseEnum<T>` 的泛型值类型推导（如 `integer` / `int32`）。
- 描述末尾追加红色 HTML 片段（`<span style='color:red'>...`）展示“值=描述”映射；参数描述中已包含 `color:red` 时跳过重复追加。
- 模型属性为 `List<Enum>` 等集合类型时同样支持识别其元素类型。

### 自定义 OpenAPI

如需完全控制文档内容，可声明自己的 `OpenAPI` Bean 或 `GlobalOpenApiCustomizer` Bean，自动配置提供的默认 Bean 会因 `@ConditionalOnMissingBean` 而跳过。也可以直接覆盖 `springdoc.*` 与 `knife4j.*` 属性：

```yaml
springdoc:
  swagger-ui:
    enabled: false
  api-docs:
    enabled: true
```

## 配置项

### framework.api-doc

`ApiDocProperties` 绑定前缀 `framework.api-doc`：

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.api-doc.components` | `io.swagger.v3.oas.models.Components` | 无 | OpenAPI 组件配置；配置 `security-schemes` 时会自动添加全局与操作级鉴权要求 |
| `framework.api-doc.name` | `String` | 无 | 服务名称，追加到文档标题中 |
| `framework.api-doc.description` | `String` | 无 | 文档描述 |
| `framework.api-doc.version` | `String` | 无 | 文档版本 |
| `framework.api-doc.contact.name` | `String` | 无 | 联系人名称 |
| `framework.api-doc.contact.email` | `String` | 无 | 联系人邮箱 |
| `framework.api-doc.contact.url` | `String` | 无 | 联系人链接 |
| `framework.api-doc.license.name` | `String` | 无 | 许可协议名称 |
| `framework.api-doc.license.url` | `String` | 无 | 许可协议链接 |
| `framework.api-doc.id` | `String` | 无 | 预留字段，当前自动配置未读取 |
| `framework.api-doc.url` | `String` | 无 | 预留字段，当前自动配置未读取 |
| `framework.api-doc.base-package` | `String` | 无 | 预留字段，当前自动配置未读取 |
| `framework.api-doc.production` | `boolean` | `false` | 预留字段，当前自动配置未读取 |

### 内置默认 YAML（可覆盖）

`default-api-doc.yml` 提供以下 springdoc 与 Knife4j 默认值：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `springdoc.swagger-ui.enabled` | `true` | 启用 Swagger UI |
| `springdoc.swagger-ui.path` | `/swagger-ui.html` | Swagger UI 访问路径 |
| `springdoc.swagger-ui.tags-sorter` | `alpha` | 标签按字母排序 |
| `springdoc.swagger-ui.operations-sorter` | `alpha` | 操作按字母排序 |
| `springdoc.swagger-ui.show-extensions` | `true` | 展示扩展字段 |
| `springdoc.api-docs.enabled` | `${springdoc.swagger-ui.enabled}` | 默认跟随 Swagger UI 开关 |
| `springdoc.api-docs.path` | `/v3/api-docs` | OpenAPI 描述路径 |
| `knife4j.enable` | `true` | 启用 Knife4j 增强 |

## 扩展与自定义

- 覆盖 `OpenAPI`：声明自定义 `OpenAPI` Bean 替代自动构建的元信息；注意 `GlobalOpenApiCustomizer` 仍会根据 `framework.api-doc.components.security-schemes` 为接口追加鉴权要求。
- 覆盖 `GlobalOpenApiCustomizer`：声明同类型 Bean 可替换默认的全局鉴权注入逻辑。
- 替换文档构建服务：`ApiDocAutoConfiguration` 注册了 `OpenAPIService` 类型的自定义 `OpenApiHandler`；如需其它标签/Operation 生成策略，可排除本自动配置后注册自定义 `OpenAPIService`，或借助 springdoc 定制器调整。
- 静态资源：自动配置通过 `WebMvcConfigurer` 注册了 `/favicon.ico`、`/doc.html`、`/webjars/**` 映射，其中 `/webjars/**` 设置了 5 小时公共缓存；如有冲突可调整或排除本自动配置。
- 枚举参数处理：`BaseEnumParameterHandler` 作为 Bean 同时被 springdoc 识别为参数与属性定制器，无需额外注册。

## 相关文档

- [项目根 README](../README.md)
- [Web 模块 omega-web-spring-boot-starter](../omega-web-spring-boot-starter/README.md)
- [工程规约模块 omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.md)
- [JSON 模块 omega-json-spring-boot-starter](../omega-json-spring-boot-starter/README.md)
