package com.lcsk42.frameworks.starter.core;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class SingletonTest {

    @Test
    void putAndGetByNameAndType() {
        String key = "test-key-" + UUID.randomUUID();
        Object value = new Object();
        Singleton.put(key, value);
        Object stored = Singleton.get(key);
        assertThat(stored).isSameAs(value);

        Object typed = new StringBuilder("builder");
        Singleton.put(typed);
        Object storedTyped = Singleton.get(StringBuilder.class.getName());
        assertThat(storedTyped).isSameAs(typed);
    }

    @Test
    void supplierIsOnlyInvokedOnceAndNullResultIsNotCached() {
        String key = "supplier-" + UUID.randomUUID();
        AtomicInteger counter = new AtomicInteger();
        String first = (String) Singleton.get(key, () -> "created-" + counter.incrementAndGet());
        String second = (String) Singleton.get(key, () -> "created-" + counter.incrementAndGet());
        assertThat(first).isEqualTo("created-1");
        assertThat(second).isEqualTo(first);
        assertThat(counter).hasValue(1);

        String nullKey = "null-supplier-" + UUID.randomUUID();
        Object nullResult = Singleton.get(nullKey, () -> null);
        Object storedNull = Singleton.get(nullKey);
        assertThat(nullResult).isNull();
        assertThat(storedNull).isNull();
    }
}
