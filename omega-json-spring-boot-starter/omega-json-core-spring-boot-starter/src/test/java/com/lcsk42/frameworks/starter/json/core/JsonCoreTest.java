package com.lcsk42.frameworks.starter.json.core;

import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import com.lcsk42.frameworks.starter.json.core.enums.BigNumberSerializeMode;
import com.lcsk42.frameworks.starter.json.core.exception.JSONException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JsonCoreTest {

    @Test
    void bigNumberModeImplementsBaseEnum() {
        assertThat(BigNumberSerializeMode.FLEXIBLE.getValue()).isEqualTo("flexible");
        assertThat(BigNumberSerializeMode.FLEXIBLE.getDescription()).isNotBlank();
        assertThat(BaseEnum.fromValue("toString", BigNumberSerializeMode.class))
                .isEqualTo(BigNumberSerializeMode.TO_STRING);
        assertThat(BigNumberSerializeMode.values()).hasSize(3);
    }

    @Test
    void jsonExceptionCarriesMessage() {
        JSONException exception = new JSONException("bad json");
        assertThat(exception.getErrorMessage()).isEqualTo("bad json");
        assertThat(exception.getErrorCode()).isNotBlank();
    }
}
