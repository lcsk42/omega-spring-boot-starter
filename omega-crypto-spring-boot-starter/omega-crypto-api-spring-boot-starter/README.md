# omega-crypto-api-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 `@ApiEncrypt` 与 Servlet 过滤器的 API 请求解密、响应加密自动配置，采用 RSA + AES 混合加密。

## 简介

`omega-crypto-api-spring-boot-starter` 为 Spring MVC 接口提供透明的请求体解密与响应体加密能力：

- 自动配置类 `ApiCryptoAutoConfiguration` 注册 `ApiCryptoFilter` 到 `/*`，默认启用；
- 对携带密钥请求头的 PUT/POST 请求，使用 RSA 私钥解密请求头中的 AES 密钥，再 AES 解密请求体；
- 对标注 `@ApiEncrypt`（默认 `response = true`）的控制器方法，使用新的随机 AES 密钥加密响应体，并用 RSA 公钥加密该 AES 密钥后写入响应头。

模块依赖 `omega-crypto-core-spring-boot-starter`（加密算法与工具）和 `omega-web-spring-boot-starter`（Spring MVC Web 环境）。

## 功能特性

- 自动配置无需手动启用：当 `framework.crypto.api-crypto.enabled` 未配置或为 `true` 时生效，设置为 `false` 可关闭。
- `@ApiEncrypt` 方法级注解，控制响应是否加密（默认加密）。
- `ApiCryptoFilter` 统一处理请求解密与响应加密，过滤器顺序为 `Ordered.HIGHEST_PRECEDENCE + 100`，匹配 `/*`，仅处理 `DispatcherType.REQUEST`。
- `RequestBodyDecryptWrapper`：解密 PUT/POST 请求体，对下游暴露 JSON 输入流与正确的 `Content-Length`。
- `ResponseBodyEncryptWrapper`：缓存响应内容，生成随机 AES 密钥加密响应体，并设置密钥响应头与 CORS 响应头。
- 支持通过 `secret-key-header` 自定义请求/响应密钥头名称。

## 环境要求

- Java 21
- Maven 3.x
- Spring Boot 3.3.x（由 `omega-dependencies` 统一管理，当前构建版本为 3.3.13）
- Servlet Web（Spring MVC）应用环境；模块传递依赖 `omega-web-spring-boot-starter`，后者引入 `spring-boot-starter-web`

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-crypto-api-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

该依赖会传递引入 `omega-crypto-core-spring-boot-starter` 与 `omega-web-spring-boot-starter`。

## 快速开始

### 1. 生成并配置 RSA 密钥

可使用核心模块的 `CryptoUtil.generateRsaKeyPair()` 生成 2048 位密钥对（返回 `Pair<公钥, 私钥>`，均为 Base64 编码）：

```java
Pair<String, String> keyPair = CryptoUtil.generateRsaKeyPair();
String publicKey = keyPair.getLeft();   // X.509 公钥
String privateKey = keyPair.getRight(); // PKCS#8 私钥
```

- `private-key`：服务端用于解密请求头中的 AES 密钥；客户端需使用与之配对的公钥执行 RSA 加密。
- `public-key`：服务端用于加密响应头中的 AES 密钥；客户端需使用与之配对的私钥执行 RSA 解密。

### 2. 配置 application.yml

```yaml
framework:
  crypto:
    api-crypto:
      enabled: true
      secret-key-header: X-Api-Crypto
      # RSA 公钥（Base64，X.509），用于加密响应 AES 密钥
      public-key: your-base64-x509-public-key
      # RSA 私钥（Base64，PKCS#8），用于解密请求头中的 AES 密钥
      private-key: your-base64-pkcs8-private-key
```

自动配置类 `ApiCryptoAutoConfiguration` 已注册在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中，引入依赖后自动生效；上述四个属性均非自动配置生效的必需条件，但执行对应加解密时需要提供有效密钥。

### 3. 在控制器方法上使用 @ApiEncrypt

```java
import com.lcsk42.frameworks.starter.crypto.api.annotation.ApiEncrypt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/demo")
public class DemoController {

    @ApiEncrypt
    @PostMapping("/echo")
    public Map<String, Object> echo(@RequestBody Map<String, Object> body) {
        return Map.of("received", body);
    }
}
```

### 4. 客户端调用约定

请求（PUT/POST）：

1. 客户端生成 AES 密钥（`CryptoUtil` 要求 16/24/32 个字符，通常为 32 字符）。
2. 对 AES 密钥做 Base64 编码，再使用与服务端 `private-key` 配对的 RSA 公钥加密，将密文 Base64 字符串放入 `secret-key-header`（默认 `X-Api-Crypto`）请求头。
3. 使用该 AES 密钥通过 `CryptoUtil.encryptAes(body, aesKey)` 加密 JSON 请求体（使用默认 IV `1234567890123456`），以密文作为请求体发送。

服务端 `RequestBodyDecryptWrapper` 会读取请求头，使用 `private-key` RSA 解密后 Base64 解码得到 AES 密钥，再用 AES 解密请求体，并以 `application/json` 内容类型暴露给后续控制器。

响应（仅当处理方法标注 `@ApiEncrypt` 且 `response()` 为 `true`）：

1. 服务端生成 32 个字符的随机 AES 密钥，Base64 编码后使用 `public-key` 做 RSA 加密，写入响应头 `secret-key-header`，同时设置 `Access-Control-Expose-Headers: <secret-key-header>`、`Access-Control-Allow-Origin: *`、`Access-Control-Allow-Methods: *`。
2. 服务端使用该 AES 密钥对响应体加密（`CryptoUtil` 默认 IV），输出 Base64 密文；原响应 `Content-Type` 非空时会保留。
3. 客户端使用与 `public-key` 配对的 RSA 私钥解密响应头，Base64 解码得到 AES 密钥，再用 AES 解密响应体。

## 使用示例

### 控制响应是否加密

`@ApiEncrypt` 仅可标注在方法上，`response()` 默认为 `true`：

```java
// 请求体解密 + 响应体加密
@ApiEncrypt
@PostMapping("/create")
public Map<String, Object> create(@RequestBody Map<String, Object> request) {
    return Map.of("id", 1001);
}

// 请求体仍会在携带密钥头的 POST/PUT 请求中解密，但响应不加密
@ApiEncrypt(response = false)
@PostMapping("/query")
public Map<String, Object> query(@RequestBody Map<String, Object> request) {
    return Map.of("status", "ok");
}
```

注意：请求解密不以 `@ApiEncrypt` 为前提。`ApiCryptoFilter` 对所有匹配 `/*` 的 PUT/POST 请求，只要 `secret-key-header` 请求头非空就会包装并解密请求体；未标注 `@ApiEncrypt` 或 `response = false` 时仅跳过响应加密。

### 包装器说明

- `RequestBodyDecryptWrapper` 继承 `HttpServletRequestWrapper`，构造时解密请求体并保存字节数组，覆写 `getInputStream`、`getReader`、`getContentLength`、`getContentLengthLong` 与 `getContentType`（固定返回 `application/json`）。解密使用 `CryptoUtil.decryptRsa` + `decodeBase64` 获取 AES 密钥，再调用 `CryptoUtil.decryptAes`。
- `ResponseBodyEncryptWrapper` 继承 `HttpServletResponseWrapper`，将输出缓存到内存，提供 `getResponseData()`、`getContent()` 与 `getEncryptContent(response, publicKey, secretKeyHeader)`。`getEncryptContent` 生成 32 字符 AES 密钥、设置响应头并返回 AES 加密后的内容。

## 配置项

前缀：`framework.crypto.api-crypto`

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.crypto.api-crypto.enabled` | `Boolean` | `true`（未配置时自动配置生效） | 自动配置开关，设置为 `false` 时不注册 `ApiCryptoFilter` |
| `framework.crypto.api-crypto.secret-key-header` | `String` | `X-Api-Crypto` | 请求/响应密钥头名称；请求头携带 RSA 加密后的 AES 密钥，响应头返回同样格式的新 AES 密钥 |
| `framework.crypto.api-crypto.public-key` | `String` | 无 | RSA 公钥（Base64，X.509），用于加密响应中的 AES 密钥；未配置或为空时执行响应加密会抛出 `IllegalArgumentException` |
| `framework.crypto.api-crypto.private-key` | `String` | 无 | RSA 私钥（Base64，PKCS#8），用于解密请求头中的 AES 密钥；未配置或为空时处理携带密钥头的 PUT/POST 请求会抛出 `IllegalArgumentException` |

本模块没有 `default-*.yml`，默认值定义在 `ApiCryptoProperties` 与 `@ConditionalOnProperty` 注解中。

## 扩展与自定义

- 需要调整过滤器顺序、匹配路径或自行注册过滤逻辑时，可设置 `framework.crypto.api-crypto.enabled=false` 关闭自动配置，再注册自己的 `FilterRegistrationBean<ApiCryptoFilter>` 或自定义 `Filter`。自动配置的 `FilterRegistrationBean` 未使用 `@ConditionalOnMissingBean`。
- `RequestBodyDecryptWrapper` 与 `ResponseBodyEncryptWrapper` 均为公开类，可在自定义过滤器或测试中直接复用。
- 响应加密依赖 `WebUtil.getHandlerMethod(request)` 通过 `requestMappingHandlerMapping` 解析处理方法并读取 `@ApiEncrypt`；若请求未匹配到 `HandlerMethod` 或解析异常，则不进行响应加密。该机制要求 Spring MVC 环境。
- 请求解密固定使用 `CryptoUtil` 的默认 IV（`1234567890123456`）与 `AES/CBC/PKCS5Padding`；如需自定义协议（例如动态 IV、不同填充模式），应关闭自动配置并基于 `CryptoUtil` 实现自定义过滤器与客户端约定。
- 安全提示：请妥善保管 RSA 私钥与加密密钥，不要在源码或公开配置中硬编码生产密钥；`@ApiEncrypt` 仅控制响应加密，如仅需请求解密，可让客户端始终携带密钥头并避免标注该注解或设置 `response = false`。

## 相关文档

- [项目根 README](../../README.md)
- [加解密聚合模块](../README.md)
- [加解密核心模块](../omega-crypto-core-spring-boot-starter/README.md)
- [Web 模块](../../omega-web-spring-boot-starter/README.md)
