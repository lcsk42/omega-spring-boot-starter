package com.lcsk42.frameworks.starter.cache.core.serializer;

import org.springframework.beans.factory.InitializingBean;
import org.springframework.data.redis.serializer.RedisSerializer;
import org.springframework.data.redis.serializer.SerializationException;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class RedisKeySerializer implements InitializingBean, RedisSerializer<String> {

    private final String keyPrefix;

    private final String charsetName;

    private Charset charset;

    public RedisKeySerializer(String keyPrefix, String charsetName) {
        this.keyPrefix = keyPrefix;
        this.charsetName = charsetName;
    }

    @Override
    public byte[] serialize(String key) throws SerializationException {
        String builderKey = keyPrefix + key;
        return builderKey.getBytes(resolveCharset());
    }

    @Override
    public String deserialize(byte[] bytes) throws SerializationException {
        if (bytes == null) {
            return null;
        }
        return new String(bytes, resolveCharset());
    }

    @Override
    public void afterPropertiesSet() {
        charset = Charset.forName(charsetName);
    }

    private Charset resolveCharset() {
        if (charset == null) {
            charset = charsetName != null ? Charset.forName(charsetName)
                    : StandardCharsets.UTF_8;
        }
        return charset;
    }
}
