package com.lcsk42.frameworks.starter.log.aop.config;

import com.lcsk42.frameworks.starter.log.aop.aspect.AccessLogAspect;
import com.lcsk42.frameworks.starter.log.aop.aspect.LogAspect;
import com.lcsk42.frameworks.starter.log.aop.handler.AopLogHandler;
import com.lcsk42.frameworks.starter.log.core.config.LogProperties;
import com.lcsk42.frameworks.starter.log.core.filter.LogFilter;
import com.lcsk42.frameworks.starter.log.core.handler.LogHandler;
import com.lcsk42.frameworks.starter.log.core.service.LogService;
import com.lcsk42.frameworks.starter.log.core.service.impl.DefaultLogServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.boot.web.servlet.FilterRegistrationBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class AopLogAutoConfigurationTest {

    @Test
    void createsLogBeansAndFilterRegistration() {
        AopLogAutoConfiguration configuration = new AopLogAutoConfiguration(new LogProperties());

        assertThat(configuration.logHandler()).isInstanceOf(AopLogHandler.class);
        assertThat(configuration.logService()).isInstanceOf(DefaultLogServiceImpl.class);
        assertThat(configuration.logAspect(mock(LogHandler.class), mock(LogService.class)))
                .isInstanceOf(LogAspect.class);
        assertThat(configuration.accessLogAspect(mock(LogHandler.class)))
                .isInstanceOf(AccessLogAspect.class);
        FilterRegistrationBean<LogFilter> registration = configuration.logFilter();
        assertThat(registration.getFilter()).isInstanceOf(LogFilter.class);
        assertThat(registration.getOrder()).isEqualTo(
                com.lcsk42.frameworks.starter.core.constant.OrderedConstant.Filter.LOG);
    }
}
