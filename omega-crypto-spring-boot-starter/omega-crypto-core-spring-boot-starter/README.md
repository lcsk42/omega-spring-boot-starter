# omega-crypto-core-spring-boot-starter

[English](README.en.md) | 简体中文

> 加解密核心模块，提供 AES、RSA、Base64 处理器、上下文模型与 `CryptoUtil` 工具类。

## 简介

`omega-crypto-core-spring-boot-starter` 是 Omega 的加解密核心模块，提供与 Spring Web 无关的纯 Java 加解密能力：

- `CryptoProcessor` 接口及抽象基类 `AbstractCryptoProcessor`；
- AES、RSA、Base64 三种处理器实现；
- `CryptoContext` 上下文与 `Algorithm` 算法枚举；
- `CryptoUtil` 静态工具类，提供 Base64、AES、RSA 加解密及密钥/IV 生成方法。

本模块**不包含自动配置类与配置属性**，也不要求手动启用任何开关；直接通过 Java API 实例化处理器或调用工具类即可使用。

## 功能特性

- **AES**：`AesProcessor` 使用 `AES/CBC/PKCS5Padding`，密文采用 Base64 编码，密钥长度要求为 16、24 或 32 个字符。
- **RSA**：`RsaProcessor` 使用 RSA 公钥加密、私钥解密，支持生成 2048 位密钥对（公钥 X.509、私钥 PKCS#8，均为 Base64 字符串）。
- **Base64**：`Base64Processor` 对 UTF-8 字符串进行 Base64 编码与解码。
- **统一上下文**：`CryptoContext` 承载算法、处理器类型、对称密钥及 RSA 公私钥配置。
- **算法枚举**：`Algorithm` 将 `AES`、`RSA`、`BASE64` 映射到对应处理器类。
- **工具方法**：`CryptoUtil` 提供密钥与 IV 生成、Base64 编解码以及带默认 IV 或自定义 IV 的 AES/RSA 操作。

## 环境要求

- Java 21
- Maven 3.x
- Spring Boot 3.3.x（由 `omega-dependencies` 统一管理，当前构建版本为 3.3.13）
- 模块依赖 `omega-core-spring-boot-starter`

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-crypto-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

### AES 加解密

```java
import com.lcsk42.frameworks.starter.crypto.core.context.CryptoContext;
import com.lcsk42.frameworks.starter.crypto.core.processor.CryptoProcessor;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.AesProcessor;
import com.lcsk42.frameworks.starter.crypto.core.util.CryptoUtil;

CryptoContext context = CryptoContext.create();
context.setPassword(CryptoUtil.generateAesKey(32)); // 16/24/32 字符密钥

CryptoProcessor processor = new AesProcessor(context);
String ciphertext = processor.encrypt("hello omega");
String plaintext = processor.decrypt(ciphertext);
```

### RSA 加解密

```java
import com.lcsk42.frameworks.starter.crypto.core.context.CryptoContext;
import com.lcsk42.frameworks.starter.crypto.core.processor.CryptoProcessor;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.RsaProcessor;
import com.lcsk42.frameworks.starter.crypto.core.util.CryptoUtil;
import org.apache.commons.lang3.tuple.Pair;

Pair<String, String> keyPair = CryptoUtil.generateRsaKeyPair();
// keyPair.getLeft() 为公钥，keyPair.getRight() 为私钥

CryptoContext context = CryptoContext.create();
context.setPublicKey(keyPair.getLeft());
context.setPrivateKey(keyPair.getRight());

CryptoProcessor processor = new RsaProcessor(context);
String ciphertext = processor.encrypt("hello rsa");
String plaintext = processor.decrypt(ciphertext);
```

### Base64 编解码

```java
import com.lcsk42.frameworks.starter.crypto.core.context.CryptoContext;
import com.lcsk42.frameworks.starter.crypto.core.processor.CryptoProcessor;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.Base64Processor;

CryptoProcessor processor = new Base64Processor(CryptoContext.create());
String encoded = processor.encrypt("hello");   // aGVsbG8=
String decoded = processor.decrypt(encoded);   // hello
```

## 使用示例

### 直接使用 CryptoUtil

```java
import com.lcsk42.frameworks.starter.crypto.core.util.CryptoUtil;
import org.apache.commons.lang3.tuple.Pair;

// Base64（UTF-8）
String encoded = CryptoUtil.encodeBase64("hello omega");
String decoded = CryptoUtil.decodeBase64(encoded);

// AES：默认 32 字符密钥与 16 字符 IV
String aesKey = CryptoUtil.generateAesKey();
String iv = CryptoUtil.generateIVString();
String aesCipher = CryptoUtil.encryptAes("hello omega", aesKey, iv);
String aesPlain = CryptoUtil.decryptAes(aesCipher, aesKey, iv);

// RSA：生成密钥对并使用公钥加密、私钥解密
Pair<String, String> keyPair = CryptoUtil.generateRsaKeyPair();
String rsaCipher = CryptoUtil.encryptRsa("hello omega", keyPair.getLeft());
String rsaPlain = CryptoUtil.decryptRsa(rsaCipher, keyPair.getRight());
```

### CryptoUtil 方法说明

| 方法 | 说明 |
| --- | --- |
| `encodeBase64(String data)` | UTF-8 编码为 Base64；空字符串或空白输入返回空字符串 |
| `decodeBase64(String data)` | Base64 解码为 UTF-8 字符串；空白输入返回空字符串 |
| `generateAesKey()` | 生成 32 个字符的随机 AES 密钥 |
| `generateAesKey(int keySize)` | 生成指定长度（仅支持 16、24、32）的随机 AES 密钥 |
| `generateIVString()` | 生成 16 个字符的随机 IV 字符串 |
| `encryptAes(String data, String password)` | 使用默认 IV 加密，返回 Base64 密文 |
| `encryptAes(String data, String password, String iv)` | 使用指定 IV 加密，返回 Base64 密文 |
| `decryptAes(String data, String password)` | 使用默认 IV 解密 Base64 密文 |
| `decryptAes(String data, String password, String iv)` | 使用指定 IV 解密 Base64 密文 |
| `generateRsaKeyPair()` | 生成 2048 位 RSA 密钥对，返回 `Pair<公钥, 私钥>`（Base64） |
| `encryptRsa(String data, String publicKey)` | 使用 Base64 编码的 X.509 公钥加密，返回 Base64 密文 |
| `decryptRsa(String data, String privateKey)` | 使用 Base64 编码的 PKCS#8 私钥解密 Base64 密文 |

算法与参数说明：

- AES 转换为 `AES/CBC/PKCS5Padding`；不带 `iv` 参数的方法使用固定默认 IV `1234567890123456`；自定义 IV 时需保证 16 字节（UTF-8）长度。
- 生成的 AES 密钥由 `A-Z`、`a-z`、`0-9` 和 `!@#$%^&*()` 随机字符组成，并非 Base64 编码结果。
- RSA 使用 `Cipher.getInstance("RSA")`，密钥对长度固定为 2048 位；公钥按 `X509EncodedKeySpec` 解析，私钥按 `PKCS8EncodedKeySpec` 解析。

### 校验与错误处理

- AES 密钥为空时抛出 `IllegalArgumentException`（“AES 需要传入秘钥信息”）；长度不是 16/24/32 时抛出 `IllegalArgumentException`（“AES 秘钥长度要求为 16 位、24 位、32 位”）。
- `generateAesKey(int)` 长度不在 16/24/32 中时抛出 `IllegalArgumentException`（“AES 密钥长度要求为 16位、24位、32位”）。
- RSA 加解密传入空公钥/私钥时抛出 `IllegalArgumentException`（“RSA 需要传入公钥进行加密”/“RSA 需要传入私钥进行解密”）。
- AES、RSA 加解密过程中出现异常时记录错误日志并返回空字符串；`generateRsaKeyPair()` 失败时记录错误日志并返回 `Pair.of("", "")`。

### 上下文与算法枚举

`CryptoContext.create()` 创建上下文，支持以下属性：

| 属性 | 类型 | 说明 |
| --- | --- | --- |
| `algorithm` | `Algorithm` | 默认算法标识 |
| `processor` | `Class<? extends CryptoProcessor>` | 指定处理器类型；源码注释说明其优先级高于 `algorithm` |
| `password` | `String` | 对称加密算法（AES）密钥 |
| `publicKey` | `String` | 非对称加密公钥（RSA） |
| `privateKey` | `String` | 非对称加密私钥（RSA） |

`Algorithm` 枚举值：

| 枚举 | `getCryptoProcessor()` |
| --- | --- |
| `DEFAULT` | `null` |
| `AES` | `AesProcessor.class` |
| `RSA` | `RsaProcessor.class` |
| `BASE64` | `Base64Processor.class` |

`CryptoContext` 仅作为配置载体，核心模块未内置根据其属性自动创建处理器的工厂，调用方需自行实例化对应处理器。

## 配置项

本模块没有 Spring Boot 自动配置类或 `@ConfigurationProperties` 配置属性，不需要在 `application.yml` 中配置任何内容，也无需手动启用。所有能力均通过 Java API 使用。

## 扩展与自定义

- 实现 `CryptoProcessor` 接口，或继承 `AbstractCryptoProcessor` 并调用 `super(context)` 保存上下文，即可扩展新的加解密算法：

```java
import com.lcsk42.frameworks.starter.crypto.core.context.CryptoContext;
import com.lcsk42.frameworks.starter.crypto.core.processor.AbstractCryptoProcessor;

public class ReverseProcessor extends AbstractCryptoProcessor {

    public ReverseProcessor(CryptoContext context) {
        super(context);
    }

    @Override
    public String encrypt(String plaintext) {
        return new StringBuilder(plaintext).reverse().toString();
    }

    @Override
    public String decrypt(String ciphertext) {
        return new StringBuilder(ciphertext).reverse().toString();
    }
}
```

- 自定义处理器可在创建上下文后通过 `context.setProcessor(ReverseProcessor.class)` 记录类型，并在业务代码或自建工厂中结合 `CryptoContext` 实例化。
- 若需要更灵活的参数（例如每次加密随机生成 IV），可直接调用带 `iv` 参数的 `CryptoUtil.encryptAes` / `decryptAes`，在其外层管理 IV 的传递与存储。
- 安全建议：`CryptoUtil` 的无 IV 重载使用固定 IV，同一明文会得到相同密文；生产环境应通过显式 IV 管理提升安全性，并避免在代码或配置中硬编码密钥。

## 相关文档

- [项目根 README](../../README.md)
- [加解密聚合模块](../README.md)
- [API 接口加解密模块](../omega-crypto-api-spring-boot-starter/README.md)
