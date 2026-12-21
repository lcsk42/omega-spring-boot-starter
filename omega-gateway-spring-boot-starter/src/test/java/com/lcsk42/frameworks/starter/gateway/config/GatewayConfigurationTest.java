package com.lcsk42.frameworks.starter.gateway.config;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayConfigurationTest {

    @Test
    void hasExpectedDefaults() {
        GatewayConfiguration configuration = new GatewayConfiguration();
        assertThat(configuration.getValidateToken()).isTrue();
        assertThat(configuration.getTokenSecret()).isNull();
        assertThat(configuration.getAllowList()).isNull();

        GatewayConfiguration.HttpEndpoint endpoint = new GatewayConfiguration.HttpEndpoint();
        endpoint.setMethod("GET");
        endpoint.setPath("/public/**");
        assertThat(endpoint.getMethod()).isEqualTo("GET");
        assertThat(endpoint.getPath()).isEqualTo("/public/**");
    }
}
