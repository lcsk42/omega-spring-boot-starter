package com.lcsk42.frameworks.starter.json.jackson.serializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import org.junit.jupiter.api.Test;

import java.math.BigInteger;

import static org.assertj.core.api.Assertions.assertThat;

class BigNumberSerializerTest {

    private final ObjectMapper mapper = new ObjectMapper();

    BigNumberSerializerTest() {
        SimpleModule module = new SimpleModule();
        module.addSerializer(Long.class, BigNumberSerializer.INSTANCE);
        module.addSerializer(Long.TYPE, BigNumberSerializer.INSTANCE);
        module.addSerializer(BigInteger.class, BigNumberSerializer.INSTANCE);
        mapper.registerModule(module);
    }

    @Test
    void safeNumbersRemainNumericAndUnsafeNumbersBecomeStrings() throws Exception {
        assertThat(mapper.writeValueAsString(0L)).isEqualTo("0");
        assertThat(mapper.writeValueAsString(-9007199254740991L))
                .isEqualTo("-9007199254740991");
        assertThat(mapper.writeValueAsString(9007199254740991L))
                .isEqualTo("9007199254740991");
        assertThat(mapper.writeValueAsString(9007199254740992L))
                .isEqualTo("\"9007199254740992\"");
        assertThat(mapper.writeValueAsString(-9007199254740992L))
                .isEqualTo("\"-9007199254740992\"");
        assertThat(mapper.writeValueAsString(new BigInteger("123456789012345678901234567890")))
                .isEqualTo("\"123456789012345678901234567890\"");
    }
}
