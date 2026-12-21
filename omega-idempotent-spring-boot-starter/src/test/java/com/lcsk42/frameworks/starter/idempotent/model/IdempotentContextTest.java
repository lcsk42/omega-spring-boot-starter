package com.lcsk42.frameworks.starter.idempotent.model;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class IdempotentContextTest {

    @AfterEach
    void tearDown() {
        IdempotentContext.clean();
    }

    @Test
    void storesReadsAndCleansThreadLocalContext() {
        IdempotentContext.put("key", "value");
        IdempotentContext.put("number", 123);
        assertThat(IdempotentContext.getString("key")).isEqualTo("value");
        assertThat(IdempotentContext.getKey("number")).isEqualTo(123);
        assertThat(IdempotentContext.getKey("missing")).isNull();

        IdempotentContext.putContext(Map.of("extra", "data"));
        assertThat(IdempotentContext.getString("extra")).isEqualTo("data");

        IdempotentContext.clean();
        assertThat(IdempotentContext.getMap()).isNull();
        assertThat(IdempotentContext.getKey("key")).isNull();
    }
}
