package com.lcsk42.frameworks.starter.idempotent.aop;

import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.exception.RepeatConsumptionException;
import com.lcsk42.frameworks.starter.idempotent.impl.param.IdempotentParamService;
import com.lcsk42.frameworks.starter.idempotent.model.IdempotentContext;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdempotentAspectTest {

    private GenericApplicationContext context;

    @AfterEach
    void tearDown() {
        IdempotentContext.clean();
        if (context != null) {
            context.close();
        }
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    static class ParentTarget {
        @Idempotent(name = "parent")
        public String work() {
            return "ok";
        }
    }

    static class ChildTarget extends ParentTarget {
    }

    interface Api {
        @Idempotent(name = "api")
        String call();
    }

    static class ApiImpl implements Api {
        @Override
        public String call() {
            return "ok";
        }
    }

    @Test
    void findsAnnotationOnInheritedAndInterfaceMethods() throws Exception {
        Method parentMethod = ParentTarget.class.getDeclaredMethod("work");
        ProceedingJoinPoint inherited = mock(ProceedingJoinPoint.class);
        MethodSignature inheritedSignature = mock(MethodSignature.class);
        when(inherited.getSignature()).thenReturn(inheritedSignature);
        when(inheritedSignature.getMethod()).thenReturn(parentMethod);
        when(inherited.getTarget()).thenReturn(new ChildTarget());
        assertThat(IdempotentAspect.getIdempotent(inherited).name()).isEqualTo("parent");

        Method interfaceMethod = Api.class.getDeclaredMethod("call");
        ProceedingJoinPoint api = mock(ProceedingJoinPoint.class);
        MethodSignature apiSignature = mock(MethodSignature.class);
        when(api.getSignature()).thenReturn(apiSignature);
        when(apiSignature.getMethod()).thenReturn(interfaceMethod);
        when(api.getTarget()).thenReturn(new ApiImpl());
        assertThat(IdempotentAspect.getIdempotent(api).name()).isEqualTo("api");
    }

    @Test
    void executesHandlerAndPostProcessingAroundTarget() throws Throwable {
        IdempotentParamService service = mock(IdempotentParamService.class);
        context = new GenericApplicationContext();
        context.registerBean(IdempotentParamService.class, () -> service);
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());

        Method method = ParentTarget.class.getDeclaredMethod("work");
        Idempotent annotation = method.getAnnotation(Idempotent.class);
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new ParentTarget());
        when(joinPoint.proceed()).thenReturn("result");

        IdempotentAspect aspect = new IdempotentAspect();
        assertThat(aspect.around(joinPoint)).isEqualTo("result");
        verify(service).execute(joinPoint, annotation);
        verify(service).postProcessing();
    }

    @Test
    void invokesExceptionProcessingWhenTargetFails() throws Throwable {
        IdempotentParamService service = mock(IdempotentParamService.class);
        context = new GenericApplicationContext();
        context.registerBean(IdempotentParamService.class, () -> service);
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());

        Method method = ParentTarget.class.getDeclaredMethod("work");
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new ParentTarget());
        when(joinPoint.proceed()).thenThrow(new IllegalStateException("boom"));

        IdempotentAspect aspect = new IdempotentAspect();
        assertThatThrownBy(() -> aspect.around(joinPoint))
                .isInstanceOf(IllegalStateException.class);
        verify(service).exceptionProcessing();
        verify(service, never()).postProcessing();
    }

    @Test
    void handlesRepeatConsumptionException() throws Throwable {
        IdempotentParamService service = mock(IdempotentParamService.class);
        context = new GenericApplicationContext();
        context.registerBean(IdempotentParamService.class, () -> service);
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());

        Method method = ParentTarget.class.getDeclaredMethod("work");
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new ParentTarget());
        doThrow(new RepeatConsumptionException(false)).when(service).execute(any(), any());

        IdempotentAspect aspect = new IdempotentAspect();
        assertThat(aspect.around(joinPoint)).isNull();

        doThrow(new RepeatConsumptionException(true)).when(service).execute(any(), any());
        assertThatThrownBy(() -> aspect.around(joinPoint))
                .isInstanceOf(RepeatConsumptionException.class);
    }
}
