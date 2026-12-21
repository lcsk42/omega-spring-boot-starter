package com.lcsk42.frameworks.starter.crypto.api.config;

import com.lcsk42.frameworks.starter.crypto.api.filter.ApiCryptoFilter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

import static org.assertj.core.api.Assertions.assertThat;

class ApiCryptoAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ApiCryptoAutoConfiguration.class));

    @Test
    void isEnabledByDefaultAndCanBeDisabled() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(ApiCryptoProperties.class);
            assertThat(context).hasSingleBean(FilterRegistrationBean.class);
            FilterRegistrationBean<?> registration = context.getBean(FilterRegistrationBean.class);
            assertThat(registration.getFilter()).isInstanceOf(ApiCryptoFilter.class);
        });

        runner.withPropertyValues("framework.crypto.api-crypto.enabled=false").run(context -> {
            assertThat(context).doesNotHaveBean(FilterRegistrationBean.class);
            assertThat(context).doesNotHaveBean(ApiCryptoFilter.class);
        });
    }
}
