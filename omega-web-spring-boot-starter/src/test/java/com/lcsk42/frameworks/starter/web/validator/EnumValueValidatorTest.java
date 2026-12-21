package com.lcsk42.frameworks.starter.web.validator;

import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import com.lcsk42.frameworks.starter.web.annotation.EnumValue;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class EnumValueValidatorTest {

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

        public String getCode() {
            return "S" + value;
        }
    }

    @SuppressWarnings("unchecked")
    private EnumValue annotation(Class<? extends Enum> enumClass, String[] enumValues,
            String method) {
        EnumValue annotation = mock(EnumValue.class);
        doReturn(enumClass).when(annotation).value();
        when(annotation.enumValues()).thenReturn(enumValues);
        when(annotation.method()).thenReturn(method);
        return annotation;
    }

    @Test
    void validatesBaseEnumByValueNotName() {
        EnumValueValidator validator = new EnumValueValidator();
        validator.initialize(annotation(Status.class, new String[0], ""));

        assertThat(validator.isValid("1", null)).isTrue();
        assertThat(validator.isValid(1, null)).isTrue();
        assertThat(validator.isValid("0", null)).isTrue();
        assertThat(validator.isValid("ACTIVE", null)).isFalse();
        assertThat(validator.isValid("2", null)).isFalse();
        assertThat(validator.isValid(List.of("0", "1"), null)).isTrue();
        assertThat(validator.isValid(List.of("0", "9"), null)).isFalse();
        assertThat(validator.isValid(new String[] {"1", "0"}, null)).isTrue();
    }

    @Test
    void allowsNullValuesForBeanValidationCompatibility() {
        EnumValueValidator validator = new EnumValueValidator();
        validator.initialize(annotation(Status.class, new String[0], ""));
        assertThat(validator.isValid(null, null)).isTrue();
    }

    @Test
    void validatesConfiguredEnumValuesAndMethod() {
        EnumValueValidator valuesValidator = new EnumValueValidator();
        valuesValidator.initialize(annotation(Status.class, new String[] {"F", "M"}, ""));
        assertThat(valuesValidator.isValid("F", null)).isTrue();
        assertThat(valuesValidator.isValid("X", null)).isFalse();

        EnumValueValidator methodValidator = new EnumValueValidator();
        methodValidator.initialize(annotation(Status.class, new String[0], "getCode"));
        assertThat(methodValidator.isValid("S1", null)).isTrue();
        assertThat(methodValidator.isValid("S2", null)).isFalse();
    }

    @Test
    void returnsFalseWhenEnumClassIsNotConfigured() {
        EnumValueValidator validator = new EnumValueValidator();
        validator.initialize(annotation(Enum.class, new String[0], ""));
        assertThat(validator.isValid("anything", null)).isFalse();
    }
}
