package com.lcsk42.frameworks.starter.idempotent.impl.spel;

import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.model.IdempotentContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.lang.reflect.Method;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdempotentSpELByRestAPIExecuteHandlerTest {

    @AfterEach
    void tearDown() {
        IdempotentContext.clean();
    }

    static class ApiTarget {
        @Idempotent(name = "op", key = "#id", uniqueKeyPrefix = "idem")
        public void run(String id) {}
    }

    @Test
    void usesSinglePrefixedKeyAndUnlocksOnException() throws Exception {
        Method method = ApiTarget.class.getDeclaredMethod("run", String.class);
        Idempotent annotation = method.getAnnotation(Idempotent.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new ApiTarget());
        when(joinPoint.getArgs()).thenReturn(new Object[] {"123"});

        RedissonClient redissonClient = mock(RedissonClient.class);
        RLock lock = mock(RLock.class);
        when(redissonClient.getLock(anyString())).thenReturn(lock);
        when(lock.tryLock()).thenReturn(true);

        IdempotentSpELByRestAPIExecuteHandler handler =
                new IdempotentSpELByRestAPIExecuteHandler(redissonClient);
        handler.execute(joinPoint, annotation);

        verify(redissonClient).getLock("idem:op:123");
        handler.exceptionProcessing();
        verify(lock).unlock();
    }
}
