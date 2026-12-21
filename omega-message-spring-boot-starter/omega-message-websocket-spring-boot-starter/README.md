# omega-message-websocket-spring-boot-starter

[English](README.en.md) | 简体中文

> 基于 Spring WebSocket 的端点自动配置、会话管理、握手拦截与消息发送工具。

## 简介

`omega-message-websocket-spring-boot-starter` 基于 `spring-boot-starter-websocket` 提供开箱即用的 WebSocket 服务端能力：

- 自动注册 WebSocket 端点（默认 `/websocket`）与握手拦截器；
- 在连接建立、关闭、传输异常时自动维护会话；
- 通过 `WebSocketClientService` 在握手阶段解析客户端 ID；
- 提供 `WebSocketUtil` 静态方法向单个客户端、指定客户端列表或全部客户端发送消息。

自动配置类 `WebSocketAutoConfiguration` 已注册在 `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` 中，引入依赖后自动生效，无需手动启用。

## 功能特性

- `@EnableWebSocket` 自动配置：注册处理器、握手拦截器以及允许的跨域来源。
- `WebSocketHandler`：连接建立时按客户端 ID 保存会话，连接关闭或传输错误时删除会话，并记录收到的文本消息。
- `WebSocketInterceptor`：继承 `HttpSessionHandshakeInterceptor`，握手前调用 `WebSocketClientService#getClientId` 并将结果写入会话属性。
- `WebSocketSessionService`：抽象会话存取接口，默认实现 `WebSocketSessionServiceDefaultImpl` 使用 `ConcurrentHashMap` 在内存中管理会话。
- `WebSocketUtil`：静态发送工具，支持按客户端 ID、按会话、按客户端 ID 列表以及广播发送。
- `WebSocketHandler`、`HandshakeInterceptor`、`WebSocketSessionService` 均支持通过自定义 Bean 覆盖（`@ConditionalOnMissingBean`）。

## 环境要求

- Java 21
- Maven 3.x
- Spring Boot 3.3.x（由 `omega-dependencies` 统一管理，当前构建版本为 3.3.13）
- Servlet Web 应用环境（模块传递引入 `spring-boot-starter-websocket`，握手拦截器依赖 `ServletServerHttpRequest`）
- 必须自行提供一个 `WebSocketClientService` Bean

## 引入依赖

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-message-websocket-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## 快速开始

### 1. 自动配置说明

- 自动配置类：`com.lcsk42.frameworks.starter.message.websocket.config.WebSocketAutoConfiguration`，无条件生效（没有 `enabled` 开关），通过 `@EnableWebSocket` 注册配置器。
- 自动声明的 Bean：
  - `WebSocketConfigurer`：将 `WebSocketHandler` 注册到 `framework.message.web-socket.path`，添加握手拦截器并设置 `allowed-origins`；
  - `WebSocketHandler`（`@ConditionalOnMissingBean`）；
  - `HandshakeInterceptor`（`@ConditionalOnMissingBean`，实现为 `WebSocketInterceptor`）；
  - `WebSocketSessionService`（`@ConditionalOnMissingBean`，默认实现为 `WebSocketSessionServiceDefaultImpl`）；
  - `WebSocketClientService`（`@ConditionalOnMissingBean`）：**没有默认实现，未提供该 Bean 时会在启动阶段抛出 `NoSuchBeanDefinitionException`**。
- 模块没有 `default-*.yml`，属性默认值定义在 `WebSocketConfiguration` 中。

### 2. 提供 WebSocketClientService

```java
import com.lcsk42.frameworks.starter.message.websocket.service.WebSocketClientService;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;

@Component
public class QueryParamWebSocketClientService implements WebSocketClientService {

    @Override
    public String getClientId(ServletServerHttpRequest request) {
        return request.getServletRequest().getParameter("clientId");
    }
}
```

### 3. 配置 application.yml（可选，均为默认值）

```yaml
framework:
  message:
    web-socket:
      path: /websocket
      allowed-origins:
        - "*"
      client-id-key: CLIENT_ID
```

客户端连接示例：`ws://localhost:8080/websocket?clientId=user-1`。

### 4. 发送消息

```java
import com.lcsk42.frameworks.starter.message.websocket.util.WebSocketUtil;

// 发送给指定客户端
WebSocketUtil.sendMessage("user-1", "{\"type\":\"notice\",\"content\":\"hello\"}");

// 发送给多个客户端
WebSocketUtil.sendMessage(List.of("user-1", "user-2"), "message to selected clients");

// 广播给所有已连接客户端
WebSocketUtil.sendMessage("broadcast message");
```

## 使用示例

### 握手与客户端 ID 解析

`WebSocketInterceptor#beforeHandshake` 会把 `ServerHttpRequest` 强转为 `ServletServerHttpRequest`，调用 `WebSocketClientService#getClientId` 获取客户端 ID，并写入会话属性，键名为 `framework.message.web-socket.client-id-key`（默认 `CLIENT_ID`）。`WebSocketClientService` 是函数式接口，也可以直接以 Bean 方法注册：

```java
@Bean
public WebSocketClientService webSocketClientService() {
    return request -> request.getServletRequest().getHeader("X-Client-Id");
}
```

### 连接生命周期

默认的 `WebSocketHandler` 继承 `TextWebSocketHandler`：

- `afterConnectionEstablished`：从会话属性读取客户端 ID 并调用 `sessionService.add(clientId, session)`；
- `handleTextMessage`：记录客户端 ID 与消息内容，然后调用父类方法（默认仅打印日志）；
- `afterConnectionClosed`：调用 `sessionService.delete(clientId)`；
- `handleTransportError`：若会话仍打开则关闭，并删除会话；
- 读取客户端 ID 时，如果会话属性中不存在对应键，则回退使用 `session.getId()`。

### WebSocketUtil 发送方法

| 方法 | 说明 |
| --- | --- |
| `sendMessage(String clientId, String message)` | 按客户端 ID 查找会话并发送文本消息 |
| `sendMessage(WebSocketSession session, String message)` | 向指定会话发送文本消息 |
| `sendMessage(List<String> clientIds, String message)` | 向指定客户端 ID 列表发送消息 |
| `sendMessage(String message)` | 广播给当前会话服务中的全部会话 |
| `sendMessage(WebSocketSession session, WebSocketMessage<?> message)` | 向指定会话发送任意 WebSocket 消息 |

发送时若会话为 `null` 或已关闭，会记录警告日志并跳过；发送抛出 `IOException` 时记录错误日志，不向调用方继续抛出。

### WebSocketSessionService

接口方法：`add(String key, WebSocketSession session)`、`delete(String key)`、`get(String key)`、`listAll()`、`listAllSessionIds()`。默认实现 `WebSocketSessionServiceDefaultImpl` 使用静态 `ConcurrentHashMap<String, WebSocketSession>` 存储会话，属于单机内存实现。

## 配置项

前缀：`framework.message.web-socket`

| 配置项 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `framework.message.web-socket.path` | `String` | `/websocket` | WebSocket 端点路径 |
| `framework.message.web-socket.allowed-origins` | `List<String>` | `["*"]` | 允许的跨域来源，传递给 `setAllowedOrigins` |
| `framework.message.web-socket.client-id-key` | `String` | `CLIENT_ID` | 会话属性中保存客户端 ID 的键名 |

## 扩展与自定义

- **自定义消息处理**：声明自定义 `WebSocketHandler` Bean（实现 `org.springframework.web.socket.WebSocketHandler` 或继承内置 `com.lcsk42.frameworks.starter.message.websocket.handler.WebSocketHandler`），自动配置的默认处理器会因 `@ConditionalOnMissingBean` 而退让。例如：

```java
@Component
public class MyWebSocketHandler extends WebSocketHandler {

    public MyWebSocketHandler(WebSocketConfiguration configuration,
            WebSocketSessionService sessionService) {
        super(configuration, sessionService);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message)
            throws Exception {
        // 在此实现业务消息处理
        super.handleTextMessage(session, message);
    }
}
```

- **自定义会话存储**：声明自己的 `WebSocketSessionService` Bean（例如基于 Redis 实现集群会话共享），替换默认的单机内存实现。
- **自定义握手逻辑**：声明自己的 `HandshakeInterceptor` Bean，替换默认的 `WebSocketInterceptor`。
- **覆盖客户端 ID 属性键**：调整 `client-id-key` 后，内置拦截器与处理器会使用新的属性键。

## 相关文档

- [项目根 README](../../README.md)
- [消息模块聚合文档](../README.md)
- [邮件消息模块](../omega-message-mail-spring-boot-starter/README.md)
