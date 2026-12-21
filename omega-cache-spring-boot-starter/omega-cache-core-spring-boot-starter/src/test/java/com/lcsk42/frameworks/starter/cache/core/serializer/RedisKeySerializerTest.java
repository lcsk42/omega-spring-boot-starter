package com.lcsk42.frameworks.starter.cache.core.serializer;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class RedisKeySerializerTest {

    @Test
    void serializesAndDeserializesWithPrefixAndCharset() throws Exception {
        RedisKeySerializer serializer = new RedisKeySerializer("omega:", "UTF-8");
        serializer.afterPropertiesSet();

        byte[] bytes = serializer.serialize("key:中文");
        assertThat(bytes).isEqualTo("omega:key:中文".getBytes(StandardCharsets.UTF_8));
        assertThat(serializer.deserialize(bytes)).isEqualTo("omega:key:中文");
        assertThat(serializer.deserialize(null)).isNull();
    }

    @Test
    void worksWithoutExplicitInitialization() {
        RedisKeySerializer serializer = new RedisKeySerializer("prefix:", "UTF-8");
        byte[] bytes = serializer.serialize("key");
        assertThat(serializer.deserialize(bytes)).isEqualTo("prefix:key");
    }
}
