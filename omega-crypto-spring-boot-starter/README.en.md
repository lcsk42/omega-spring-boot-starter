# omega-crypto-spring-boot-starter

[简体中文](README.md) | English

> Aggregate module that groups the Omega crypto core and API encryption modules.

## Overview

`omega-crypto-spring-boot-starter` is the encryption aggregate module in the Omega Starter family. It uses `packaging=pom` and contains no Java code or auto-configuration. It groups the core crypto module and the API encryption module and acts as their parent for building.

Applications should depend on the concrete child module they need rather than on this aggregate.

## Modules

| Module | Packaging | Description |
| --- | --- | --- |
| [omega-crypto-core-spring-boot-starter](./omega-crypto-core-spring-boot-starter/README.en.md) | jar | Crypto core: `CryptoProcessor` implementations (AES, RSA, Base64), `CryptoContext`, `Algorithm`, and `CryptoUtil`; no auto-configuration or properties |
| [omega-crypto-api-spring-boot-starter](./omega-crypto-api-spring-boot-starter/README.en.md) | jar | API encryption: `@ApiEncrypt`, request decrypt/response encrypt filter, wrappers, and auto-configuration; depends on the core module and `omega-web-spring-boot-starter` |

## Requirements

- Java 21
- Maven 3.x
- Spring Boot 3.3.x (managed by `omega-dependencies`, currently built against 3.3.13)
- The API encryption child module requires a servlet web (Spring MVC) application; `omega-web-spring-boot-starter` transitively brings in `spring-boot-starter-web`

## Installation

This aggregate module uses `packaging=pom` and cannot be consumed as a jar dependency:

```xml
<!-- Core crypto utilities and processors -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-crypto-core-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>

<!-- API request decryption/response encryption (transitively brings in core and omega-web) -->
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-crypto-api-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

To manage Omega versions centrally, import `omega-bom-spring-boot-starter` (also version `1.0.0`) first.

## Quick Start

### Core crypto capabilities

`omega-crypto-core-spring-boot-starter` is a plain library with no auto-configuration. Instantiate processors directly:

```java
CryptoContext context = CryptoContext.create();
context.setPassword(CryptoUtil.generateAesKey(32));

CryptoProcessor processor = new AesProcessor(context);
String ciphertext = processor.encrypt("hello omega");
String plaintext = processor.decrypt(ciphertext);
```

### API encryption

Auto-configuration in `omega-crypto-api-spring-boot-starter` is enabled by default. Configure the RSA keys in `application.yml`, then annotate controller methods with `@ApiEncrypt` to encrypt responses. PUT/POST requests carrying the configured header have their request body decrypted automatically:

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

See the two child module documents for algorithm details, the wire protocol, and configuration references.

## Related Documentation

- [Project root README](../README.en.md)
- [Crypto core module](./omega-crypto-core-spring-boot-starter/README.en.md)
- [API encryption module](./omega-crypto-api-spring-boot-starter/README.en.md)
