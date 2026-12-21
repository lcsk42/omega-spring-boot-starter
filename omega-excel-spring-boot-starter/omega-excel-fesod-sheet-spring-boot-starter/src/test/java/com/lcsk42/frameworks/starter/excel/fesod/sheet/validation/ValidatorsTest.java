package com.lcsk42.frameworks.starter.excel.fesod.sheet.validation;

import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ValidatorsTest {

    static class Model {
        @NotBlank
        public String name;
    }

    @Test
    void validatesObjectsAndRejectsNull() {
        Model invalid = new Model();
        assertThat(Validators.validate(invalid)).hasSize(1);

        Model valid = new Model();
        valid.name = "ok";
        assertThat(Validators.validate(valid)).isEmpty();

        assertThatThrownBy(() -> Validators.validate(null))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
