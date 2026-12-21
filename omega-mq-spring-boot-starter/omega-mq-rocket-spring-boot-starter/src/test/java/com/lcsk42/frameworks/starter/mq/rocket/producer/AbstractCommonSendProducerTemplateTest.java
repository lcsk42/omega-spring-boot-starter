package com.lcsk42.frameworks.starter.mq.rocket.producer;

import com.lcsk42.frameworks.starter.mq.rocket.enums.DelayLevel;
import com.lcsk42.frameworks.starter.mq.rocket.model.BaseSendExtendParam;
import com.lcsk42.frameworks.starter.mq.rocket.model.MessageWrapper;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.client.producer.SendStatus;
import org.apache.rocketmq.common.message.MessageConst;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.Message;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AbstractCommonSendProducerTemplateTest {

    static class TestTemplate extends AbstractCommonSendProducerTemplate<String> {
        private final BaseSendExtendParam param;

        TestTemplate(RocketMQTemplate rocketMQTemplate, BaseSendExtendParam param) {
            super(rocketMQTemplate);
            this.param = param;
        }

        @Override
        protected BaseSendExtendParam buildBaseSendExtendParam(String messageSendEvent) {
            return param;
        }

        @Override
        protected Message<?> buildMessage(String messageSendEvent,
                BaseSendExtendParam requestParam) {
            return buildDefaultMessage(messageSendEvent, requestParam);
        }
    }

    @Test
    @SuppressWarnings("unchecked")
    void sendsMessageWithDefaultKeysTimeoutAndDelayLevel() {
        RocketMQTemplate rocketMQTemplate = mock(RocketMQTemplate.class);
        SendResult sendResult = mock(SendResult.class);
        when(sendResult.getSendStatus()).thenReturn(SendStatus.SEND_OK);
        when(rocketMQTemplate.syncSend(anyString(), org.mockito.ArgumentMatchers.any(Message.class),
                anyLong(), anyInt())).thenReturn(sendResult);

        BaseSendExtendParam param = BaseSendExtendParam.builder()
                .eventName("order-created").topic("commerce_order_topic").tag("create").build();
        TestTemplate template = new TestTemplate(rocketMQTemplate, param);

        assertThat(template.sendMessage("payload")).isSameAs(sendResult);

        ArgumentCaptor<String> destination = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<Message<?>> messageCaptor = ArgumentCaptor.forClass(Message.class);
        verify(rocketMQTemplate).syncSend(destination.capture(), messageCaptor.capture(),
                org.mockito.ArgumentMatchers
                        .eq(AbstractCommonSendProducerTemplate.DEFAULT_SEND_TIMEOUT),
                org.mockito.ArgumentMatchers.eq(DelayLevel.LEVEL_0S.getLevel()));
        assertThat(destination.getValue()).isEqualTo("commerce_order_topic:create");

        Message<?> message = messageCaptor.getValue();
        String keys = message.getHeaders().get(MessageConst.PROPERTY_KEYS, String.class);
        assertThat(keys).isNotBlank();
        assertThat(message.getHeaders().get(MessageConst.PROPERTY_TAGS, String.class))
                .isEqualTo("create");
        MessageWrapper<String> wrapper = (MessageWrapper<String>) message.getPayload();
        assertThat(wrapper.getKey()).isEqualTo(keys);
        assertThat(wrapper.getMessage()).isEqualTo("payload");
        assertThat(wrapper.getUuid()).isNotBlank();
        assertThat(wrapper.getTimestamp()).isPositive();
    }

    @Test
    @SuppressWarnings("unchecked")
    void usesConfiguredKeysTimeoutAndDelayLevelAndRethrowsFailures() {
        RocketMQTemplate rocketMQTemplate = mock(RocketMQTemplate.class);
        when(rocketMQTemplate.syncSend(anyString(), org.mockito.ArgumentMatchers.any(Message.class),
                anyLong(), anyInt())).thenThrow(new IllegalStateException("send failed"));

        BaseSendExtendParam param = BaseSendExtendParam.builder()
                .eventName("order-created").topic("commerce_order_topic").keys("order-1")
                .timeout(5000L).delayLevel(DelayLevel.LEVEL_5S).build();
        TestTemplate template = new TestTemplate(rocketMQTemplate, param);

        assertThatThrownBy(() -> template.sendMessage("payload"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("send failed");
        verify(rocketMQTemplate).syncSend(org.mockito.ArgumentMatchers.eq("commerce_order_topic"),
                org.mockito.ArgumentMatchers.any(Message.class),
                org.mockito.ArgumentMatchers.eq(5000L),
                org.mockito.ArgumentMatchers.eq(DelayLevel.LEVEL_5S.getLevel()));
    }

    @Test
    void messageWrapperFactoryPopulatesDefaults() {
        MessageWrapper<String> wrapper = MessageWrapper.of("key", "message");
        assertThat(wrapper.getKey()).isEqualTo("key");
        assertThat(wrapper.getMessage()).isEqualTo("message");
        assertThat(wrapper.getUuid()).isNotBlank();
        assertThat(wrapper.getTimestamp()).isPositive();
        assertThat(DelayLevel.LEVEL_1H.getLevel()).isEqualTo(17);
    }
}
