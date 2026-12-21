package com.lcsk42.frameworks.starter.log.aop.aspect;

import com.lcsk42.frameworks.starter.log.core.config.LogProperties;
import com.lcsk42.frameworks.starter.log.core.handler.LogHandler;
import com.lcsk42.frameworks.starter.log.core.model.AccessLogContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccessLogAspectTest {

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void recordsAccessLogAroundControllerMethods() throws Throwable {
        LogProperties properties = new LogProperties();
        LogHandler logHandler = mock(LogHandler.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.proceed()).thenReturn("ok");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/items");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));

        AccessLogAspect aspect = new AccessLogAspect(properties, logHandler);
        assertThat(aspect.around(joinPoint)).isEqualTo("ok");
        verify(logHandler).accessLogStart(any(AccessLogContext.class));
        verify(logHandler).accessLogFinish(any(AccessLogContext.class));
    }

    @Test
    void skipsAccessLogWithoutWebContext() throws Throwable {
        LogProperties properties = new LogProperties();
        LogHandler logHandler = mock(LogHandler.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.proceed()).thenReturn("ok");

        AccessLogAspect aspect = new AccessLogAspect(properties, logHandler);
        assertThat(aspect.around(joinPoint)).isEqualTo("ok");
        verify(logHandler, never()).accessLogStart(any());
    }
}
