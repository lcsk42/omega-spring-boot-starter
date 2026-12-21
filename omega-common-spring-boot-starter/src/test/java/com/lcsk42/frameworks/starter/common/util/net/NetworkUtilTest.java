package com.lcsk42.frameworks.starter.common.util.net;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NetworkUtilTest {

    @Test
    void convertsIpv4ToLongAndBack() {
        assertThat(NetworkUtil.ipv4ToLong("192.168.1.1")).isEqualTo(3232235777L);
        assertThat(NetworkUtil.ipv4ToLong("127.0.0.1")).isEqualTo(2130706433L);
        assertThatThrownBy(() -> NetworkUtil.ipv4ToLong("not-an-ip"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void detectsInnerIpAndUnknownValues() {
        assertThat(NetworkUtil.isInnerIP("10.0.0.1")).isTrue();
        assertThat(NetworkUtil.isInnerIP("172.16.1.1")).isTrue();
        assertThat(NetworkUtil.isInnerIP("192.168.1.1")).isTrue();
        assertThat(NetworkUtil.isInnerIP("127.0.0.1")).isTrue();
        assertThat(NetworkUtil.isInnerIP("8.8.8.8")).isFalse();
        assertThat(NetworkUtil.isInnerIP("not-an-ip")).isFalse();

        assertThat(NetworkUtil.isUnknown(null)).isTrue();
        assertThat(NetworkUtil.isUnknown("unknown")).isTrue();
        assertThat(NetworkUtil.isUnknown("1.2.3.4")).isFalse();
        assertThat(NetworkUtil.getMultistageReverseProxyIp("unknown, 1.2.3.4"))
                .isEqualTo("1.2.3.4");
        assertThat(NetworkUtil.getMultistageReverseProxyIp("1.2.3.4")).isEqualTo("1.2.3.4");
        assertThat(NetworkUtil.getLocalhost()).isNotNull();
    }
}
