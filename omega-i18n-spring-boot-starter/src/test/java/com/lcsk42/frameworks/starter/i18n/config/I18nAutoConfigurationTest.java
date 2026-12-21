package com.lcsk42.frameworks.starter.i18n.config;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.i18n.context.I18nTaskDecorator;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.i18n.core.OmegaMessageSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.MessageSourceAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.support.StaticMessageSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class I18nAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(OmegaI18nAutoConfiguration.class));

    @Test
    void registersMessageSourceResolverAndTaskDecorator() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(MessageSource.class);
            assertThat(context).hasSingleBean(I18nMessageResolver.class);
            assertThat(context).hasSingleBean(I18nTaskDecorator.class);
            I18nMessageResolver resolver = context.getBean(I18nMessageResolver.class);
            assertThat(resolver.getMessage("test.greeting", new Object[] {"Omega"},
                    Locale.SIMPLIFIED_CHINESE)).isEqualTo("你好，Omega");
            assertThat(resolver.getMessage("test.greeting", new Object[] {"Omega"}, Locale.US))
                    .isEqualTo("Hello, Omega");
            assertThat(resolver.resolve(new ClientException(BaseErrorCode.CLIENT_ERROR),
                    Locale.SIMPLIFIED_CHINESE)).isEqualTo("客户端错误：请求参数或请求头无效");
        });
    }

    @Test
    void skipsImplicitDefaultMessagesBasenameWhenBundleDoesNotExist() {
        runner.run(context -> {
            OmegaMessageSource messageSource = context.getBean(OmegaMessageSource.class);
            assertThat(messageSource.getBasenameSet()).doesNotContain("messages");
            assertThat(messageSource.getBasenameSet()).contains("i18n/omega/test/messages");
        });
    }

    @Test
    void mergesApplicationBasenamesAndLetsApplicationOverrideFrameworkMessages() {
        new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(OmegaI18nAutoConfiguration.class,
                        MessageSourceAutoConfiguration.class))
                .withPropertyValues("spring.messages.basename=app-messages")
                .run(context -> {
                    assertThat(context).hasSingleBean(MessageSource.class);
                    I18nMessageResolver resolver = context.getBean(I18nMessageResolver.class);
                    assertThat(resolver.getMessage("test.greeting", new Object[] {"Omega"},
                            Locale.SIMPLIFIED_CHINESE)).isEqualTo("应用问候，Omega");
                    assertThat(resolver.getMessage("test.greeting", new Object[] {"Omega"},
                            Locale.US)).isEqualTo("App says Omega");
                    assertThat(resolver.getMessage("test.app-only", null, Locale.US))
                            .isEqualTo("App only message");
                    assertThat(resolver.getMessage("test.base-only", null, Locale.US))
                            .isEqualTo("Base only message");
                });
    }

    @Test
    void backsOffWhenApplicationProvidesItsOwnMessageSource() {
        new ApplicationContextRunner()
                .withUserConfiguration(CustomMessageSourceConfiguration.class)
                .withConfiguration(AutoConfigurations.of(OmegaI18nAutoConfiguration.class,
                        MessageSourceAutoConfiguration.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(MessageSource.class);
                    assertThat(context).doesNotHaveBean(
                            com.lcsk42.frameworks.starter.i18n.core.OmegaMessageSource.class);
                    I18nMessageResolver resolver = context.getBean(I18nMessageResolver.class);
                    assertThat(resolver.getMessage("custom.key", null, Locale.US))
                            .isEqualTo("custom message");
                });
    }

    @Test
    void canBeDisabled() {
        runner.withPropertyValues("framework.i18n.enabled=false").run(context -> {
            assertThat(context).doesNotHaveBean(I18nMessageResolver.class);
            assertThat(context).doesNotHaveBean(
                    com.lcsk42.frameworks.starter.i18n.core.OmegaMessageSource.class);
        });
    }

    @Test
    void supportsExplicitBasenamesWhenModuleScanningIsDisabled() {
        runner.withPropertyValues("framework.i18n.scan-modules=false",
                "framework.i18n.basenames=i18n/omega/test/messages").run(context -> {
                    I18nMessageResolver resolver = context.getBean(I18nMessageResolver.class);
                    assertThat(resolver.getMessage("test.greeting", new Object[] {"Omega"},
                            Locale.US)).isEqualTo("Hello, Omega");
                    assertThat(resolver.getMessage("error.common.client-error", null, Locale.US))
                            .isEqualTo("error.common.client-error");
                });
    }

    @Configuration(proxyBeanMethods = false)
    static class CustomMessageSourceConfiguration {

        @Bean(name = "messageSource")
        MessageSource customMessageSource() {
            StaticMessageSource source = new StaticMessageSource();
            source.addMessage("custom.key", Locale.US, "custom message");
            return source;
        }
    }
}
