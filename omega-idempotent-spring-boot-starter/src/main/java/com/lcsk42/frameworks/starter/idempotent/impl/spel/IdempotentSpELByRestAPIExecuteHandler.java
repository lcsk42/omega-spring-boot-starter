package com.lcsk42.frameworks.starter.idempotent.impl.spel;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.aop.IdempotentAspect;
import com.lcsk42.frameworks.starter.idempotent.handler.AbstractIdempotentExecuteHandler;
import com.lcsk42.frameworks.starter.idempotent.model.IdempotentContext;
import com.lcsk42.frameworks.starter.idempotent.model.IdempotentParamWrapper;
import com.lcsk42.frameworks.starter.idempotent.util.IdempotentMessageUtils;
import com.lcsk42.frameworks.starter.idempotent.util.KeyUtil;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import org.aspectj.lang.ProceedingJoinPoint;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

/**
 * 基于 SpEL 方法验证请求幂等性，适用于 RestAPI 场景
 */
@RequiredArgsConstructor
public class IdempotentSpELByRestAPIExecuteHandler extends AbstractIdempotentExecuteHandler
        implements IdempotentSpELService {
    private final RedissonClient redissonClient;

    private final static String LOCK = "lock:spel:rest-api";

    @SneakyThrows
    @Override
    protected IdempotentParamWrapper buildWrapper(ProceedingJoinPoint joinPoint) {
        Idempotent idempotent = IdempotentAspect.getIdempotent(joinPoint);
        String key = KeyUtil.getCacheKey(joinPoint, idempotent);
        return IdempotentParamWrapper.builder().lockKey(key).joinPoint(joinPoint).build();
    }

    @Override
    public void handler(IdempotentParamWrapper wrapper) {
        // KeyUtil 已拼接 uniqueKeyPrefix，这里直接使用 lockKey 避免重复前缀
        String uniqueKey = wrapper.getLockKey();
        RLock lock = redissonClient.getLock(uniqueKey);
        if (!lock.tryLock()) {
            throw IdempotentMessageUtils.createException(wrapper.getIdempotent(),
                    BaseErrorCode.CLIENT_ERROR);
        }
        IdempotentContext.put(LOCK, lock);
    }

    @Override
    public void postProcessing() {
        RLock lock = null;
        try {
            lock = (RLock) IdempotentContext.getKey(LOCK);
        } finally {
            if (lock != null) {
                lock.unlock();
            }
        }
    }

    @Override
    public void exceptionProcessing() {
        RLock lock = null;
        try {
            lock = (RLock) IdempotentContext.getKey(LOCK);
        } finally {
            if (lock != null) {
                lock.unlock();
            }
        }
    }
}
