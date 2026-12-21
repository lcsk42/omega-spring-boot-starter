package com.lcsk42.frameworks.starter.i18n.util;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.i18n.core.OmegaMessageSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class I18nUtilTest {

    private GenericApplicationContext context;

    @BeforeEach
    void setUp() {
        I18nProperties properties = new I18nProperties();
        OmegaMessageSource messageSource =
                OmegaI18nAutoConfiguration.buildMessageSource(new MockEnvironment(), properties);
        I18nMessageResolver resolver = new I18nMessageResolver(messageSource, properties);
        context = new GenericApplicationContext();
        context.registerBean(I18nMessageResolver.class, () -> resolver);
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());
    }

    @AfterEach
    void tearDown() {
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    @Test
    void lazyResolvesMessagesThroughApplicationContext() {
        assertThat(I18nUtil.getMessage("test.greeting", new Object[] {"Omega"},
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("你好，Omega");
        assertThat(I18nUtil.getMessage("test.greeting", new Object[] {"Omega"}, Locale.US))
                .isEqualTo("Hello, Omega");
    }

    @Test
    void resolvesExceptionsAndFallsBackWithoutContext() {
        ClientException exception = new ClientException(BaseErrorCode.CLIENT_ERROR);
        assertThat(I18nUtil.resolve(exception, Locale.US))
                .isEqualTo("Client-side error: Invalid request parameters or headers");

        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
        assertThat(I18nUtil.getMessage("test.greeting", new Object[] {"Omega"}, "fallback",
                Locale.US)).isEqualTo("fallback");
        assertThat(I18nUtil.getMessage("test.greeting", new Object[] {"Omega"},
                Locale.US)).isEqualTo("test.greeting");
        assertThat(I18nUtil.resolve(exception, Locale.US)).isEqualTo(exception.getMessageKey());
    }
}
