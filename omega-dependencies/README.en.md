# omega-dependencies

[简体中文](README.md) | English

> Internal parent POM and dependency version management module of Omega, centralizing versions for core frameworks, third-party libraries, and Maven plugins.

## Overview

`omega-dependencies` is the parent POM of the repository (`packaging` set to `pom`, with no parent POM) and also governs dependency and plugin versions. The repository root POM, `omega-spring-boot-starter`, inherits it through `<relativePath>./omega-dependencies</relativePath>`, and every starter module inherits the root POM. This module contains no Java code, resource files, auto-configuration, or runtime logic.

Its main responsibilities are:

1. Maintaining `${revision}` (currently `1.0.0`) and version properties for Spring Boot, Spring Cloud, and other third-party components.
2. Importing Spring Boot `3.3.13`, Spring Cloud `2023.0.6`, Spring Cloud Alibaba `2023.0.3.2`, and `omega-bom-spring-boot-starter` in `dependencyManagement`, and managing common third-party dependency versions.
3. Centralizing versions of Maven compile, packaging, test, and formatting plugins in `pluginManagement`.

## Modules

### Version properties

| Category | Properties and versions |
| --- | --- |
| Project | `revision=1.0.0` |
| Core frameworks | `spring-boot.version=3.3.13`, `spring-cloud.version=2023.0.6`, `spring-cloud-alibaba.version=2023.0.3.2` |
| Utilities | `transmittable-thread-local.version=2.14.5`, `commons-collections4.version=4.5.0`, `commons-io.version=2.19.0`, `commons-text.version=1.14.0`, `uap-java.version=1.6.1`, `guava.version=33.6.0-jre`, `ip2region.version=3.3.6`, `jjwt.version=0.12.6` |
| Database | `mybatis-plus.version=3.5.12`, `mybatis-flex.version=1.11.4`, `shardingsphere.version=5.4.1`, `p6spy.version=3.9.1` |
| Cache and messaging | `redisson.version=3.50.0`, `caffeine.version=3.2.2`, `rocketmq-spring-boot-starter.version=2.3.1` |
| File storage | `jsch.version=2.27.2`, `s3.version=2.32.24`, `aliyun-sdk-oss.version=3.18.3` |
| API docs and Excel | `knife4j-openapi3.version=4.5.0`, `knife4j-gateway.version=4.5.0`, `springdoc-openapi.version=2.3.0`, `swagger-annotations-jakarta.version=2.2.19`, `fastexcel.version=1.3.0`, `fesod-sheet.version=2.1.0-incubating` |
| Maven plugins | `flatten.version=1.7.0`, `maven-compiler.version=3.11.0`, `maven-common-plugin.version=3.3.1`, `git-commit-id-maven-plugin.version=9.0.2`, `spotless.version=3.12.0` |

> The property `mybatis-spring-boot-starter.version=3.0.4` is also defined, but is not currently referenced in `dependencyManagement`.

### dependencyManagement

- **Imported BOMs**: `spring-boot-dependencies`, `spring-cloud-dependencies`, `spring-cloud-alibaba-dependencies`, `omega-bom-spring-boot-starter`, and `mybatis-plus-bom`.
- **Utilities**: `transmittable-thread-local`, `commons-collections4`, `commons-io`, `commons-text`, `uap-java`, `guava`, `mica-ip2region`, `jjwt`.
- **Database**: `mybatis-flex-spring-boot3-starter`, `mybatis-flex-processor`, `shardingsphere-jdbc-core`, `p6spy`.
- **Cache and messaging**: `redisson-spring-boot-starter`, `caffeine`, `rocketmq-spring-boot-starter`.
- **File storage**: `jsch`, `s3`, `aliyun-sdk-oss`.
- **API docs and Excel**: `knife4j-openapi3-jakarta-spring-boot-starter`, `knife4j-gateway-spring-boot-starter`, `springdoc-openapi-starter-webmvc-api`, `swagger-annotations-jakarta`, `fastexcel`, `fesod-sheet`.

### pluginManagement

| Plugin | Version |
| --- | --- |
| `flatten-maven-plugin` | `${flatten.version}` (1.7.0) |
| `maven-compiler-plugin` | `${maven-compiler.version}` (3.11.0) |
| `spring-boot-maven-plugin`, `maven-surefire-plugin`, `maven-failsafe-plugin` | `${maven-common-plugin.version}` (3.3.1) |
| `git-commit-id-maven-plugin` | `${git-commit-id-maven-plugin.version}` (9.0.2) |
| `spotless-maven-plugin` | `${spotless.version}` (3.12.0) |

## Requirements

- JDK 21 (the root POM sets `java.version=21`)
- Spring Boot 3.3.x (this module imports `3.3.13`)
- Maven 3.x

## Installation

Inherit it as a parent POM (recommended for internal Omega modules and projects that need reusable plugin management):

```xml
<parent>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-dependencies</artifactId>
    <version>1.0.0</version>
</parent>
```

> The repository root POM actually uses `<version>${revision}</version>` together with `<relativePath>./omega-dependencies</relativePath>` to reference the local parent POM.

Alternatively, import only its `dependencyManagement` (this does not inherit `pluginManagement`):

```xml
<dependencyManagement>
    <dependencies>
        <dependency>
            <groupId>com.lcsk42</groupId>
            <artifactId>omega-dependencies</artifactId>
            <version>1.0.0</version>
            <type>pom</type>
            <scope>import</scope>
        </dependency>
    </dependencies>
</dependencyManagement>
```

## Quick Start

After inheriting or importing it, managed dependencies can be declared without versions:

```xml
<dependencies>
    <dependency>
        <groupId>com.lcsk42</groupId>
        <artifactId>omega-core-spring-boot-starter</artifactId>
    </dependency>
    <dependency>
        <groupId>com.google.guava</groupId>
        <artifactId>guava</artifactId>
    </dependency>
    <dependency>
        <groupId>org.redisson</groupId>
        <artifactId>redisson-spring-boot-starter</artifactId>
    </dependency>
</dependencies>
```

Versions of Omega starters are supplied by `omega-bom-spring-boot-starter`, which this module imports; third-party versions such as `guava` and `redisson-spring-boot-starter` are managed directly here.

## Configuration Reference

This module is a parent POM and version management module with no runtime code, auto-configuration, or configuration properties; no `application.yml` settings are required.

## Extension and Customization

- To add or upgrade a third-party dependency, define a version property in `<properties>` and add the corresponding entry to `dependencyManagement`; maintain plugin versions in `pluginManagement`.
- When adding an Omega starter, add it to `omega-bom-spring-boot-starter`'s `dependencyManagement` and to the root POM's `<modules>`.
- The `${revision}` version is declared independently in both `omega-dependencies/pom.xml` and `omega-bom-spring-boot-starter/pom.xml` (the BOM does not inherit from this POM); update both when bumping the version.

## Related Documentation

- [Project Overview](../README.en.md)
- [omega-bom-spring-boot-starter](../omega-bom-spring-boot-starter/README.en.md)
- [omega-core-spring-boot-starter](../omega-core-spring-boot-starter/README.en.md)
- [omega-convention-spring-boot-starter](../omega-convention-spring-boot-starter/README.en.md)
- [omega-common-spring-boot-starter](../omega-common-spring-boot-starter/README.en.md)
