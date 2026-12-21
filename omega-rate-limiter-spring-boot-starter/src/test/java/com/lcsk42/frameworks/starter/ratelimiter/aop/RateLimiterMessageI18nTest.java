package com.lcsk42.frameworks.starter.ratelimiter.aop;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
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
import org.springframework.context.support.ResourceBundleMessageSource;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RateLimiterMessageI18nTest {

    static class Target {
        public String work() {
            return "ok";
        }
    }

    @Test
    void annotationDefaultMessageKeyIsBlankForI18nDefault() throws Exception {
        assertThat(RateLimiter.class.getMethod("messageKey").getDefaultValue()).isEqualTo("");
    }

    private RateLimiterException runWithMessageKey(String messageKey) throws Throwable {
        String name = "rl-" + UUID.randomUUID();
        RedissonClient redissonClient = mock(RedissonClient.class);
        RRateLimiter limiter = mock(RRateLimiter.class);
        RateLimiterConfig config = mock(RateLimiterConfig.class);
        when(redissonClient.getRateLimiter(anyString())).thenReturn(limiter);
        when(limiter.getConfig()).thenReturn(config);
        when(config.getRateType()).thenReturn(RateType.OVERALL);
        when(config.getRate()).thenReturn(5L);
        when(config.getRateInterval()).thenReturn(1000L);
        when(limiter.tryAcquire()).thenReturn(false);

        RateLimiter rateLimiter = mock(RateLimiter.class);
        when(rateLimiter.name()).thenReturn(name);
        when(rateLimiter.key()).thenReturn("");
        when(rateLimiter.type()).thenReturn(LimitType.GLOBAL);
        when(rateLimiter.rate()).thenReturn(5);
        when(rateLimiter.interval()).thenReturn(1);
        when(rateLimiter.unit()).thenReturn(TimeUnit.SECONDS);
        when(rateLimiter.messageKey()).thenReturn(messageKey);

        RateLimiterNameGenerator nameGenerator = mock(RateLimiterNameGenerator.class);
        when(nameGenerator.generate(any(), any())).thenReturn(name);
        RateLimiterAspect aspect = new RateLimiterAspect(new RateLimiterConfiguration(),
                nameGenerator, redissonClient);

        ProceedingJoinPoint joinPoint = mock(ProceedingJoinPoint.class);
        MethodSignature signature = mock(MethodSignature.class);
        Method method = Target.class.getDeclaredMethod("work");
        when(joinPoint.getSignature()).thenReturn(signature);
        when(signature.getMethod()).thenReturn(method);
        when(joinPoint.getTarget()).thenReturn(new Target());
        when(joinPoint.getArgs()).thenReturn(new Object[0]);

        try {
            aspect.aroundRateLimiter(joinPoint, rateLimiter);
        } catch (RateLimiterException ex) {
            return ex;
        }
        throw new AssertionError("Expected RateLimiterException");
    }

    @Test
    void usesDefaultKeyWhenMessageKeyBlank() throws Throwable {
        RateLimiterException exception = runWithMessageKey("");
        assertThat(exception.getMessageKey()).isEqualTo(RateLimiterAspect.DEFAULT_MESSAGE_KEY);
        assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.SERVICE_ERROR.getCode());
    }

    @Test
    void usesExplicitMessageKey() throws Throwable {
        RateLimiterException exception =
                runWithMessageKey("error.rate-limiter.rate-limiter-exception");
        assertThat(exception.getMessageKey())
                .isEqualTo("error.rate-limiter.rate-limiter-exception");
        assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.SERVICE_ERROR.getCode());
    }

    @Test
    void defaultMessageKeyResolvesInBundle() throws Throwable {
        RateLimiterException exception = runWithMessageKey("");
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("i18n/omega/rate-limiter/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        assertThat(source.getMessage(exception.getMessageKey(), null, Locale.SIMPLIFIED_CHINESE))
                .isEqualTo("操作过于频繁，请稍后再试");
        assertThat(source.getMessage(exception.getMessageKey(), null, Locale.US))
                .isEqualTo("Too many requests, please try again later");
    }
}
