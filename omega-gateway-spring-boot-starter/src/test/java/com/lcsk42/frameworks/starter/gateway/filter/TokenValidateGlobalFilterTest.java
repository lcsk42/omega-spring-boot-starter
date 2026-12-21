package com.lcsk42.frameworks.starter.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.common.util.JwtUtil;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.gateway.config.GatewayConfiguration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TokenValidateGlobalFilterTest {

    private static final String SECRET = "01234567890123456789012345678901";

    private GenericApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("objectMapper", new ObjectMapper());
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());
    }

    @AfterEach
    void tearDown() {
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    private GatewayFilterChain chain(AtomicReference<ServerWebExchange> exchangeRef) {
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenAnswer(invocation -> {
            exchangeRef.set(invocation.getArgument(0));
            return Mono.empty();
        });
        return chain;
    }

    @Test
    void allowsDocumentEndpointsAndConfiguredAllowList() {
        GatewayConfiguration configuration = new GatewayConfiguration();
        configuration.setAllowList(List.of(endpoint("GET", "/public/**")));
        TokenValidateGlobalFilter filter = new TokenValidateGlobalFilter(configuration);

        AtomicReference<ServerWebExchange> exchangeRef = new AtomicReference<>();
        MockServerWebExchange docExchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/doc.html").build());
        filter.filter(docExchange, chain(exchangeRef)).block();
        assertThat(exchangeRef.get()).isNotNull();

        exchangeRef.set(null);
        MockServerWebExchange faviconExchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/favicon.ico").build());
        filter.filter(faviconExchange, chain(exchangeRef)).block();
        assertThat(exchangeRef.get()).isNotNull();

        exchangeRef.set(null);
        MockServerWebExchange allowedExchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/public/info").build());
        filter.filter(allowedExchange, chain(exchangeRef)).block();
        assertThat(exchangeRef.get()).isNotNull();
    }

    @Test
    void rejectsMissingOrInvalidToken() {
        GatewayConfiguration configuration = new GatewayConfiguration();
        configuration.setTokenSecret(SECRET);
        TokenValidateGlobalFilter filter = new TokenValidateGlobalFilter(configuration);

        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        MockServerWebExchange exchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/api/items").build());
        filter.filter(exchange, chain).block();

        verify(chain, never()).filter(any());
        assertThat(exchange.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(exchange.getResponse().getBodyAsString().block()).contains("Unauthorized");
    }

    @Test
    void allowsValidJwtAndSkipsValidationWhenDisabled() {
        GatewayConfiguration configuration = new GatewayConfiguration();
        configuration.setTokenSecret(SECRET);
        String token = JwtUtil.TOKEN_PREFIX
                + JwtUtil.generateToken(Map.of("id", 1L), SECRET);
        TokenValidateGlobalFilter filter = new TokenValidateGlobalFilter(configuration);

        AtomicReference<ServerWebExchange> exchangeRef = new AtomicReference<>();
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api/items")
                        .header(HttpHeaders.AUTHORIZATION, token).build());
        filter.filter(exchange, chain(exchangeRef)).block();
        assertThat(exchangeRef.get()).isNotNull();

        configuration.setValidateToken(false);
        exchangeRef.set(null);
        MockServerWebExchange noTokenExchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/api/items").build());
        filter.filter(noTokenExchange, chain(exchangeRef)).block();
        assertThat(exchangeRef.get()).isNotNull();
    }

    private GatewayConfiguration.HttpEndpoint endpoint(String method, String path) {
        GatewayConfiguration.HttpEndpoint endpoint = new GatewayConfiguration.HttpEndpoint();
        endpoint.setMethod(method);
        endpoint.setPath(path);
        return endpoint;
    }
}
