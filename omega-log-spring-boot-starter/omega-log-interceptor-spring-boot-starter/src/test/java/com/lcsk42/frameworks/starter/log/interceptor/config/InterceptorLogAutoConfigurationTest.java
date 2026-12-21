package com.lcsk42.frameworks.starter.log.interceptor.config;

import com.lcsk42.frameworks.starter.log.core.config.LogProperties;
import com.lcsk42.frameworks.starter.log.core.filter.LogFilter;
import com.lcsk42.frameworks.starter.log.core.service.impl.DefaultLogServiceImpl;
import com.lcsk42.frameworks.starter.log.interceptor.handler.InterceptorLogHandler;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;

import static org.assertj.core.api.Assertions.assertThat;

class InterceptorLogAutoConfigurationTest {

    @Test
    void createsInterceptorBeansAndFilterRegistration() {
        InterceptorLogAutoConfiguration configuration =
                new InterceptorLogAutoConfiguration(new LogProperties());

        assertThat(configuration.logHandler()).isInstanceOf(InterceptorLogHandler.class);
        assertThat(configuration.logService()).isInstanceOf(DefaultLogServiceImpl.class);
        FilterRegistrationBean<LogFilter> registration = configuration.logFilter();
        assertThat(registration.getFilter()).isInstanceOf(LogFilter.class);

        InterceptorRegistry registry = new InterceptorRegistry();
        configuration.addInterceptors(registry);
    }
}
