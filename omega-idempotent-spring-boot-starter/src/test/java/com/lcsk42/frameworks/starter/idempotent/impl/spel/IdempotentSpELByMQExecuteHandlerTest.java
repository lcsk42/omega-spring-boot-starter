package com.lcsk42.frameworks.starter.idempotent.impl.spel;

import com.lcsk42.frameworks.starter.cache.redisson.DistributedCache;
import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.enums.IdempotentMQConsumeStatusEnum;
import com.lcsk42.frameworks.starter.idempotent.model.IdempotentContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdempotentSpELByMQExecuteHandlerTest {

    @AfterEach
    void tearDown() {
        IdempotentContext.clean();
    }

    static class MqTarget {
        @Idempotent(name = "mq-op", key = "#id", uniqueKeyPrefix = "idem", timeout = 5,
                unit = TimeUnit.SECONDS)
        public void consume(String id) {}
    }

    @Test
    @SuppressWarnings("unchecked")
    void usesAnnotationTimeoutAndSinglePrefixedKey() throws Exception {
        Method method = MqTarget.class.getDeclaredMethod("consume", String.class);
        Idempotent annotation = method.getAnnotation(Idempotent.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new MqTarget());
        when(joinPoint.getArgs()).thenReturn(new Object[] {"42"});

        DistributedCache distributedCache = mock(DistributedCache.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        when(distributedCache.getInstance()).thenReturn(redisTemplate);
        when(redisTemplate.execute(any(RedisScript.class), anyList(), any(), any()))
                .thenReturn(null);

        IdempotentSpELByMQExecuteHandler handler =
                new IdempotentSpELByMQExecuteHandler(distributedCache);
        handler.execute(joinPoint, annotation);

        verify(redisTemplate).execute(any(RedisScript.class), eq(List.of("idem:mq-op:42")),
                eq(IdempotentMQConsumeStatusEnum.CONSUMING.getStatus()), eq("5000"));

        handler.postProcessing();
        verify(distributedCache).put("idem:mq-op:42",
                IdempotentMQConsumeStatusEnum.CONSUMED.getStatus(), Duration.ofSeconds(5));

        handler.exceptionProcessing();
        verify(distributedCache).delete("idem:mq-op:42");
    }
}
