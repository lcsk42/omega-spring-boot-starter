package com.lcsk42.frameworks.starter.json.jackson.serializer;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.annotation.JacksonStdImpl;
import com.fasterxml.jackson.databind.ser.std.NumberSerializer;

import java.io.IOException;
import java.math.BigInteger;

/**
 * 大数值序列化器
 * <p>
 * 将 JS 取值范围之外的数值转换为字符串
 * </p>
 */
@JacksonStdImpl
public class BigNumberSerializer extends NumberSerializer {

    /**
     * 静态实例
     */
    public static final BigNumberSerializer INSTANCE = new BigNumberSerializer(Number.class);

    /**
     * JS：Number.MAX_SAFE_INTEGER
     */
    private static final long MAX_SAFE_INTEGER = 9007199254740991L;
    /**
     * JS：Number.MIN_SAFE_INTEGER
     */
    private static final long MIN_SAFE_INTEGER = -9007199254740991L;

    public BigNumberSerializer(Class<? extends Number> rawType) {
        super(rawType);
    }

    @Override
    public void serialize(Number value, JsonGenerator jsonGenerator, SerializerProvider provider)
            throws IOException {
        if (isSafeNumber(value)) {
            super.serialize(value, jsonGenerator, provider);
        } else {
            jsonGenerator.writeString(value.toString());
        }
    }

    private boolean isSafeNumber(Number value) {
        if (value instanceof BigInteger bigInteger) {
            return bigInteger.compareTo(BigInteger.valueOf(MIN_SAFE_INTEGER)) >= 0
                    && bigInteger.compareTo(BigInteger.valueOf(MAX_SAFE_INTEGER)) <= 0;
        }
        long longValue = value.longValue();
        return longValue >= MIN_SAFE_INTEGER && longValue <= MAX_SAFE_INTEGER;
    }
}
