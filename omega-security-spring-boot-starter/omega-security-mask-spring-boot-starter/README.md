# omega-security-mask-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Jackson 的 JSON 字段脱敏组件，通过 `@JsonMask` 注解与 `MaskType` / `MaskStrategy` 对敏感字符串字段脱敏。

## 简介

`omega-security-mask-spring-boot-starter` 提供 `@JsonMask` 注解、内置脱敏类型 `MaskType`、脱敏策略接口 `MaskStrategy` 与上下文感知序列化器 `JsonMaskSerializer`。注解通过 `@JacksonAnnotationsInside` 与 `@JsonSerialize(using = JsonMaskSerializer.class)` 组合，Jackson 在序列化标注字段时自动执行脱敏。

本模块**不提供自动配置类**，也没有 `framework.security.*` 配置项；添加依赖后即可在实体或 VO 字段上使用 `@JsonMask`。模块依赖 `omega-json-jackson-spring-boot-starter`，可通过传递依赖使用 Jackson。

## 功能特性

- `@JsonMask` 仅作用于 `String` 字段；非字符串字段即使添加注解也会回退为默认序列化行为。
- 内置 8 种脱敏类型：自定义、手机号、邮箱、身份证号、车牌、银行卡、中文姓名、密码。
- 支持 `left`、`right` 指定保留位数，`character` 指定脱敏符号。
- 支持通过 `strategy` 指定自定义 `MaskStrategy` 实现；`strategy` 优先级高于 `value`。
- 经 `@JsonMask` 序列化时，空白字符串输出为空字符串；`left + right` 不小于原字符串长度时返回原字符串。
- 自定义策略从 Spring 容器（`ApplicationContextHolder`）解析，可作为 Bean 使用其他依赖。

## 环境要求

- Java 21。
- Spring Boot 3.3.x。
- Jackson（由 `omega-json-jackson-spring-boot-starter` 传递引入）。
- 使用自定义 `MaskStrategy` Bean 时需要 Spring 容器与 `ApplicationContextHolder`（由 `omega-core` 提供）。

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-security-mask-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

版本来自 `${revision}`（当前 `1.0.0`）；已使用 `omega-bom-spring-boot-starter` 时可省略版本。

## 快速开始

在需要脱敏的 `String` 字段上添加 `@JsonMask`：

```java
@Getter
@Setter
public class UserView {

    @JsonMask(MaskType.MOBILE_PHONE)
    private String phone;

    @JsonMask(MaskType.EMAIL)
    private String email;

    @JsonMask(MaskType.ID_CARD)
    private String idCard;

    @JsonMask(MaskType.PASSWORD)
    private String password;

    @JsonMask(value = MaskType.CUSTOM, left = 2, right = 2, character = '#')
    private String code;

    private String plain;
}
```

当 Controller 返回该对象时，Spring MVC 使用 Jackson 序列化即可得到脱敏结果：

```json
{
  "phone": "135****2210",
  "email": "a****@example.com",
  "idCard": "1***************34",
  "password": "******",
  "code": "12#45",
  "plain": "visible"
}
```

## 使用示例

### `@JsonMask` 注解属性

| 属性 | 类型 / 默认值 | 说明 |
| --- | --- | --- |
| `value` | `MaskType` / `CUSTOM` | 脱敏类型。 |
| `strategy` | `Class<? extends MaskStrategy>` / `MaskStrategy.class` | 自定义脱敏策略；非默认值时优先于 `value`。 |
| `left` | `int` / `0` | 左侧保留位数，供 `MaskType.CUSTOM` 与自定义策略使用。 |
| `right` | `int` / `0` | 右侧保留位数，供 `MaskType.CUSTOM` 与自定义策略使用。 |
| `character` | `char` / `*` | 脱敏替换字符。 |

### 内置脱敏类型 `MaskType`

`MaskType` 实现了 `MaskStrategy` 接口，各枚举值的实际规则如下：

| 类型 | 规则 | 示例 |
| --- | --- | --- |
| `CUSTOM` | 按注解的 `left`、`right` 保留左右字符，中间用 `character` 替换。 | `12345`（left=2, right=2, character=`#`）→ `12#45` |
| `MOBILE_PHONE` | 保留前 3 位和后 4 位。 | `13512342210` → `135****2210` |
| `EMAIL` | 对 `@` 前的本地部分保留前 1 位并脱敏其余字符，域名不变；不含 `@` 或为空时原样返回。 | `alice@example.com` → `a****@example.com` |
| `ID_CARD` | 保留前 1 位和后 2 位。 | 18 位身份证号 `110101199001011234` → `1***************34` |
| `CAR_LICENSE` | 保留前 3 位和后 1 位。 | `苏D40000` → `苏D4***0` |
| `BANK_CARD` | 去除空白后保留前 4 位，后置保留位数取卡号长度除以 4 的余数（余数为 0 时保留 4 位），并按每 4 位插入空格。 | `12342222333344446789` → `1234 **** **** **** 6789` |
| `CHINESE_NAME` | 只保留第 1 个字符。 | `张三丰` → `张**` |
| `PASSWORD` | 始终返回固定字符串 `******`，忽略输入内容与 `character` 等参数。 | `secret` → `******` |

通用规则（直接调用 `MaskType` 方法时）：空字符串返回原值；`left` 或 `right` 为负数抛出 `IllegalArgumentException`；当 `left + right >= 原字符串长度` 时原样返回（`PASSWORD` 除外，始终返回 `******`）。

### 自定义脱敏策略

实现 `MaskStrategy` 并注册为 Spring Bean：

```java
@Component
public class ReverseMaskStrategy implements MaskStrategy {

    @Override
    public String mask(String originalString, char maskingChar, int leftVisibleLen,
            int rightVisibleLen) {
        return new StringBuilder(originalString).reverse().toString();
    }
}
```

在字段上通过 `strategy` 指定：

```java
@JsonMask(strategy = ReverseMaskStrategy.class, left = 1, right = 1, character = '#')
private String value;
```

序列化时 `JsonMaskSerializer` 会从 `ApplicationContextHolder` 获取 `ReverseMaskStrategy` Bean，并将注解上的 `character`、`left`、`right` 一并传入。`MaskStrategy` 还提供使用默认 `*` 的三参数 `mask` 默认方法及 `handler` 辅助方法可供复用。

### 序列化器行为

- `JsonMaskSerializer` 继承 `JsonSerializer<String>` 并实现 `ContextualSerializer`，根据字段上的 `@JsonMask`（或上下文注解）创建针对性序列化器。
- 字段值为 `null` 时由 Jackson 按空值处理；`StringUtils.isBlank` 为 `true` 时输出空字符串 `""`。
- 字段类型不是 `String` 时回退为 Jackson 默认值序列化器。
- 除 Spring Boot 自动配置的 `ObjectMapper` 外，直接使用普通 `ObjectMapper` 序列化同样会触发 `@JsonMask`。

## 配置项

本模块**没有配置项**，也**没有自动配置类**（`resources` 下不存在 `AutoConfiguration.imports`）。所有行为均由字段上的 `@JsonMask` 注解及其属性决定。

## 扩展与自定义

- **自定义策略**：实现 `MaskStrategy` 并注册为 Spring Bean，通过 `@JsonMask(strategy = ...)` 引用；可用于统一企业脱敏规则或接入外部脱敏服务。
- **复用内置规则**：可直接在业务代码中调用 `MaskType.MOBILE_PHONE.mask(value, '*', 0, 0)` 等枚举方法进行非 JSON 场景的脱敏。
- **注意**：`@JsonMask` 的 `Target` 为 `ElementType.FIELD`，仅支持字段；且只有 `String` 类型字段会被脱敏。

## 相关文档

- [项目总览](../../README.md)
- [omega-security-spring-boot-starter 聚合模块](../README.md)
- [omega-security-xss-spring-boot-starter XSS 过滤](../omega-security-xss-spring-boot-starter/README.md)
