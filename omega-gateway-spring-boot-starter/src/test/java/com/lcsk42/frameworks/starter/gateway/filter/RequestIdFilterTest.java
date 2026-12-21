package com.lcsk42.frameworks.starter.gateway.filter;

import com.lcsk42.frameworks.starter.core.constant.HttpHeaderConstant;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RequestIdFilterTest {

    private final RequestIdFilter filter = new RequestIdFilter();

    @Test
    void addsRequestIdWhenAbsent() {
        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenAnswer(invocation -> {
            captured.set(invocation.getArgument(0));
            return Mono.empty();
        });

        MockServerWebExchange exchange =
                MockServerWebExchange.from(MockServerHttpRequest.get("/api").build());
        filter.filter(exchange, chain).block();

        assertThat(captured.get().getRequest().getHeaders().getFirst(HttpHeaderConstant.REQUEST_ID))
                .isNotBlank();
    }

    @Test
    void keepsExistingRequestId() {
        AtomicReference<ServerWebExchange> captured = new AtomicReference<>();
        GatewayFilterChain chain = mock(GatewayFilterChain.class);
        when(chain.filter(any())).thenAnswer(invocation -> {
            captured.set(invocation.getArgument(0));
            return Mono.empty();
        });

        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api")
                        .header(HttpHeaderConstant.REQUEST_ID, "req-existing").build());
        filter.filter(exchange, chain).block();

        assertThat(captured.get().getRequest().getHeaders().getFirst(HttpHeaderConstant.REQUEST_ID))
                .isEqualTo("req-existing");
    }
}
