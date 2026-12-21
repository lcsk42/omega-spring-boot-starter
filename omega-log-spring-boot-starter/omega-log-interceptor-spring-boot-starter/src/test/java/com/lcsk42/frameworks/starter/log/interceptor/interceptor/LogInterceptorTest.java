package com.lcsk42.frameworks.starter.log.interceptor.interceptor;

import com.lcsk42.frameworks.starter.log.core.config.LogProperties;
import com.lcsk42.frameworks.starter.log.core.handler.LogHandler;
import com.lcsk42.frameworks.starter.log.core.model.LogRecord;
import com.lcsk42.frameworks.starter.log.core.service.LogService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.method.HandlerMethod;

import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LogInterceptorTest {

    static class Target {
        public String work() {
            return "ok";
        }
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void recordsLogForHandlerMethodAndAccessLogForAllRequests() throws Exception {
        LogProperties properties = new LogProperties();
        LogHandler logHandler = mock(LogHandler.class);
        LogService logService = mock(LogService.class);
        Target target = new Target();
        Method method = Target.class.getDeclaredMethod("work");
        HandlerMethod handlerMethod = mock(HandlerMethod.class);
        when(handlerMethod.getMethod()).thenReturn(method);
        org.mockito.Mockito.doReturn(Target.class).when(handlerMethod).getBeanType();

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/work");
        MockHttpServletResponse response = new MockHttpServletResponse();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));

        when(logHandler.isRecord(method, Target.class)).thenReturn(true);
        when(logHandler.start(any(Instant.class))).thenReturn(LogRecord.start());
        LogRecord record = new LogRecord(Instant.now(), null, null, Duration.ZERO);
        when(logHandler.finish(any(), any(Instant.class), anySet(), eq(method), eq(Target.class)))
                .thenReturn(record);

        LogInterceptor interceptor = new LogInterceptor(properties, logHandler, logService);
        assertThat(interceptor.preHandle(request, response, handlerMethod)).isTrue();
        verify(logHandler).accessLogStart(any());
        verify(logHandler).start(any(Instant.class));

        interceptor.afterCompletion(request, response, handlerMethod, null);
        verify(logHandler).accessLogFinish(any());
        verify(logService).handle(record);
    }

    @Test
    void handlesNonHandlerMethodWithoutRecordingLog() {
        LogProperties properties = new LogProperties();
        LogHandler logHandler = mock(LogHandler.class);
        LogService logService = mock(LogService.class);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/static.js");
        MockHttpServletResponse response = new MockHttpServletResponse();
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request, response));

        LogInterceptor interceptor = new LogInterceptor(properties, logHandler, logService);
        assertThat(interceptor.preHandle(request, response, new Object())).isTrue();
        interceptor.afterCompletion(request, response, new Object(), null);

        verify(logHandler, never()).start(any(Instant.class));
        verify(logService, never()).handle(any());
    }
}
