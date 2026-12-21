package com.lcsk42.frameworks.starter.web.validation;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.core.OmegaMessageSource;
import com.lcsk42.frameworks.starter.web.annotation.EnumValue;
import com.lcsk42.frameworks.starter.web.annotation.JsonString;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationI18nTest {

    enum Status implements BaseEnum<Integer> {
        ACTIVE(1, "启用");

        private final Integer value;
        private final String description;

        Status(Integer value, String description) {
            this.value = value;
            this.description = description;
        }

        @Override
        public Integer getValue() {
            return value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    static class Form {

        @EnumValue(Status.class)
        private Integer status = 99;

        @JsonString
        private String json = "not-json";
    }

    private Validator validator;
    private GenericApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("objectMapper", new ObjectMapper());
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());

        OmegaMessageSource messageSource = OmegaI18nAutoConfiguration
                .buildMessageSource(new MockEnvironment(), new I18nProperties());
        LocalValidatorFactoryBean factoryBean = new LocalValidatorFactoryBean();
        factoryBean.setValidationMessageSource(messageSource);
        factoryBean.afterPropertiesSet();
        validator = factoryBean.getValidator();
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    @Test
    void resolvesFrameworkConstraintMessagesByLocale() {
        LocaleContextHolder.setLocale(Locale.SIMPLIFIED_CHINESE);
        Set<String> zhMessages = validator.validate(new Form()).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
        assertThat(zhMessages).contains("参数值无效", "必须为有效的 JSON 字符串");

        LocaleContextHolder.setLocale(Locale.US);
        Set<String> enMessages = validator.validate(new Form()).stream()
                .map(ConstraintViolation::getMessage)
                .collect(Collectors.toSet());
        assertThat(enMessages).contains("Invalid parameter value",
                "Must be a valid JSON string");
    }
}
