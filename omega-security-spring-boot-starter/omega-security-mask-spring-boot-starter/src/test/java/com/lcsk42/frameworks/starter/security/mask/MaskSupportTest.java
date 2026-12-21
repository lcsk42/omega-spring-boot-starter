package com.lcsk42.frameworks.starter.security.mask;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.security.mask.annotation.JsonMask;
import com.lcsk42.frameworks.starter.security.mask.enums.MaskType;
import com.lcsk42.frameworks.starter.security.mask.strategy.MaskStrategy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MaskSupportTest {

    static class User {
        @JsonMask(MaskType.MOBILE_PHONE)
        public String phone = "13512342210";
        @JsonMask(value = MaskType.CUSTOM, left = 2, right = 2, character = '#')
        public String code = "12345";
        @JsonMask(MaskType.PASSWORD)
        public String password = "secret";
        @JsonMask(MaskType.EMAIL)
        public String email = "alice@example.com";
        public String plain = "visible";
    }

    static class ReverseStrategy implements MaskStrategy {
        @Override
        public String mask(String originalString, char maskingChar, int left, int right) {
            return "masked";
        }
    }

    static class StrategyUser {
        @JsonMask(strategy = ReverseStrategy.class)
        public String value = "abc";
    }

    @AfterEach
    void tearDown() {
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    @Test
    void maskTypesProduceExpectedResults() {
        assertThat(MaskType.MOBILE_PHONE.mask("13512342210", '*', 0, 0)).isEqualTo("135****2210");
        assertThat(MaskType.EMAIL.mask("alice@example.com", '*', 0, 0))
                .isEqualTo("a****@example.com");
        assertThat(MaskType.ID_CARD.mask("110101199001011234", '*', 0, 0))
                .startsWith("1").endsWith("34").hasSize(18);
        assertThat(MaskType.CHINESE_NAME.mask("张三丰", '*', 0, 0)).isEqualTo("张**");
        assertThat(MaskType.PASSWORD.mask("secret", '*', 0, 0)).isEqualTo("******");
        assertThat(MaskType.CUSTOM.mask("123456", '#', 2, 2)).isEqualTo("12##56");
        assertThat(MaskType.MOBILE_PHONE.mask("12345", '*', 0, 0)).isEqualTo("12345");
        assertThat(MaskType.BANK_CARD.mask("12342222333344446789", '*', 0, 0))
                .contains(" ").contains("*");
        assertThatThrownBy(() -> MaskType.CUSTOM.mask("abc", '*', -1, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void jsonMaskSerializerMasksAnnotatedFields() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        JsonNode json = mapper.readTree(mapper.writeValueAsString(new User()));
        assertThat(json.get("phone").asText()).isEqualTo("135****2210");
        assertThat(json.get("code").asText()).isEqualTo("12#45");
        assertThat(json.get("password").asText()).isEqualTo("******");
        assertThat(json.get("email").asText()).isEqualTo("a****@example.com");
        assertThat(json.get("plain").asText()).isEqualTo("visible");
    }

    @Test
    void customStrategyBeanIsResolvedFromApplicationContext() throws Exception {
        GenericApplicationContext context = new GenericApplicationContext();
        context.registerBean(ReverseStrategy.class, ReverseStrategy::new);
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode json = mapper.readTree(mapper.writeValueAsString(new StrategyUser()));
            assertThat(json.get("value").asText()).isEqualTo("masked");
        } finally {
            context.close();
        }
    }
}
