package com.lcsk42.frameworks.starter.json.jackson.serializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.annotation.JacksonStdImpl;
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import org.apache.commons.lang3.ClassUtils;
import org.apache.commons.lang3.reflect.FieldUtils;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.Objects;

/**
 * 枚举接口 BaseEnum 反序列化器
 */
@SuppressWarnings("rawtypes")
@JacksonStdImpl
public class BaseEnumDeserializer extends JsonDeserializer<BaseEnum> {

    /**
     * 静态实例（兼容旧用法，此时通过字段上下文推断枚举类型）
     */
    public static final BaseEnumDeserializer INSTANCE = new BaseEnumDeserializer();

    /**
     * 目标枚举类型；由 {@link SimpleDeserializersWrapper} 按具体枚举类型创建
     */
    private final Class<? extends BaseEnum> enumClass;

    public BaseEnumDeserializer() {
        this(null);
    }

    public BaseEnumDeserializer(Class<? extends BaseEnum> enumClass) {
        this.enumClass = enumClass;
    }

    @Override
    public BaseEnum deserialize(JsonParser jsonParser,
            DeserializationContext deserializationContext)
            throws IOException {
        String value = jsonParser.getText();
        if (enumClass != null) {
            return this.getEnum(enumClass, value);
        }
        // 兼容旧用法：通过当前字段上下文推断枚举类型
        if (jsonParser.getCurrentValue() == null) {
            return null;
        }
        Class<?> targetClass = jsonParser.getCurrentValue().getClass();
        String fieldName = jsonParser.getCurrentName();
        Field field = FieldUtils.getDeclaredField(targetClass, fieldName, true);
        if (field == null) {
            return null;
        }
        return this.getEnum(field.getType(), value);
    }

    /**
     * 通过值获取枚举实例，获取不到时为 {@code null}
     *
     * @param fieldTypeClass 枚举类型
     * @param value 字段值
     * @return 对应枚举实例，获取不到时为 {@code null}
     */
    private BaseEnum getEnum(Class<?> fieldTypeClass, String value) {
        if (fieldTypeClass == null || !ClassUtils.isAssignable(fieldTypeClass, BaseEnum.class)) {
            return null;
        }
        Object[] enumConstants = fieldTypeClass.getEnumConstants();
        if (enumConstants == null) {
            return null;
        }
        for (Object enumConstant : enumConstants) {
            BaseEnum baseEnum = (BaseEnum) enumConstant;
            if (Objects.equals(String.valueOf(baseEnum.getValue()), value)) {
                return baseEnum;
            }
        }
        return null;
    }
}
