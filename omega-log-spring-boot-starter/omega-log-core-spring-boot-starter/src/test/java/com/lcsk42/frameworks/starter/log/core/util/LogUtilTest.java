package com.lcsk42.frameworks.starter.log.core.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.core.constant.HttpHeaderConstant;
import com.lcsk42.frameworks.starter.log.core.enums.Include;
import com.lcsk42.frameworks.starter.log.core.wrapper.RepeatReadRequestWrapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class LogUtilTest {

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
        RequestContextHolder.resetRequestAttributes();
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    @Test
    void readsRequestInformationFromCurrentContext() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/items");
        request.addHeader("X-Test", "value");
        request.addHeader(HttpHeaderConstant.REQUEST_ID, "req-1");
        request.setQueryString("a=1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        assertThat(LogUtil.getRequestMethod()).isEqualTo("POST");
        assertThat(LogUtil.getRequestPath()).isEqualTo("/api/items");
        assertThat(LogUtil.getRequestId()).isEqualTo("req-1");
        assertThat(LogUtil.getRequestHeaders()).containsEntry("X-Test", "value");
        assertThat(LogUtil.getRequestUrl()).hasToString("http://localhost/api/items?a=1");
        assertThat(LogUtil.getRequestIp()).isNotNull();

        request.removeHeader(HttpHeaderConstant.REQUEST_ID);
        assertThat(LogUtil.getRequestId()).isNotBlank().isNotEqualTo("req-1");
    }

    @Test
    void handlesJsonBodyAndParameters() throws Exception {
        MockHttpServletRequest original = new MockHttpServletRequest("POST", "/api/items");
        original.setContentType("application/json");
        original.setContent("{\"a\":1,\"b\":\"text\"}".getBytes());
        RepeatReadRequestWrapper wrapper = new RepeatReadRequestWrapper(original);
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(wrapper));

        String body = LogUtil.getRequestBody();
        assertThat(body).isEqualTo("{\"a\":1,\"b\":\"text\"}");
        assertThat(LogUtil.getRequestBody()).isEqualTo(body);

        Map<String, Object> params = LogUtil.getRequestParams();
        assertThat(params).containsEntry("a", 1).containsEntry("b", "text");
    }

    @Test
    void matchesPathsAndIncludes() {
        assertThat(LogUtil.isMatch("/api/items", "/api/**")).isTrue();
        assertThat(LogUtil.isMatch("/other", "/api/**")).isFalse();
        assertThat(LogUtil.contains(Set.of(Include.ALL), Include.DESCRIPTION)).isTrue();
        assertThat(LogUtil.contains(Set.of(Include.DESCRIPTION), Include.DESCRIPTION)).isTrue();
        assertThat(LogUtil.contains(Set.of(Include.MODULE), Include.DESCRIPTION)).isFalse();
    }

    @Test
    void returnsNullWhenRequestContextIsMissing() {
        assertThat(LogUtil.getRequestAttributes()).isNull();
        assertThat(LogUtil.getRequest()).isNull();
        assertThat(LogUtil.getRequestMethod()).isNull();
        assertThat(LogUtil.getRequestPath()).isNull();
        assertThat(LogUtil.getRequestUrl()).isNull();
        assertThat(LogUtil.getRequestId()).isNull();
        assertThat(LogUtil.getResponseStatus()).isEqualTo(-1);
    }
}
