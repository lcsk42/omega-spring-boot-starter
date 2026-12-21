package com.lcsk42.frameworks.starter.cache.core;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CacheDefaultMethodsTest {

    @Test
    void defaultPutUsesTimeoutOverloadInsteadOfPutIfAbsent() {
        Cache cache = mock(Cache.class, CALLS_REAL_METHODS);
        Duration timeout = Duration.ofSeconds(30);
        doReturn(timeout).when(cache).getDefaultTimeOut();

        cache.put("key", "value");

        verify(cache).put(eq("key"), eq("value"), eq(timeout));
    }

    @Test
    void defaultPutIfAbsentAndPutIfExistsUseTimeoutOverload() {
        Cache cache = mock(Cache.class, CALLS_REAL_METHODS);
        Duration timeout = Duration.ofSeconds(10);
        doReturn(timeout).when(cache).getDefaultTimeOut();
        when(cache.putIfAbsent("a", "1", timeout)).thenReturn(true);
        when(cache.putIfExists("a", "2", timeout)).thenReturn(false);

        assertThat(cache.putIfAbsent("a", "1")).isTrue();
        assertThat(cache.putIfExists("a", "2")).isFalse();
    }

    @Test
    void getOrDefaultFallsBackWhenValueIsMissing() {
        Cache cache = mock(Cache.class, CALLS_REAL_METHODS);
        when(cache.get("missing", String.class)).thenReturn(null);
        when(cache.get("present", String.class)).thenReturn("value");

        assertThat(cache.getOrDefault("missing", String.class, "default")).isEqualTo("default");
        assertThat(cache.getOrDefault("present", String.class, "default")).isEqualTo("value");
        assertThat(cache.getOrDefault("missing", "default")).isEqualTo("default");
    }

    @Test
    void getWithClassDelegatesToTypedImplementation() {
        Cache cache = mock(Cache.class, CALLS_REAL_METHODS);
        when(cache.get("key", String.class)).thenReturn("value");
        assertThat(cache.get("key")).isEqualTo("value");
        assertThat(cache.getOrDefault("key", "default")).isEqualTo("value");
    }
}
