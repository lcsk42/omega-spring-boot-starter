package com.lcsk42.frameworks.starter.cache.redisson;

import com.lcsk42.frameworks.starter.cache.redisson.config.RedisDistributedProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.redisson.api.RedissonClient;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StringRedisTemplateProxyTest {

    private StringRedisTemplate template;
    private ValueOperations<String, String> valueOps;
    private HashOperations<String, Object, Object> hashOps;
    private ZSetOperations<String, String> zSetOps;
    private StringRedisTemplateProxy proxy;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        template = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        hashOps = mock(HashOperations.class);
        zSetOps = mock(ZSetOperations.class);
        when(template.opsForValue()).thenReturn(valueOps);
        when(template.opsForHash()).thenReturn(hashOps);
        when(template.opsForZSet()).thenReturn(zSetOps);
        RedisDistributedProperties properties = new RedisDistributedProperties();
        properties.setTimeout(Duration.ofSeconds(30));
        proxy = new StringRedisTemplateProxy(template, properties, mock(RedissonClient.class));
    }

    @Test
    void ttlUsesMilliseconds() {
        when(template.getExpire("key", TimeUnit.MILLISECONDS)).thenReturn(1500L);
        assertThat(proxy.ttl("key")).isEqualTo(1500L);
        verify(template).getExpire("key", TimeUnit.MILLISECONDS);

        when(template.getExpire("key", TimeUnit.SECONDS)).thenReturn(2L);
        assertThat(proxy.ttl("key", TimeUnit.SECONDS)).isEqualTo(2L);
    }

    @Test
    void putAndGetUseValueOperations() {
        proxy.put("key", "value", Duration.ofSeconds(10));
        verify(valueOps).set("key", "value", 10_000_000_000L, TimeUnit.NANOSECONDS);

        when(valueOps.get("key")).thenReturn("value");
        assertThat(proxy.get("key")).isEqualTo("value");
        assertThat(proxy.get("key", String.class)).isEqualTo("value");
    }

    @Test
    void basicKeyOperationsDelegateToTemplate() {
        when(template.delete("key")).thenReturn(true);
        when(template.hasKey("key")).thenReturn(true);
        when(valueOps.increment("counter")).thenReturn(1L);
        when(valueOps.decrement("counter")).thenReturn(0L);
        when(template.expire("key", 1_000_000_000L, TimeUnit.NANOSECONDS)).thenReturn(true);

        assertThat(proxy.delete("key")).isTrue();
        assertThat(proxy.exists("key")).isTrue();
        assertThat(proxy.incr("counter")).isEqualTo(1L);
        assertThat(proxy.decr("counter")).isZero();
        assertThat(proxy.expire("key", Duration.ofSeconds(1))).isTrue();
        assertThat(proxy.getInstance()).isSameAs(template);
    }

    @Test
    void luaBasedPutOperationsReturnScriptResults() {
        when(template.execute(any(RedisScript.class), anyList(), any(), any())).thenReturn(true);
        assertThat(proxy.putIfAbsent("key", "value", Duration.ofSeconds(1))).isTrue();
        assertThat(proxy.putIfExists("key", "value", Duration.ofSeconds(1))).isTrue();

        when(template.execute(any(RedisScript.class), anyList(), any())).thenReturn(true);
        assertThat(proxy.putIfAllAbsent(List.of("a", "b"))).isTrue();
    }

    @Test
    void hashAndZsetOperationsDelegate() {
        proxy.hSet("hash", "field", "value");
        verify(hashOps).put("hash", "field", "value");

        when(hashOps.get("hash", "field")).thenReturn("value");
        assertThat(proxy.hGet("hash", "field")).isEqualTo("value");

        when(zSetOps.score("zset", "member")).thenReturn(2.5);
        assertThat(proxy.zScore("zset", "member")).isEqualTo(2.5);
        when(zSetOps.rank("zset", "member")).thenReturn(1L);
        assertThat(proxy.zRank("zset", "member")).isEqualTo(1L);
        when(zSetOps.size("zset")).thenReturn(2L);
        assertThat(proxy.zSize("zset")).isEqualTo(2L);
    }
}
