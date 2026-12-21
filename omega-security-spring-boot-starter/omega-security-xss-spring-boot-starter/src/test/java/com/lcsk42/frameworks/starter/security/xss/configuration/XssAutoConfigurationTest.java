package com.lcsk42.frameworks.starter.security.xss.configuration;

import com.lcsk42.frameworks.starter.security.xss.filter.XssFilter;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

import static org.assertj.core.api.Assertions.assertThat;

class XssAutoConfigurationTest {

    private final WebApplicationContextRunner runner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(XssAutoConfiguration.class));

    @Test
    void enabledByDefaultAndDisableableWithProperty() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(XssProperties.class);
            assertThat(context).hasSingleBean(FilterRegistrationBean.class);
            FilterRegistrationBean<?> registration = context.getBean(FilterRegistrationBean.class);
            assertThat(registration.getFilter()).isInstanceOf(XssFilter.class);
        });

        runner.withPropertyValues("framework.security.xss.enabled=false").run(context -> {
            assertThat(context).doesNotHaveBean(FilterRegistrationBean.class);
        });

        runner.withPropertyValues("framework.security.xss.enabled=true").run(context -> {
            assertThat(context).hasSingleBean(FilterRegistrationBean.class);
        });
    }
}
