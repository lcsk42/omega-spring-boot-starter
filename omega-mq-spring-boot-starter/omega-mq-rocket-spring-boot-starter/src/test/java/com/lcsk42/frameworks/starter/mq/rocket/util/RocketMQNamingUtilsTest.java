package com.lcsk42.frameworks.starter.mq.rocket.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RocketMQNamingUtilsTest {

    @Test
    void validatesBaseNames() {
        assertThat(RocketMQNamingUtils.isValidBaseName("order")).isTrue();
        assertThat(RocketMQNamingUtils.isValidBaseName("order-center")).isTrue();
        assertThat(RocketMQNamingUtils.isValidBaseName("order_center")).isTrue();
        assertThat(RocketMQNamingUtils.isValidBaseName("Order")).isFalse();
        assertThat(RocketMQNamingUtils.isValidBaseName("-order")).isFalse();
        assertThat(RocketMQNamingUtils.isValidBaseName("")).isFalse();
        assertThat(RocketMQNamingUtils.isValidBaseName(null)).isFalse();
    }

    @Test
    void generatedNamesAreValidFullNames() {
        String topic = RocketMQNamingUtils.buildTopicName("commerce", "order");
        String tag = RocketMQNamingUtils.buildTagName("commerce", "order", "create");
        String producer = RocketMQNamingUtils.buildProducerGroupName("commerce", "order", "create");
        String consumer = RocketMQNamingUtils.buildConsumerGroupName("commerce", "order", "create");

        assertThat(topic).isEqualTo("commerce_order_topic");
        assertThat(tag).isEqualTo("commerce_order_create_tag");
        assertThat(producer).isEqualTo("commerce_order_create_pg");
        assertThat(consumer).isEqualTo("commerce_order_create_cg");
        assertThat(RocketMQNamingUtils.isValidFullName(topic)).isTrue();
        assertThat(RocketMQNamingUtils.isValidFullName(tag)).isTrue();
        assertThat(RocketMQNamingUtils.isValidFullName(producer)).isTrue();
        assertThat(RocketMQNamingUtils.isValidFullName(consumer)).isTrue();
        assertThat(RocketMQNamingUtils.isValidFullName("commerce_order_unknown")).isFalse();
    }

    @Test
    void rejectsInvalidBaseNames() {
        assertThatThrownBy(() -> RocketMQNamingUtils.buildTopicName("Commerce", "order"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> RocketMQNamingUtils.buildTagName("commerce", "order", "-create"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
