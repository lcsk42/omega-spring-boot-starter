package com.lcsk42.frameworks.starter.ratelimiter.aop;

import com.lcsk42.frameworks.starter.ratelimiter.annotation.RateLimiter;
import com.lcsk42.frameworks.starter.ratelimiter.config.RateLimiterConfiguration;
import com.lcsk42.frameworks.starter.ratelimiter.enums.LimitType;
import com.lcsk42.frameworks.starter.ratelimiter.exception.RateLimiterException;
import com.lcsk42.frameworks.starter.ratelimiter.generator.RateLimiterNameGenerator;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.reflect.MethodSignature;
import org.junit.jupiter.api.Test;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateLimiterConfig;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;

import java.lang.reflect.Method;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimiterAspectTest {

    static class Target {
        public String work() {
            return "ok";
        }
    }

    private RateLimiter annotation(String name, LimitType type) {
        RateLimiter rateLimiter = mock(RateLimiter.class);
        when(rateLimiter.name()).thenReturn(name);
        when(rateLimiter.key()).thenReturn("");
        when(rateLimiter.type()).thenReturn(type);
        when(rateLimiter.rate()).thenReturn(5);
        when(rateLimiter.interval()).thenReturn(1);
        when(rateLimiter.unit()).thenReturn(java.util.concurrent.TimeUnit.SECONDS);
        when(rateLimiter.messageKey()).thenReturn("rate-limiter.custom");
        return rateLimiter;
    }

    private ProceedingJoinPoint joinPoint() throws Throwable {
        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = Target.class.getDeclaredMethod("work");
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new Target());
        when(joinPoint.getArgs()).thenReturn(new Object[0]);
        when(joinPoint.proceed()).thenReturn("ok");
        return joinPoint;
    }

    private RateLimiterAspect aspect(RedissonClient redissonClient, String name) {
        RateLimiterConfiguration configuration = new RateLimiterConfiguration();
        RateLimiterNameGenerator nameGenerator = mock(RateLimiterNameGenerator.class);
        when(nameGenerator.generate(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.any())).thenReturn(name);
        return new RateLimiterAspect(configuration, nameGenerator, redissonClient);
    }

    @Test
    void allowsRequestWhenTokenAcquiredAndUpdatesRateWhenNeeded() throws Throwable {
        String name = "rl-" + UUID.randomUUID();
        RedissonClient redissonClient = mock(RedissonClient.class);
        RRateLimiter limiter = mock(RRateLimiter.class);
        RateLimiterConfig config = mock(RateLimiterConfig.class);
        when(redissonClient.getRateLimiter("rate-limiter:" + name)).thenReturn(limiter);
        when(limiter.getConfig()).thenReturn(config);
        when(config.getRateType()).thenReturn(RateType.OVERALL);
        when(config.getRate()).thenReturn(1L);
        when(config.getRateInterval()).thenReturn(1000L);
        when(limiter.tryAcquire()).thenReturn(true);

        RateLimiterAspect aspect = aspect(redissonClient, name);
        Object result = aspect.aroundRateLimiter(joinPoint(), annotation(name, LimitType.GLOBAL));

        assertThat(result).isEqualTo("ok");
        verify(limiter).setRate(RateType.OVERALL, 5L, Duration.ofMillis(1000));
        verify(limiter).tryAcquire();
    }

    @Test
    void rejectsRequestWhenTokenNotAcquired() throws Throwable {
        String name = "rl-" + UUID.randomUUID();
        RedissonClient redissonClient = mock(RedissonClient.class);
        RRateLimiter limiter = mock(RRateLimiter.class);
        RateLimiterConfig config = mock(RateLimiterConfig.class);
        when(redissonClient.getRateLimiter("rate-limiter:" + name)).thenReturn(limiter);
        when(limiter.getConfig()).thenReturn(config);
        when(config.getRateType()).thenReturn(RateType.OVERALL);
        when(config.getRate()).thenReturn(5L);
        when(config.getRateInterval()).thenReturn(1000L);
        when(limiter.tryAcquire()).thenReturn(false);

        RateLimiterAspect aspect = aspect(redissonClient, name);
        assertThatThrownBy(
                () -> aspect.aroundRateLimiter(joinPoint(), annotation(name, LimitType.GLOBAL)))
                .isInstanceOf(RateLimiterException.class)
                .satisfies(ex -> {
                    RateLimiterException limiterException = (RateLimiterException) ex;
                    assertThat(limiterException.getMessageKey())
                            .isEqualTo("rate-limiter.custom");
                    assertThat(limiterException.getErrorCode())
                            .isEqualTo("SERVICE-COMMON-001");
                });
        verify(limiter, never()).setRate(org.mockito.ArgumentMatchers.any(),
                org.mockito.ArgumentMatchers.anyLong(),
                org.mockito.ArgumentMatchers.any(Duration.class));
    }

    @Test
    void clusterModeUsesPerClientRateTypeAndNodeSuffix() throws Throwable {
        String name = "rl-" + UUID.randomUUID();
        RedissonClient redissonClient = mock(RedissonClient.class);
        RRateLimiter limiter = mock(RRateLimiter.class);
        RateLimiterConfig config = mock(RateLimiterConfig.class);
        when(redissonClient.getId()).thenReturn("node-1");
        when(redissonClient.getRateLimiter("rate-limiter:" + name + ":node-1"))
                .thenReturn(limiter);
        when(limiter.getConfig()).thenReturn(config);
        when(config.getRateType()).thenReturn(RateType.PER_CLIENT);
        when(config.getRate()).thenReturn(5L);
        when(config.getRateInterval()).thenReturn(1000L);
        when(limiter.tryAcquire()).thenReturn(true);

        RateLimiterAspect aspect = aspect(redissonClient, name);
        assertThat(aspect.aroundRateLimiter(joinPoint(), annotation(name, LimitType.CLUSTER)))
                .isEqualTo("ok");
        verify(redissonClient).getRateLimiter("rate-limiter:" + name + ":node-1");
    }

    @Test
    void wrapsUnexpectedAcquireErrors() throws Throwable {
        String name = "rl-" + UUID.randomUUID();
        RedissonClient redissonClient = mock(RedissonClient.class);
        RRateLimiter limiter = mock(RRateLimiter.class);
        when(redissonClient.getRateLimiter(anyString())).thenReturn(limiter);
        when(limiter.getConfig()).thenThrow(new IllegalStateException("redis down"));

        RateLimiterAspect aspect = aspect(redissonClient, name);
        assertThatThrownBy(
                () -> aspect.aroundRateLimiter(joinPoint(), annotation(name, LimitType.GLOBAL)))
                .isInstanceOf(
                        com.lcsk42.frameworks.starter.convention.exception.ServiceException.class)
                .satisfies(ex -> assertThat(
                        ((com.lcsk42.frameworks.starter.convention.exception.AbstractException) ex)
                                .getMessageKey())
                        .isEqualTo("error.rate-limiter.rate-limiter-exception"));
    }
}
