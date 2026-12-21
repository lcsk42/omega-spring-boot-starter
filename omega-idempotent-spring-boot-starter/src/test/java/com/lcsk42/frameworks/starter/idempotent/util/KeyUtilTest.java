package com.lcsk42.frameworks.starter.idempotent.util;

import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.exception.IdempotentException;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KeyUtilTest {

    static class Target {
        public String get(String id) {
            return id;
        }
    }

    private Idempotent annotation(String name, String key, String prefix) {
        Idempotent idempotent = mock(Idempotent.class);
        when(idempotent.name()).thenReturn(name);
        when(idempotent.key()).thenReturn(key);
        when(idempotent.uniqueKeyPrefix()).thenReturn(prefix);
        return idempotent;
    }

    @Test
    void buildsCacheKeyWithPrefixNameAndEvaluatedExpression() throws Exception {
        Method method = Target.class.getDeclaredMethod("get", String.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new Target());
        when(joinPoint.getArgs()).thenReturn(new Object[] {"123"});

        String key = KeyUtil.getCacheKey(joinPoint, annotation("op", "#id", "idem"));
        assertThat(key).isEqualTo("idem:op:123");
    }

    @Test
    void throwsWhenExpressionCannotBeEvaluated() throws Exception {
        Method method = Target.class.getDeclaredMethod("get", String.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new Target());
        when(joinPoint.getArgs()).thenReturn(new Object[] {"123"});

        assertThatThrownBy(() -> KeyUtil.getCacheKey(joinPoint, annotation("op", "#missing", "")))
                .isInstanceOf(IdempotentException.class);
    }
}
