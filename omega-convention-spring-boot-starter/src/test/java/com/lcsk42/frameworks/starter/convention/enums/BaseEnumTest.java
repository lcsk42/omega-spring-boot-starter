package com.lcsk42.frameworks.starter.convention.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BaseEnumTest {

    @Getter
    @AllArgsConstructor
    enum TestEnum implements BaseEnum<Integer> {
        ENABLED(1, "启用"),
        DISABLED(0, "禁用");

        private final Integer value;
        private final String description;
    }

    @Test
    void fromValueFindsMatchingEnum() {
        TestEnum enabled = BaseEnum.fromValue(1, TestEnum.class);
        TestEnum disabled = BaseEnum.fromValue(0, TestEnum.class);
        TestEnum missing = BaseEnum.fromValue(9, TestEnum.class);
        assertThat(enabled).isEqualTo(TestEnum.ENABLED);
        assertThat(disabled).isEqualTo(TestEnum.DISABLED);
        assertThat(missing).isNull();
    }

    @Test
    void fromDescriptionFindsMatchingEnum() {
        TestEnum enabled = BaseEnum.fromDescription("启用", TestEnum.class);
        TestEnum missing = BaseEnum.fromDescription("不存在", TestEnum.class);
        assertThat(enabled).isEqualTo(TestEnum.ENABLED);
        assertThat(missing).isNull();
    }

    @Test
    void validatesValueAndRejectsNullEnumClass() {
        assertThat(TestEnum.ENABLED.isValidValue(1, TestEnum.class)).isTrue();
        assertThat(TestEnum.ENABLED.isValidValue(2, TestEnum.class)).isFalse();
        assertThatThrownBy(() -> BaseEnum.fromValue(1, null))
                .isInstanceOf(NullPointerException.class);
    }
}
