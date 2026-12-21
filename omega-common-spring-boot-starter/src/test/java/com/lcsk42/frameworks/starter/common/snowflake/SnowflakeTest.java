package com.lcsk42.frameworks.starter.common.snowflake;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SnowflakeTest {

    @Test
    void generatesUniqueIncreasingIdsAndParsesComponents() {
        Snowflake snowflake = new Snowflake(3, 7);
        Set<Long> ids = new HashSet<>();
        long previous = -1L;
        for (int i = 0; i < 200; i++) {
            long id = snowflake.nextId();
            assertThat(id).isGreaterThan(previous);
            assertThat(ids.add(id)).isTrue();
            previous = id;
        }

        long lastId = snowflake.nextId();
        SnowflakeIdInfo info = snowflake.parseId(lastId);
        assertThat(info.getWorkerId()).isEqualTo(3);
        assertThat(info.getDatacenterId()).isEqualTo(7);
        assertThat(info.getSequence()).isBetween(0L, 4095L);
        assertThat(info.getTimestamp()).isPositive();
        assertThat(snowflake.nextIdString()).isNotBlank();
    }

    @Test
    void rejectsOutOfRangeWorkerAndDatacenterIds() {
        assertThatThrownBy(() -> new Snowflake(32, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Snowflake(0, 32))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Snowflake(-1, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
