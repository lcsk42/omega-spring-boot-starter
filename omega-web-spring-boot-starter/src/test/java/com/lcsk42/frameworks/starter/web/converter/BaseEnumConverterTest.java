package com.lcsk42.frameworks.starter.web.converter;

import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import org.junit.jupiter.api.Test;
import org.springframework.core.convert.converter.Converter;

import static org.assertj.core.api.Assertions.assertThat;

class BaseEnumConverterTest {

    enum Status implements BaseEnum<Integer> {
        DISABLED(0, "禁用"),
        ACTIVE(1, "启用");

        private final Integer value;
        private final String description;

        Status(Integer value, String description) {
            this.value = value;
            this.description = description;
        }

        @Override
        public Integer getValue() {
            return value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    @Test
    void convertsStringValueToEnum() {
        BaseEnumConverter<Status> converter = new BaseEnumConverter<>(Status.class);
        assertThat(converter.convert("1")).isEqualTo(Status.ACTIVE);
        assertThat(converter.convert("0")).isEqualTo(Status.DISABLED);
        assertThat(converter.convert("unknown")).isNull();
    }

    @Test
    void factoryCachesConvertersPerTargetType() {
        BaseEnumConverterFactory factory = new BaseEnumConverterFactory();
        Converter<String, Status> first = factory.getConverter(Status.class);
        Converter<String, Status> second = factory.getConverter(Status.class);
        assertThat(first).isSameAs(second);
        assertThat(first.convert("1")).isEqualTo(Status.ACTIVE);
    }
}
