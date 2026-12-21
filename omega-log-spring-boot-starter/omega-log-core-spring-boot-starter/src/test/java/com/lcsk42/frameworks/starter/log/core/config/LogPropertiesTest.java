package com.lcsk42.frameworks.starter.log.core.config;

import com.lcsk42.frameworks.starter.log.core.enums.Include;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LogPropertiesTest {

    @Test
    void hasSensibleDefaultsAndExcludePatternMatching() {
        LogProperties properties = new LogProperties();
        assertThat(properties.getAccessLog().getEnabled()).isFalse();
        assertThat(properties.getIncludes()).contains(Include.REQUEST_HEADERS,
                Include.REQUEST_PARAM, Include.RESPONSE_HEADERS, Include.RESPONSE_PARAM);
        assertThat(properties.getExcludePatterns()).isEmpty();
        assertThat(properties.isMatchExcludeUri("/anything")).isFalse();

        properties.setExcludePatterns(List.of("/actuator/**", "/doc.html"));
        assertThat(properties.isMatchExcludeUri("/actuator/health")).isTrue();
        assertThat(properties.isMatchExcludeUri("/doc.html")).isTrue();
        assertThat(properties.isMatchExcludeUri("/api/items")).isFalse();
    }
}
