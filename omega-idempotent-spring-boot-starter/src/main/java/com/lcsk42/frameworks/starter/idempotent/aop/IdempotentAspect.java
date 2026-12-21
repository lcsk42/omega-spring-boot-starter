package com.lcsk42.frameworks.starter.idempotent.aop;

import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.exception.IdempotentException;
import com.lcsk42.frameworks.starter.idempotent.exception.RepeatConsumptionException;
import com.lcsk42.frameworks.starter.idempotent.handler.IdempotentExecuteHandler;
import com.lcsk42.frameworks.starter.idempotent.handler.IdempotentExecuteHandlerFactory;
import com.lcsk42.frameworks.starter.idempotent.model.IdempotentContext;
import lombok.RequiredArgsConstructor;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.annotation.AnnotationUtils;

import java.lang.reflect.Method;

/**
 * 幂等切面
 */
@Aspect
@RequiredArgsConstructor
public class IdempotentAspect {

    /**
     * 幂等处理
     *
     * @param joinPoint 切点
     * @return 目标方法的执行结果
     */
    @Around("@annotation(com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent)")
    public Object around(ProceedingJoinPoint joinPoint) throws Throwable {
        Idempotent idempotent = getIdempotent(joinPoint);
        IdempotentExecuteHandler instance =
                IdempotentExecuteHandlerFactory.getInstance(idempotent.scene(), idempotent.type());
        if (instance == null) {
            throw new IdempotentException(
                    "Unsupported idempotent scene/type: " + idempotent.scene() + "/"
                            + idempotent.type());
        }
        Object resultObj;
        try {
            instance.execute(joinPoint, idempotent);
            resultObj = joinPoint.proceed();
            instance.postProcessing();
        } catch (RepeatConsumptionException ex) {
            // 触发幂等逻辑时可能有两种情况：
            // 1. 消息还在处理，但是不确定是否执行成功，那么需要返回错误，方便 RocketMQ 再次通过重试队列投递
            // 2. 消息处理成功了，该消息直接返回成功即可
            if (!ex.getError()) {
                return null;
            }
            throw ex;
        } catch (Throwable ex) {
            // 客户端消费存在异常，需要删除幂等标识方便下次 RocketMQ 再次通过重试队列投递
            instance.exceptionProcessing();
            throw ex;
        } finally {
            IdempotentContext.clean();
        }
        return resultObj;
    }

    public static Idempotent getIdempotent(ProceedingJoinPoint joinPoint) {
        MethodSignature methodSignature = (MethodSignature) joinPoint.getSignature();
        Method method = methodSignature.getMethod();
        Class<?> targetClass = joinPoint.getTarget() != null ? joinPoint.getTarget().getClass()
                : method.getDeclaringClass();
        Method targetMethod = AopUtils.getMostSpecificMethod(method, targetClass);
        Idempotent idempotent = AnnotationUtils.findAnnotation(targetMethod, Idempotent.class);
        if (idempotent == null) {
            idempotent = AnnotationUtils.findAnnotation(method, Idempotent.class);
        }
        if (idempotent == null) {
            throw new IdempotentException("Cannot find @Idempotent annotation on "
                    + targetClass.getName() + "#" + method.getName());
        }
        return idempotent;
    }
}
