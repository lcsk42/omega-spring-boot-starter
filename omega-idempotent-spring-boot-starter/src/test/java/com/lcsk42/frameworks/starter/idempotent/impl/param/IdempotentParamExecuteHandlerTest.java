package com.lcsk42.frameworks.starter.idempotent.impl.param;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.common.util.UserContext;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.convention.model.BaseUserInfoDTO;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.model.IdempotentContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdempotentParamExecuteHandlerTest {

    private GenericApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("objectMapper", new ObjectMapper());
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/pay");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        UserContext.removeUser();
        IdempotentContext.clean();
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    private Idempotent annotation() {
        Idempotent idempotent = mock(Idempotent.class);
        when(idempotent.messageKey()).thenReturn("idempotent.custom");
        return idempotent;
    }

    private ProceedingJoinPoint joinPoint() {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        when(joinPoint.getArgs()).thenReturn(new Object[] {"a"});
        return joinPoint;
    }

    @Test
    void acquiresLockAndReleasesOnExceptionProcessing() {
        RedissonClient redissonClient = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(redissonClient.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock()).thenReturn(true);
        UserContext.setUser(BaseUserInfoDTO.of(1L, "tester", "token"));
        IdempotentParamExecuteHandler handler = new IdempotentParamExecuteHandler(redissonClient);

        handler.execute(joinPoint(), annotation());
        verify(lock).tryLock();

        handler.exceptionProcessing();
        verify(lock).unlock();
    }

    @Test
    void releasesLockOnPostProcessingAndHandlesMissingUser() {
        RedissonClient redissonClient = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(redissonClient.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock()).thenReturn(true);
        IdempotentParamExecuteHandler handler = new IdempotentParamExecuteHandler(redissonClient);

        handler.execute(joinPoint(), annotation());
        handler.postProcessing();
        verify(lock).unlock();
    }

    @Test
    void throwsClientExceptionWhenLockCannotBeAcquired() {
        RedissonClient redissonClient = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(redissonClient.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock()).thenReturn(false);
        IdempotentParamExecuteHandler handler = new IdempotentParamExecuteHandler(redissonClient);

        assertThatThrownBy(() -> handler.execute(joinPoint(), annotation()))
                .isInstanceOf(ClientException.class)
                .satisfies(ex -> {
                    ClientException clientException = (ClientException) ex;
                    assertThat(clientException.getMessageKey()).isEqualTo("idempotent.custom");
                    assertThat(clientException.getErrorCode())
                            .isEqualTo("CLIENT-COMMON-001");
                });
    }
}
