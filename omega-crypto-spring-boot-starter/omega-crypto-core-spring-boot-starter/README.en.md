# omega-crypto-core-spring-boot-starter

[简体中文](README.md) | English

> Crypto core module providing AES, RSA, and Base64 processors, context models, and `CryptoUtil` helpers.

## Overview

`omega-crypto-core-spring-boot-starter` is Omega's crypto core module. It provides plain Java encryption capabilities with no dependency on Spring Web:

- The `CryptoProcessor` interface and abstract base class `AbstractCryptoProcessor`;
- AES, RSA, and Base64 processor implementations;
- The `CryptoContext` context and `Algorithm` enum;
- The static `CryptoUtil` utility with Base64, AES, and RSA operations plus key/IV generation.

The module **defines no auto-configuration classes or configuration properties** and requires no manual enabling. Instantiate processors or call the static utilities directly from Java.

## Features

- **AES**: `AesProcessor` uses `AES/CBC/PKCS5Padding`, Base64-encodes ciphertext, and requires a key of 16, 24, or 32 characters.
- **RSA**: `RsaProcessor` encrypts with a public key and decrypts with a private key, and can generate 2048-bit key pairs (X.509 public key and PKCS#8 private key, both Base64-encoded).
- **Base64**: `Base64Processor` encodes and decodes UTF-8 strings using Base64.
- **Context**: `CryptoContext` carries the algorithm, processor type, symmetric key, and RSA key pair.
- **Algorithm enum**: `Algorithm` maps `AES`, `RSA`, and `BASE64` to their processor classes.
- **Utilities**: `CryptoUtil` generates keys and IVs, encodes/decodes Base64, and performs AES/RSA operations with either the default IV or a caller-provided IV.

## Requirements

- Java 21
- Maven 3.x
- Spring Boot 3.3.x (managed by `omega-dependencies`, currently built against 3.3.13)
- Depends on `omega-core-spring-boot-starter`

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-crypto-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

### AES

```java
import com.lcsk42.frameworks.starter.crypto.core.context.CryptoContext;
import com.lcsk42.frameworks.starter.crypto.core.processor.CryptoProcessor;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.AesProcessor;
import com.lcsk42.frameworks.starter.crypto.core.util.CryptoUtil;

CryptoContext context = CryptoContext.create();
context.setPassword(CryptoUtil.generateAesKey(32)); // 16/24/32-character key

CryptoProcessor processor = new AesProcessor(context);
String ciphertext = processor.encrypt("hello omega");
String plaintext = processor.decrypt(ciphertext);
```

### RSA

```java
import com.lcsk42.frameworks.starter.crypto.core.context.CryptoContext;
import com.lcsk42.frameworks.starter.crypto.core.processor.CryptoProcessor;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.RsaProcessor;
import com.lcsk42.frameworks.starter.crypto.core.util.CryptoUtil;
import org.apache.commons.lang3.tuple.Pair;

Pair<String, String> keyPair = CryptoUtil.generateRsaKeyPair();
// keyPair.getLeft() is the public key; keyPair.getRight() is the private key

CryptoContext context = CryptoContext.create();
context.setPublicKey(keyPair.getLeft());
context.setPrivateKey(keyPair.getRight());

CryptoProcessor processor = new RsaProcessor(context);
String ciphertext = processor.encrypt("hello rsa");
String plaintext = processor.decrypt(ciphertext);
```

### Base64

```java
import com.lcsk42.frameworks.starter.crypto.core.context.CryptoContext;
import com.lcsk42.frameworks.starter.crypto.core.processor.CryptoProcessor;
import com.lcsk42.frameworks.starter.crypto.core.processor.impl.Base64Processor;

CryptoProcessor processor = new Base64Processor(CryptoContext.create());
String encoded = processor.encrypt("hello");   // aGVsbG8=
String decoded = processor.decrypt(encoded);   // hello
```

## Usage

### Using CryptoUtil directly

```java
import com.lcsk42.frameworks.starter.crypto.core.util.CryptoUtil;
import org.apache.commons.lang3.tuple.Pair;

// Base64 (UTF-8)
String encoded = CryptoUtil.encodeBase64("hello omega");
String decoded = CryptoUtil.decodeBase64(encoded);

// AES with a default 32-character key and 16-character IV
String aesKey = CryptoUtil.generateAesKey();
String iv = CryptoUtil.generateIVString();
String aesCipher = CryptoUtil.encryptAes("hello omega", aesKey, iv);
String aesPlain = CryptoUtil.decryptAes(aesCipher, aesKey, iv);

// RSA: generate a key pair, encrypt with the public key, decrypt with the private key
Pair<String, String> keyPair = CryptoUtil.generateRsaKeyPair();
String rsaCipher = CryptoUtil.encryptRsa("hello omega", keyPair.getLeft());
String rsaPlain = CryptoUtil.decryptRsa(rsaCipher, keyPair.getRight());
```

### CryptoUtil methods

| Method | Description |
| --- | --- |
| `encodeBase64(String data)` | UTF-8 encodes to Base64; blank input returns an empty string |
| `decodeBase64(String data)` | Decodes Base64 to a UTF-8 string; blank input returns an empty string |
| `generateAesKey()` | Generates a 32-character random AES key |
| `generateAesKey(int keySize)` | Generates a random AES key of the given length (16, 24, or 32 only) |
| `generateIVString()` | Generates a 16-character random IV string |
| `encryptAes(String data, String password)` | Encrypts with the default IV and returns Base64 ciphertext |
| `encryptAes(String data, String password, String iv)` | Encrypts with the given IV and returns Base64 ciphertext |
| `decryptAes(String data, String password)` | Decrypts Base64 ciphertext with the default IV |
| `decryptAes(String data, String password, String iv)` | Decrypts Base64 ciphertext with the given IV |
| `generateRsaKeyPair()` | Generates a 2048-bit RSA key pair as `Pair<publicKey, privateKey>` (Base64) |
| `encryptRsa(String data, String publicKey)` | Encrypts with a Base64 X.509 public key and returns Base64 ciphertext |
| `decryptRsa(String data, String privateKey)` | Decrypts Base64 ciphertext with a Base64 PKCS#8 private key |

Algorithm and parameter notes:

- AES uses `AES/CBC/PKCS5Padding`. Overloads without an `iv` argument use the fixed default IV `1234567890123456`. Custom IVs must be 16 bytes when UTF-8 encoded.
- Generated AES keys consist of random characters from `A-Z`, `a-z`, `0-9`, and `!@#$%^&*()`; they are raw key strings, not Base64 output.
- RSA uses `Cipher.getInstance("RSA")`; generated key pairs are 2048 bits. Public keys are parsed with `X509EncodedKeySpec`, private keys with `PKCS8EncodedKeySpec`.

### Validation and error handling

- A blank AES key throws `IllegalArgumentException` ("AES 需要传入秘钥信息"); a key whose length is not 16/24/32 throws `IllegalArgumentException` ("AES 秘钥长度要求为 16 位、24 位、32 位").
- An unsupported length passed to `generateAesKey(int)` throws `IllegalArgumentException` ("AES 密钥长度要求为 16位、24位、32位").
- A blank RSA key throws `IllegalArgumentException` ("RSA 需要传入公钥进行加密" / "RSA 需要传入私钥进行解密").
- AES/RSA operational exceptions are logged and return an empty string; a failed `generateRsaKeyPair()` is logged and returns `Pair.of("", "")`.

### Context and algorithm enum

`CryptoContext.create()` creates a context with these properties:

| Property | Type | Description |
| --- | --- | --- |
| `algorithm` | `Algorithm` | Default algorithm marker |
| `processor` | `Class<? extends CryptoProcessor>` | Explicit processor type; the source Javadoc states it takes precedence over `algorithm` |
| `password` | `String` | Symmetric key for AES |
| `publicKey` | `String` | RSA public key |
| `privateKey` | `String` | RSA private key |

`Algorithm` enum values:

| Enum | `getCryptoProcessor()` |
| --- | --- |
| `DEFAULT` | `null` |
| `AES` | `AesProcessor.class` |
| `RSA` | `RsaProcessor.class` |
| `BASE64` | `Base64Processor.class` |

`CryptoContext` is only a configuration holder; the core module does not include a factory that creates processors from it, so callers instantiate the desired processor themselves.

## Configuration Reference

This module has no Spring Boot auto-configuration classes or `@ConfigurationProperties` properties. Nothing needs to be configured in `application.yml` or enabled manually; all capabilities are accessed through the Java API.

## Extension and Customization

- Implement `CryptoProcessor`, or extend `AbstractCryptoProcessor` and call `super(context)` to retain the context, to add a new algorithm:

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

- Record a custom processor type with `context.setProcessor(ReverseProcessor.class)` and instantiate it in application code or your own factory using the context.
- For per-message random IVs, call the `encryptAes`/`decryptAes` overloads that accept an `iv` and manage IV transport and storage yourself.
- Security note: the no-IV overloads use a fixed IV, so the same plaintext yields the same ciphertext. Prefer explicit IVs in production and avoid hardcoding keys in source or configuration.

## Related Documentation

- [Project root README](../../README.en.md)
- [Crypto aggregate module](../README.en.md)
- [API encryption module](../omega-crypto-api-spring-boot-starter/README.en.md)
