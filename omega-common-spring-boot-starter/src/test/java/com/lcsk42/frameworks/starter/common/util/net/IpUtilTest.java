package com.lcsk42.frameworks.starter.common.util.net;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IpUtilTest {

    @Test
    void identifiesInnerIpv4AndLocalhostIpv6() {
        assertThat(IpUtil.isInnerIpv4("192.168.1.1")).isTrue();
        assertThat(IpUtil.isInnerIpv4("10.0.0.1")).isTrue();
        assertThat(IpUtil.isInnerIpv4("0:0:0:0:0:0:0:1")).isTrue();
        assertThat(IpUtil.isInnerIpv4("8.8.8.8")).isFalse();
    }
}
