# omega-message-websocket-spring-boot-starter

[简体中文](README.md) | English

> Spring WebSocket endpoint auto-configuration, session management, handshake interception, and send utilities.

## Overview

`omega-message-websocket-spring-boot-starter` builds on `spring-boot-starter-websocket` to provide out-of-the-box WebSocket server support:

- Automatically registers a WebSocket endpoint (default `/websocket`) and handshake interceptor;
- Maintains sessions on connect, close, and transport error;
- Resolves client IDs during the handshake through `WebSocketClientService`;
- Provides static `WebSocketUtil` methods to send messages to one client, a list of clients, or all clients.

`WebSocketAutoConfiguration` is listed in `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` and activates automatically when the dependency is on the classpath. No manual enabling is needed.

## Features

- `@EnableWebSocket` auto-configuration registering the handler, handshake interceptor, and allowed origins.
- `WebSocketHandler`: stores sessions by client ID on connect, removes them on close or transport error, and logs incoming text messages.
- `WebSocketInterceptor`: extends `HttpSessionHandshakeInterceptor`, calls `WebSocketClientService#getClientId` before the handshake, and stores the result in session attributes.
- `WebSocketSessionService`: session abstraction whose default implementation `WebSocketSessionServiceDefaultImpl` keeps sessions in an in-memory `ConcurrentHashMap`.
- `WebSocketUtil`: static sending helpers for a client ID, a session, a client ID list, or broadcast.
- `WebSocketHandler`, `HandshakeInterceptor`, and `WebSocketSessionService` can all be overridden with custom beans (`@ConditionalOnMissingBean`).

## Requirements

- Java 21
- Maven 3.x
- Spring Boot 3.3.x (managed by `omega-dependencies`, currently built against 3.3.13)
- A servlet web application (the module transitively brings in `spring-boot-starter-websocket`; the handshake interceptor relies on `ServletServerHttpRequest`)
- A user-provided `WebSocketClientService` bean

## Installation

```xml
<dependency>
    <groupId>com.lcsk42</groupId>
    <artifactId>omega-message-websocket-spring-boot-starter</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Quick Start

### 1. Auto-configuration

- Auto-configuration class: `com.lcsk42.frameworks.starter.message.websocket.config.WebSocketAutoConfiguration`. It is always active (there is no `enabled` flag) and registers the endpoint configuration through `@EnableWebSocket`.
- Beans registered automatically:
  - `WebSocketConfigurer`: registers `WebSocketHandler` at `framework.message.web-socket.path`, adds the handshake interceptor, and sets `allowed-origins`;
  - `WebSocketHandler` (`@ConditionalOnMissingBean`);
  - `HandshakeInterceptor` (`@ConditionalOnMissingBean`, implemented by `WebSocketInterceptor`);
  - `WebSocketSessionService` (`@ConditionalOnMissingBean`, default `WebSocketSessionServiceDefaultImpl`);
  - `WebSocketClientService` (`@ConditionalOnMissingBean`): **there is no default implementation; if no bean is supplied, startup throws `NoSuchBeanDefinitionException`**.
- The module ships no `default-*.yml`; defaults live in `WebSocketConfiguration`.

### 2. Provide a WebSocketClientService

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

### 3. Configure application.yml (optional; values shown are the defaults)

```yaml
framework:
  message:
    web-socket:
      path: /websocket
      allowed-origins:
        - "*"
      client-id-key: CLIENT_ID
```

Example client URL: `ws://localhost:8080/websocket?clientId=user-1`.

### 4. Send messages

```java
import com.lcsk42.frameworks.starter.message.websocket.util.WebSocketUtil;

// Send to one client
WebSocketUtil.sendMessage("user-1", "{\"type\":\"notice\",\"content\":\"hello\"}");

// Send to selected clients
WebSocketUtil.sendMessage(List.of("user-1", "user-2"), "message to selected clients");

// Broadcast to all connected clients
WebSocketUtil.sendMessage("broadcast message");
```

## Usage

### Handshake and client ID resolution

`WebSocketInterceptor#beforeHandshake` casts the `ServerHttpRequest` to `ServletServerHttpRequest`, calls `WebSocketClientService#getClientId`, and stores the result in the session attributes under `framework.message.web-socket.client-id-key` (default `CLIENT_ID`). `WebSocketClientService` is a functional interface, so it can also be registered with a bean method:

```java
@Bean
public WebSocketClientService webSocketClientService() {
    return request -> request.getServletRequest().getHeader("X-Client-Id");
}
```

### Connection lifecycle

The default `WebSocketHandler` extends `TextWebSocketHandler`:

- `afterConnectionEstablished`: reads the client ID from session attributes and calls `sessionService.add(clientId, session)`;
- `handleTextMessage`: logs the client ID and payload, then delegates to the parent method (which only logs by default);
- `afterConnectionClosed`: calls `sessionService.delete(clientId)`;
- `handleTransportError`: closes the session if still open and removes it from the session service;
- When reading the client ID, if the attribute key is missing the handler falls back to `session.getId()`.

### WebSocketUtil send methods

| Method | Description |
| --- | --- |
| `sendMessage(String clientId, String message)` | Looks up the session by client ID and sends a text message |
| `sendMessage(WebSocketSession session, String message)` | Sends a text message to a specific session |
| `sendMessage(List<String> clientIds, String message)` | Sends to the listed client IDs |
| `sendMessage(String message)` | Broadcasts to all sessions currently in the session service |
| `sendMessage(WebSocketSession session, WebSocketMessage<?> message)` | Sends any WebSocket message to a specific session |

If the session is `null` or closed, a warning is logged and the send is skipped. If sending throws `IOException`, the error is logged and not rethrown.

### WebSocketSessionService

Interface methods: `add(String key, WebSocketSession session)`, `delete(String key)`, `get(String key)`, `listAll()`, and `listAllSessionIds()`. The default `WebSocketSessionServiceDefaultImpl` stores sessions in a static `ConcurrentHashMap<String, WebSocketSession>`, which is a single-node, in-memory implementation.

## Configuration Reference

Prefix: `framework.message.web-socket`

| Property | Type | Default | Description |
| --- | --- | --- | --- |
| `framework.message.web-socket.path` | `String` | `/websocket` | WebSocket endpoint path |
| `framework.message.web-socket.allowed-origins` | `List<String>` | `["*"]` | Allowed origins passed to `setAllowedOrigins` |
| `framework.message.web-socket.client-id-key` | `String` | `CLIENT_ID` | Session attribute key holding the client ID |

## Extension and Customization

- **Custom message handling**: declare a `WebSocketHandler` bean (implement `org.springframework.web.socket.WebSocketHandler` or extend the built-in `com.lcsk42.frameworks.starter.message.websocket.handler.WebSocketHandler`). The default bean backs off because of `@ConditionalOnMissingBean`. For example:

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
        // Implement business message handling here
        super.handleTextMessage(session, message);
    }
}
```

- **Custom session storage**: declare your own `WebSocketSessionService` bean (for example backed by Redis for clustered session sharing) to replace the default in-memory implementation.
- **Custom handshake logic**: declare your own `HandshakeInterceptor` bean to replace the default `WebSocketInterceptor`.
- **Changing the client ID attribute key**: update `client-id-key`; the built-in interceptor and handler use the configured key.

## Related Documentation

- [Project root README](../../README.en.md)
- [Messaging aggregate module](../README.en.md)
- [Mail messaging module](../omega-message-mail-spring-boot-starter/README.en.md)
