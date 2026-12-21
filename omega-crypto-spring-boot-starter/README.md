# omega-crypto-spring-boot-starter

[English](README.en.md) | 简体中文

> Omega 加解密聚合模块，统一管理核心加解密能力与 API 接口加解密模块。

## 简介

`omega-crypto-spring-boot-starter` 是 Omega Starter 体系中的加解密聚合模块，打包方式为 `pom`，本身不包含 Java 代码或自动配置。它聚合了核心加解密模块与 API 接口加解密模块，并作为二者的父模块统一构建。

业务项目请按需引入具体子模块，而不要将本聚合模块作为依赖引入。

## 模块组成

| 模块 | 打包方式 | 说明 |
| --- | --- | --- |
| [omega-crypto-core-spring-boot-starter](./omega-crypto-core-spring-boot-starter/README.md) | jar | 加解密核心模块：`CryptoProcessor`（AES、RSA、Base64）、`CryptoContext`、`Algorithm` 与 `CryptoUtil`；不包含自动配置与配置属性 |
| [omega-crypto-api-spring-boot-starter](./omega-crypto-api-spring-boot-starter/README.md) | jar | API 接口加解密模块：`@ApiEncrypt` 注解、请求解密/响应加密过滤器、包装器及自动配置；依赖核心模块与 `omega-web-spring-boot-starter` |

## 环境要求

- Java 21
- Maven 3.x
- Spring Boot 3.3.x（由 `omega-dependencies` 统一管理，当前构建版本为 3.3.13）
- API 加解密子模块需要 Servlet Web（Spring MVC）应用环境，`omega-web-spring-boot-starter` 会传递引入 `spring-boot-starter-web`

## 引入依赖

本模块 `packaging=pom`，不能直接作为 jar 依赖引入：

```xml
<!-- 仅需加解密工具与处理器时引入核心模块 -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-crypto-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- 需要 API 请求解密/响应加密时引入 API 模块（会传递引入核心模块与 omega-web） -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-crypto-api-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

如需统一管理 Omega 模块版本，也可以先导入 `omega-bom-spring-boot-starter`（版本同为 `1.0.0`）。

## 快速开始

### 核心加解密能力

`omega-crypto-core-spring-boot-starter` 是纯类库，无自动配置，直接实例化处理器即可：

```java
CryptoContext context = CryptoContext.create();
context.setPassword(CryptoUtil.generateAesKey(32));

CryptoProcessor processor = new AesProcessor(context);
String ciphertext = processor.encrypt("hello omega");
String plaintext = processor.decrypt(ciphertext);
```

### API 接口加解密

`omega-crypto-api-spring-boot-starter` 的自动配置默认启用。在 `application.yml` 中配置 RSA 密钥后，在控制器方法上添加 `@ApiEncrypt` 即可加密响应；携带配置请求头的 PUT/POST 请求会自动解密请求体：

```yaml
framework:
  crypto:
    api-crypto:
      enabled: true
      secret-key-header: X-Api-Crypto
      public-key: your-base64-x509-public-key
      private-key: your-base64-pkcs8-private-key
```

```java
@ApiEncrypt
@PostMapping("/api/demo")
public Map<String, Object> demo(@RequestBody Map<String, Object> body) {
    return Map.of("received", body);
}
```

完整的算法说明、交互协议与配置项请分别参阅两个子模块文档。

## 相关文档

- [项目根 README](../README.md)
- [加解密核心模块](./omega-crypto-core-spring-boot-starter/README.md)
- [API 接口加解密模块](./omega-crypto-api-spring-boot-starter/README.md)
