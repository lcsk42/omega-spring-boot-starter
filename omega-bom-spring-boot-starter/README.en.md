# omega-bom-spring-boot-starter

[简体中文](README.md) | English

> BOM for Omega starters, centralizing the versions of all Omega starter artifacts through `dependencyManagement`.

## Overview

`omega-bom-spring-boot-starter` is a BOM-only POM (with `packaging` set to `pom` and no parent POM) that manages the versions of all Omega starters in one place. It contains no Java code, resource files, or auto-configuration, and brings in no runtime dependencies.

Every managed dependency uses `${revision}` as its version, currently `1.0.0`. The `flatten-maven-plugin` (`resolveCiFriendliesOnly` mode) resolves the version into concrete versions in the flattened POM during the build.

## Modules

The BOM manages the following 34 Omega starter artifacts:

- **Foundation**: `omega-core-spring-boot-starter`, `omega-convention-spring-boot-starter`, `omega-i18n-spring-boot-starter`, `omega-design-pattern-spring-boot-starter`, `omega-common-spring-boot-starter`
- **JSON**: `omega-json-core-spring-boot-starter`, `omega-json-jackson-spring-boot-starter`
- **Cache**: `omega-cache-core-spring-boot-starter`, `omega-cache-redisson-spring-boot-starter`
- **API docs and Web**: `omega-api-doc-spring-boot-starter`, `omega-web-spring-boot-starter`
- **File**: `omega-file-core-spring-boot-starter`, `omega-file-aws-spring-boot-starter`, `omega-file-aliyun-spring-boot-starter`, `omega-file-local-spring-boot-starter`, `omega-file-sftp-spring-boot-starter`
- **Database**: `omega-database-core-spring-boot-starter`, `omega-database-mybatis-plus-spring-boot-starter`, `omega-database-mybatis-flex-spring-boot-starter`
- **Message queue**: `omega-mq-rocket-spring-boot-starter`
- **Excel**: `omega-excel-fesod-sheet-spring-boot-starter`
- **Logging**: `omega-log-core-spring-boot-starter`, `omega-log-aop-spring-boot-starter`, `omega-log-interceptor-spring-boot-starter`
- **Idempotency/Gateway/Rate limiting**: `omega-idempotent-spring-boot-starter`, `omega-gateway-spring-boot-starter`, `omega-rate-limiter-spring-boot-starter`
- **Mail and WebSocket**: `omega-message-mail-spring-boot-starter`, `omega-message-websocket-spring-boot-starter`
- **Security**: `omega-security-mask-spring-boot-starter`, `omega-security-xss-spring-boot-starter`
- **Testing**: `omega-test-spring-boot-starter`
- **Crypto**: `omega-crypto-core-spring-boot-starter`, `omega-crypto-api-spring-boot-starter`

> The BOM lists only concrete starter artifacts and does not include aggregator POMs such as `cache`, `crypto`, `database`, `excel`, `file`, `json`, `log`, `message`, `mq`, and `security`.

## Requirements

The BOM itself has no runtime requirements. Using the modules it manages requires:

- JDK 21
- Spring Boot 3.3.x
- Maven 3.x

## Installation

Import the BOM in your project's `dependencyManagement`:

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>com.lcsk42</groupId>
            <artifactId>omega-bom-spring-boot-starter</artifactId>
            <version>1.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

## Quick Start

Once the BOM is imported, declarations of managed dependencies no longer need a version:

```xml
<dependencies>
    <dependency>
        <groupId>com.lcsk42</groupId>
        <artifactId>omega-core-spring-boot-starter</artifactId>
    </dependency>
    <dependency>
        <groupId>com.lcsk42</groupId>
        <artifactId>omega-test-spring-boot-starter</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

Inside the Omega build, `omega-dependencies` already imports this BOM with `scope=import`, so child modules do not need to import it again.

## Configuration Reference

This module is a pure BOM with no auto-configuration or configuration properties, so no `application.yml` settings are needed.

## Extension and Customization

- To override the version of an Omega starter, declare that dependency and version explicitly in your own `dependencyManagement`.
- Aggregator POMs not listed in this BOM require an explicit version when used.
- The `${revision}` version must be kept in sync in both `omega-dependencies/pom.xml` and this module's `pom.xml`.

## Related Documentation

- [Project Overview](../README.en.md)
- [omega-dependencies](../omega-dependencies/README.en.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.en.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
- [omega-i18n-spring-boot-starter](../omega-i18n-spring-boot-starter/README.en.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.en.md)
