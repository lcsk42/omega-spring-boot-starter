package com.lcsk42.frameworks.starter.web;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.web.annotation.RawResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.MethodParameter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class GlobalResultHandlerTest {

    private final GlobalResultHandler handler = new GlobalResultHandler();
    private GenericApplicationContext context;

    @RestController
    static class DemoController {
        public String stringResult() {
            return "abc";
        }

        public Map<String, Object> mapResult() {
            return Map.of("k", "v");
        }

        public Result<String> resultResult() {
            return Result.ok("x");
        }

        @RawResponse
        public String rawResult() {
            return "raw";
        }
    }

    static class PlainController {
        public Map<String, Object> mapResult() {
            return Map.of();
        }
    }

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("objectMapper", new ObjectMapper());
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());
        MockHttpServletRequest request = new MockHttpServletRequest();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    private MethodParameter methodOf(Class<?> type, String name) throws Exception {
        return new MethodParameter(type.getDeclaredMethod(name), -1);
    }

    @Test
    void supportsOnlyRestControllerResultsThatNeedWrapping() throws Exception {
        assertThat(handler.supports(methodOf(DemoController.class, "mapResult"), null)).isTrue();
        assertThat(handler.supports(methodOf(DemoController.class, "stringResult"), null)).isTrue();
        assertThat(handler.supports(methodOf(DemoController.class, "resultResult"), null))
                .isFalse();
        assertThat(handler.supports(methodOf(DemoController.class, "rawResult"), null)).isFalse();
        assertThat(handler.supports(methodOf(PlainController.class, "mapResult"), null)).isFalse();
    }

    @Test
    void wrapsBodyIntoResultWithRequestId() throws Exception {
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        HttpHeaders headers = new HttpHeaders();
        headers.set("Request-Id", "req-1");
        when(request.getHeaders()).thenReturn(headers);
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        when(response.getHeaders()).thenReturn(new HttpHeaders());

        Map<String, Object> body = Map.of("k", "v");
        Object wrapped = handler.beforeBodyWrite(body, methodOf(DemoController.class, "mapResult"),
                MediaType.APPLICATION_JSON, null, request, response);
        assertThat(wrapped).isInstanceOf(Result.class);
        Result<?> result = (Result<?>) wrapped;
        assertThat(result.getData()).isEqualTo(body);
        assertThat(result.getRequestId()).isEqualTo("req-1");

        Object empty = handler.beforeBodyWrite(null,
                methodOf(DemoController.class, "mapResult"), MediaType.APPLICATION_JSON, null,
                request, response);
        assertThat(((Result<?>) empty).isSucceed()).isTrue();
    }

    @Test
    void convertsStringResultIntoJson() throws Exception {
        ServerHttpRequest request = mock(ServerHttpRequest.class);
        when(request.getHeaders()).thenReturn(new HttpHeaders());
        ServerHttpResponse response = mock(ServerHttpResponse.class);
        HttpHeaders responseHeaders = new HttpHeaders();
        when(response.getHeaders()).thenReturn(responseHeaders);

        Object wrapped = handler.beforeBodyWrite("abc",
                methodOf(DemoController.class, "stringResult"),
                MediaType.TEXT_PLAIN, null, request, response);
        assertThat(wrapped).isInstanceOf(String.class);
        assertThat(responseHeaders.getContentType()).isEqualTo(MediaType.APPLICATION_JSON);

        JsonNode node = new ObjectMapper().readTree(wrapped.toString());
        assertThat(node.get("data").asText()).isEqualTo("abc");
        assertThat(node.get("requestId").asText()).isNotBlank();
    }
}
