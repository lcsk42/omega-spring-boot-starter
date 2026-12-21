package com.lcsk42.frameworks.starter.web.config;

import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.web.i18n.OmegaLocaleResolver;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.LocaleResolver;

import static org.assertj.core.api.Assertions.assertThat;

class WebAutoConfigurationContextTest {

    private final WebApplicationContextRunner runner =
            new WebApplicationContextRunner().withConfiguration(
                    AutoConfigurations.of(OmegaI18nAutoConfiguration.class,
                            WebMvcAutoConfiguration.class, WebAutoConfiguration.class));

    @Test
    void registersSingleLocaleResolverWithWebMvcAutoConfiguration() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(LocaleResolver.class);
            assertThat(context.getBean(DispatcherServlet.LOCALE_RESOLVER_BEAN_NAME))
                    .isInstanceOf(OmegaLocaleResolver.class);
        });
    }
}
