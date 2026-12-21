package com.lcsk42.frameworks.starter.common.util.time;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LocalDateTimeUtilTest {

    @Test
    void toEpochMilliReturnsMilliseconds() {
        LocalDateTime time = LocalDateTime.of(2024, 1, 2, 3, 4, 5);
        Long epochMilli = LocalDateTimeUtil.toEpochMilli(time);
        assertThat(epochMilli).isEqualTo(
                time.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli());
        assertThat(LocalDateTimeUtil.toEpochMilli(null)).isNull();
    }

    @Test
    void convertsBetweenEpisodeAndLocalDateTime() {
        long epochMilli = 1_704_067_200_123L;
        LocalDateTime localDateTime = LocalDateTimeUtil.of(epochMilli);
        assertThat(LocalDateTimeUtil.of(localDateTime.atZone(ZoneId.systemDefault()).toInstant()
                .toEpochMilli())).isEqualTo(localDateTime);

        Instant instant = Instant.ofEpochMilli(epochMilli);
        assertThat(LocalDateTimeUtil.of(instant, ZoneOffset.UTC))
                .isEqualTo(LocalDateTime.ofInstant(instant, ZoneOffset.UTC));
        assertThat(LocalDateTimeUtil.of(instant, null))
                .isEqualTo(LocalDateTime.ofInstant(instant, ZoneId.systemDefault()));
        assertThat(LocalDateTimeUtil.of((Instant) null)).isNull();
    }

    @Test
    void formatsCurrentTimeAndCreatesFormatter() {
        assertThat(LocalDateTimeUtil.now()).isNotNull();
        assertThat(LocalDateTimeUtil.nowString())
                .matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}");
        assertThat(LocalDateTimeUtil.nowString(DatePattern.PURE_DATE)).matches("\\d{8}");
        assertThat(LocalDateTimeUtil.createFormatter("yyyy").format(
                LocalDateTime.of(2024, 1, 1, 0, 0))).isEqualTo("2024");
    }
}
