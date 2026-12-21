package com.lcsk42.frameworks.starter.log.core.filter;

import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.log.core.config.LogProperties;
import com.lcsk42.frameworks.starter.log.core.wrapper.RepeatReadRequestWrapper;
import com.lcsk42.frameworks.starter.log.core.wrapper.RepeatReadResponseWrapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class LogFilterTest {

    private GenericApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("serverProperties", new ServerProperties());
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

    @Test
    void wrapsRequestAndResponseAndCopiesBodyBack() throws Exception {
        LogProperties properties = new LogProperties();
        LogFilter filter = new LogFilter(properties);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/items");
        request.setContentType("application/json");
        request.setContent("{\"a\":1}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<HttpServletRequest> capturedRequest = new AtomicReference<>();
        AtomicReference<HttpServletResponse> capturedResponse = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> {
            capturedRequest.set((HttpServletRequest) req);
            capturedResponse.set((HttpServletResponse) res);
            res.getOutputStream().write("{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
        });

        assertThat(capturedRequest.get()).isInstanceOf(RepeatReadRequestWrapper.class);
        assertThat(capturedResponse.get()).isInstanceOf(RepeatReadResponseWrapper.class);
        assertThat(response.getContentAsByteArray())
                .isEqualTo("{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void skipsWrappingForExcludedAndErrorPaths() throws Exception {
        LogProperties properties = new LogProperties();
        properties.setExcludePatterns(List.of("/api/**"));
        LogFilter filter = new LogFilter(properties);

        MockHttpServletRequest excluded = new MockHttpServletRequest("GET", "/api/items");
        MockHttpServletResponse excludedResponse = new MockHttpServletResponse();
        AtomicReference<HttpServletRequest> captured = new AtomicReference<>();
        filter.doFilter(excluded, excludedResponse,
                (req, res) -> captured.set((HttpServletRequest) req));
        assertThat(captured.get()).isSameAs(excluded);

        MockHttpServletRequest error = new MockHttpServletRequest("GET", "/error");
        AtomicReference<HttpServletRequest> errorCaptured = new AtomicReference<>();
        filter.doFilter(error, new MockHttpServletResponse(),
                (req, res) -> errorCaptured.set((HttpServletRequest) req));
        assertThat(errorCaptured.get()).isSameAs(error);
    }
}
