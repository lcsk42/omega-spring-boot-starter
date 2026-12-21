package com.lcsk42.frameworks.starter.message.websocket;

import com.lcsk42.frameworks.starter.message.websocket.config.WebSocketConfiguration;
import com.lcsk42.frameworks.starter.message.websocket.handler.WebSocketHandler;
import com.lcsk42.frameworks.starter.message.websocket.interceptor.WebSocketInterceptor;
import com.lcsk42.frameworks.starter.message.websocket.service.WebSocketClientService;
import com.lcsk42.frameworks.starter.message.websocket.service.WebSocketSessionService;
import com.lcsk42.frameworks.starter.message.websocket.service.impl.WebSocketSessionServiceDefaultImpl;
import org.junit.jupiter.api.Test;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.server.HandshakeInterceptor;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WebSocketSupportTest {

    static class AccessibleWebSocketHandler extends WebSocketHandler {
        AccessibleWebSocketHandler(WebSocketConfiguration configuration,
                WebSocketSessionService sessionService) {
            super(configuration, sessionService);
        }

        void receive(WebSocketSession session, TextMessage message) throws Exception {
            super.handleTextMessage(session, message);
        }
    }

    static class RecordingClientService implements WebSocketClientService {
        @Override
        public String getClientId(ServletServerHttpRequest request) {
            return "client-1";
        }
    }

    @Test
    void configurationHasSensibleDefaults() {
        WebSocketConfiguration configuration = new WebSocketConfiguration();
        assertThat(configuration.getPath()).isEqualTo("/websocket");
        assertThat(configuration.getAllowedOrigins()).containsExactly("*");
        assertThat(configuration.getClientIdKey()).isEqualTo("CLIENT_ID");
    }

    @Test
    void sessionServiceStoresAndListsSessions() {
        WebSocketSessionService service = new WebSocketSessionServiceDefaultImpl();
        WebSocketSession session = mock(WebSocketSession.class);
        service.add("c1", session);
        assertThat(service.get("c1")).isSameAs(session);
        assertThat(service.listAll()).contains(session);
        assertThat(service.listAllSessionIds()).contains("c1");
        service.delete("c1");
        assertThat(service.get("c1")).isNull();
    }

    @Test
    void handlerTracksConnectionsAndMessages() throws Exception {
        WebSocketConfiguration configuration = new WebSocketConfiguration();
        WebSocketSessionService sessionService = mock(WebSocketSessionService.class);
        AccessibleWebSocketHandler handler =
                new AccessibleWebSocketHandler(configuration, sessionService);
        WebSocketSession session = mock(WebSocketSession.class);
        Map<String, Object> attributes = new HashMap<>();
        attributes.put(configuration.getClientIdKey(), "client-1");
        when(session.getAttributes()).thenReturn(attributes);
        when(session.isOpen()).thenReturn(true);
        when(session.getId()).thenReturn("session-id");

        handler.afterConnectionEstablished(session);
        verify(sessionService).add("client-1", session);

        handler.receive(session, new TextMessage("hello"));
        handler.afterConnectionClosed(session, CloseStatus.NORMAL);
        verify(sessionService).delete("client-1");

        handler.handleTransportError(session, new IllegalStateException("error"));
        verify(session).close();

        attributes.clear();
        handler.afterConnectionEstablished(session);
        verify(sessionService).add("session-id", session);
    }

    @Test
    void interceptorSetsClientIdAttributeDuringHandshake() {
        WebSocketConfiguration configuration = new WebSocketConfiguration();
        WebSocketInterceptor interceptor =
                new WebSocketInterceptor(configuration, new RecordingClientService());
        Map<String, Object> attributes = new HashMap<>();
        MockHttpServletRequest servletRequest = new MockHttpServletRequest();
        ServletServerHttpRequest request = new ServletServerHttpRequest(servletRequest);

        boolean result = interceptor.beforeHandshake(request,
                new org.springframework.http.server.ServletServerHttpResponse(
                        new MockHttpServletResponse()),
                mock(org.springframework.web.socket.WebSocketHandler.class), attributes);

        assertThat(result).isTrue();
        assertThat(attributes).containsEntry("CLIENT_ID", "client-1");
        assertThat(interceptor).isInstanceOf(HandshakeInterceptor.class);
    }
}
