package com.lcsk42.frameworks.starter.web.feign;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import feign.Retryer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectFactory;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.servlet.DispatcherServlet;

import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class FeignSupportConfigTest {

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void forwardsUserHeadersButSkipsHopByHopHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");
        request.addHeader("X-Custom", "value");
        request.addHeader("Host", "example.com");
        request.addHeader("Content-Length", "10");
        request.addHeader("Connection", "keep-alive");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        FeignSupportConfig config = new FeignSupportConfig(mock(ObjectFactory.class));
        RequestInterceptor interceptor = config.requestInterceptor();
        RequestTemplate template = new RequestTemplate();
        interceptor.apply(template);

        Set<String> headerNames = template.headers().keySet().stream()
                .map(String::toLowerCase)
                .collect(Collectors.toSet());
        assertThat(headerNames).contains("authorization", "x-custom")
                .doesNotContain("host", "content-length", "connection");
        assertThat(template.headers().values().stream()
                .flatMap(java.util.Collection::stream))
                .contains("Bearer token", "value");
    }

    @Test
    void configuresThreadContextInheritableWithoutRegisteringDispatcherServlet() {
        BeanPostProcessor postProcessor =
                FeignSupportConfig.dispatcherServletThreadContextPostProcessor();
        DispatcherServlet servlet = mock(DispatcherServlet.class);
        Object result = postProcessor.postProcessAfterInitialization(servlet, "dispatcherServlet");
        assertThat(result).isSameAs(servlet);
        verify(servlet).setThreadContextInheritable(true);

        FeignSupportConfig config = new FeignSupportConfig(mock(ObjectFactory.class));
        assertThat(config.feignRetryer()).isSameAs(Retryer.NEVER_RETRY);
    }
}
