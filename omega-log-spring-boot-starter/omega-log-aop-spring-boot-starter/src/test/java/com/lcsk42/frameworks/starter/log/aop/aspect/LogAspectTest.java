package com.lcsk42.frameworks.starter.log.aop.aspect;

import com.lcsk42.frameworks.starter.log.core.config.LogProperties;
import com.lcsk42.frameworks.starter.log.core.handler.LogHandler;
import com.lcsk42.frameworks.starter.log.core.model.LogRecord;
import com.lcsk42.frameworks.starter.log.core.service.LogService;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.lang.reflect.Method;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anySet;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LogAspectTest {

    static class Target {
        public String work() {
            return "ok";
        }
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    private ProceedingJoinPoint joinPoint(Method method, Target target) throws Exception {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(target);
        return joinPoint;
    }

    @Test
    void logsSuccessfulInvocation() throws Throwable {
        LogProperties properties = new LogProperties();
        LogHandler logHandler = mock(LogHandler.class);
        LogService logService = mock(LogService.class);
        Target target = new Target();
        Method method = Target.class.getDeclaredMethod("work");
        ProceedingJoinPoint joinPoint = joinPoint(method, target);
        when(joinPoint.proceed()).thenReturn("ok");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/work");
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(request, new MockHttpServletResponse()));
        when(logHandler.isRecord(method, Target.class)).thenReturn(true);
        when(logHandler.start(any(Instant.class))).thenReturn(LogRecord.start());
        LogRecord record = new LogRecord(Instant.now(), null, null, Duration.ZERO);
        when(logHandler.finish(any(), any(Instant.class), eq(properties.getIncludes()), eq(method),
                eq(Target.class))).thenReturn(record);

        LogAspect aspect = new LogAspect(properties, logHandler, logService);
        Object result = aspect.around(joinPoint);

        assertThat(result).isEqualTo("ok");
        verify(logService).handle(record);
        verify(logHandler).isRecord(method, Target.class);
    }

    @Test
    void recordsErrorMessageWhenInvocationThrows() throws Throwable {
        LogProperties properties = new LogProperties();
        LogHandler logHandler = mock(LogHandler.class);
        LogService logService = mock(LogService.class);
        Target target = new Target();
        Method method = Target.class.getDeclaredMethod("work");
        ProceedingJoinPoint joinPoint = joinPoint(method, target);
        when(joinPoint.proceed()).thenThrow(new IllegalStateException("boom"));

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/work");
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(request, new MockHttpServletResponse()));
        when(logHandler.isRecord(method, Target.class)).thenReturn(true);
        when(logHandler.start(any(Instant.class))).thenReturn(LogRecord.start());
        LogRecord record = new LogRecord(Instant.now(), null, null, Duration.ZERO);
        when(logHandler.finish(any(), any(Instant.class), anySet(), eq(method), eq(Target.class)))
                .thenReturn(record);

        LogAspect aspect = new LogAspect(properties, logHandler, logService);
        assertThatThrownBy(() -> aspect.around(joinPoint))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("boom");

        ArgumentCaptor<LogRecord> captor = ArgumentCaptor.forClass(LogRecord.class);
        verify(logService).handle(captor.capture());
        assertThat(captor.getValue().getErrorMessage()).isEqualTo("boom");
    }

    @Test
    void skipsLoggingForExcludedUrisOrNonWebContexts() throws Throwable {
        LogProperties properties = new LogProperties();
        properties.setExcludePatterns(List.of("/api/**"));
        LogHandler logHandler = mock(LogHandler.class);
        LogService logService = mock(LogService.class);
        Target target = new Target();
        Method method = Target.class.getDeclaredMethod("work");
        ProceedingJoinPoint joinPoint = joinPoint(method, target);
        when(joinPoint.proceed()).thenReturn("ok");

        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/work");
        RequestContextHolder.setRequestAttributes(
                new ServletRequestAttributes(request, new MockHttpServletResponse()));
        LogAspect aspect = new LogAspect(properties, logHandler, logService);
        assertThat(aspect.around(joinPoint)).isEqualTo("ok");
        verify(logService, never()).handle(any());

        RequestContextHolder.resetRequestAttributes();
        properties.setExcludePatterns(List.of());
        assertThat(aspect.around(joinPoint)).isEqualTo("ok");
        verify(logHandler, never()).start(any());
    }
}
