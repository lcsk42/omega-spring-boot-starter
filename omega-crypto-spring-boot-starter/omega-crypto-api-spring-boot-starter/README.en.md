# omega-crypto-api-spring-boot-starter

[简体中文](README.md) | English

> `@ApiEncrypt` plus servlet-filter auto-configuration for API request decryption and response encryption using hybrid RSA + AES.

## Overview

`omega-crypto-api-spring-boot-starter` provides transparent request-body decryption and response-body encryption for Spring MVC endpoints:

- `ApiCryptoAutoConfiguration` registers `ApiCryptoFilter` on `/*` and is enabled by default;
- For PUT/POST requests carrying the key header, the filter RSA-decrypts the AES key from the header and then AES-decrypts the request body;
- For controller methods annotated with `@ApiEncrypt` (`response = true` by default), the filter encrypts the response body with a fresh random AES key and writes that key, RSA-encrypted, into the response header.

The module depends on `omega-crypto-core-spring-boot-starter` (algorithms and utilities) and `omega-web-spring-boot-starter` (Spring MVC web environment).

## Features

- No manual enabling: auto-configuration is active when `framework.crypto.api-crypto.enabled` is omitted or `true`, and can be disabled with `false`.
- Method-level `@ApiEncrypt` annotation controlling whether the response is encrypted (encrypted by default).
- `ApiCryptoFilter` handles both request decryption and response encryption with order `Ordered.HIGHEST_PRECEDENCE + 100`, URL pattern `/*`, and `DispatcherType.REQUEST`.
- `RequestBodyDecryptWrapper` decrypts PUT/POST request bodies and exposes a JSON input stream with the correct `Content-Length` downstream.
- `ResponseBodyEncryptWrapper` buffers response content, encrypts it with a random AES key, and sets the key header plus CORS headers.
- Configurable request/response key header name via `secret-key-header`.

## Requirements

- Java 21
- Maven 3.x
- Spring Boot 3.3.x (managed by `omega-dependencies`, currently built against 3.3.13)
- A servlet web (Spring MVC) application; the module transitively depends on `omega-web-spring-boot-starter`, which brings in `spring-boot-starter-web`

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-crypto-api-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

This transitively brings in `omega-crypto-core-spring-boot-starter` and `omega-web-spring-boot-starter`.

## Quick Start

### 1. Generate and configure RSA keys

Use `CryptoUtil.generateRsaKeyPair()` from the core module to generate a 2048-bit key pair (returns `Pair<publicKey, privateKey>`, both Base64-encoded):

```java
Pair<String, String> keyPair = CryptoUtil.generateRsaKeyPair();
String publicKey = keyPair.getLeft();   // X.509 public key
String privateKey = keyPair.getRight(); // PKCS#8 private key
```

- `private-key`: used by the server to decrypt the AES key in the request header; clients encrypt that key with the matching public key.
- `public-key`: used by the server to encrypt the AES key in the response header; clients decrypt it with the matching private key.

### 2. Configure application.yml

```yaml
framework:
  crypto:
    api-crypto:
      enabled: true
      secret-key-header: X-Api-Crypto
      # RSA public key (Base64, X.509) used to encrypt the response AES key
      public-key: your-base64-x509-public-key
      # RSA private key (Base64, PKCS#8) used to decrypt the request AES key
      private-key: your-base64-pkcs8-private-key
```

`ApiCryptoAutoConfiguration` is listed in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and activates automatically once the dependency is present. None of the four properties is required for auto-configuration itself, but valid keys are required when the corresponding encryption or decryption runs.

### 3. Annotate controller methods with @ApiEncrypt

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

### 4. Client protocol

Request (PUT/POST):

1. The client generates an AES key (`CryptoUtil` requires 16/24/32 characters, typically 32).
2. The client Base64-encodes the AES key, RSA-encrypts it with the public key matching the server's `private-key`, and sends the resulting Base64 ciphertext in the `secret-key-header` header (default `X-Api-Crypto`).
3. The client encrypts the JSON request body with that AES key via `CryptoUtil.encryptAes(body, aesKey)` (using the default IV `1234567890123456`) and sends the ciphertext as the body.

`RequestBodyDecryptWrapper` reads the header, RSA-decrypts it with `private-key`, Base64-decodes the result to obtain the AES key, and AES-decrypts the request body. The decrypted body is exposed downstream with content type `application/json`.

Response (only when the handler method is annotated with `@ApiEncrypt` and `response()` is `true`):

1. The server generates a 32-character random AES key, Base64-encodes it, RSA-encrypts it with `public-key`, and writes it to the response header `secret-key-header`. It also sets `Access-Control-Expose-Headers: <secret-key-header>`, `Access-Control-Allow-Origin: *`, and `Access-Control-Allow-Methods: *`.
2. The server AES-encrypts the response body with that key (using `CryptoUtil`'s default IV) and outputs Base64 ciphertext; the original `Content-Type` is preserved when non-blank.
3. The client RSA-decrypts the response header with the private key matching `public-key`, Base64-decodes the result, and AES-decrypts the response body.

## Usage

### Controlling response encryption

`@ApiEncrypt` targets methods only and `response()` defaults to `true`:

```java
// Request decryption + response encryption
@ApiEncrypt
@PostMapping("/create")
public Map<String, Object> create(@RequestBody Map<String, Object> request) {
    return Map.of("id", 1001);
}

// The request body is still decrypted for POST/PUT requests with the key header,
// but the response is not encrypted
@ApiEncrypt(response = false)
@PostMapping("/query")
public Map<String, Object> query(@RequestBody Map<String, Object> request) {
    return Map.of("status", "ok");
}
```

Note: request decryption does not depend on `@ApiEncrypt`. For every PUT/POST request matching `/*`, `ApiCryptoFilter` wraps and decrypts the body whenever the `secret-key-header` request header is non-blank. Without `@ApiEncrypt`, or with `response = false`, only response encryption is skipped.

### Wrappers

- `RequestBodyDecryptWrapper` extends `HttpServletRequestWrapper`, decrypts the body in its constructor, and overrides `getInputStream`, `getReader`, `getContentLength`, `getContentLengthLong`, and `getContentType` (always `application/json`). It derives the AES key with `CryptoUtil.decryptRsa` + `decodeBase64` and decrypts with `CryptoUtil.decryptAes`.
- `ResponseBodyEncryptWrapper` extends `HttpServletResponseWrapper`, buffers output in memory, and exposes `getResponseData()`, `getContent()`, and `getEncryptContent(response, publicKey, secretKeyHeader)`. `getEncryptContent` generates a 32-character AES key, sets the response headers, and returns the AES-encrypted content.

## Configuration Reference

Prefix: `framework.crypto.api-crypto`

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.crypto.api-crypto.enabled` | `Boolean` | `true` (auto-configuration matches when missing) | Auto-configuration switch; when `false`, `ApiCryptoFilter` is not registered |
| `framework.crypto.api-crypto.secret-key-header` | `String` | `X-Api-Crypto` | Request/response key header name; the request header carries the RSA-encrypted AES key, and the response header returns a new AES key in the same format |
| `framework.crypto.api-crypto.public-key` | `String` | none | RSA public key (Base64, X.509) used to encrypt the response AES key; when missing or blank, response encryption throws `IllegalArgumentException` |
| `framework.crypto.api-crypto.private-key` | `String` | none | RSA private key (Base64, PKCS#8) used to decrypt the request AES key; when missing or blank, a PUT/POST request carrying the key header throws `IllegalArgumentException` |

The module ships no `default-*.yml`; defaults are defined in `ApiCryptoProperties` and the `@ConditionalOnProperty` annotation.

## Extension and Customization

- To change filter order or URL patterns, or to register custom filter logic, set `framework.crypto.api-crypto.enabled=false` and register your own `FilterRegistrationBean<ApiCryptoFilter>` or custom `Filter`. The auto-configured `FilterRegistrationBean` does not use `@ConditionalOnMissingBean`.
- `RequestBodyDecryptWrapper` and `ResponseBodyEncryptWrapper` are public classes and can be reused directly in custom filters or tests.
- Response encryption relies on `WebUtil.getHandlerMethod(request)` resolving the handler through `requestMappingHandlerMapping` and reading `@ApiEncrypt`. If no `HandlerMethod` matches or resolution fails, no response encryption occurs. This requires a Spring MVC environment.
- Request decryption always uses `CryptoUtil`'s default IV (`1234567890123456`) and `AES/CBC/PKCS5Padding`. For a different protocol (for example dynamic IVs or another padding mode), disable auto-configuration and implement a custom filter and client convention based on `CryptoUtil`.
- Security note: protect the RSA private key and encryption keys; do not hardcode production keys in source or public configuration. `@ApiEncrypt` only controls response encryption; if you need request decryption only, have clients send the key header and omit the annotation or set `response = false`.

## Related Documentation

- [Project root README](../../README.en.md)
- [Crypto aggregate module](../README.en.md)
- [Crypto core module](../omega-crypto-core-spring-boot-starter/README.en.md)
- [Web module](../../omega-web-spring-boot-starter/README.en.md)
