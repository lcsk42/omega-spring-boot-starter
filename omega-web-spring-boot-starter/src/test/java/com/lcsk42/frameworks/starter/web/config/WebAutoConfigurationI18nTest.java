package com.lcsk42.frameworks.starter.web.config;

import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.web.filter.I18nLocaleFilter;
import com.lcsk42.frameworks.starter.web.i18n.OmegaLocaleResolver;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.LocaleResolver;

import static org.assertj.core.api.Assertions.assertThat;

class WebAutoConfigurationI18nTest {

    private <T> ObjectProvider<T> provider(T value) {
        StaticListableBeanFactory beanFactory = new StaticListableBeanFactory();
        if (value instanceof LocaleResolver) {
            beanFactory.addBean("localeResolver", value);
        } else {
            beanFactory.addBean("value", value);
        }
        return beanFactory.getBeanProvider((Class<T>) value.getClass());
    }

    @Test
    void createsLocaleResolverAndFilterRegistrationConditionally() {
        WebAutoConfiguration configuration = new WebAutoConfiguration();
        ObjectProvider<I18nProperties> propertiesProvider =
                provider(new I18nProperties());
        LocaleResolver localeResolver = configuration.localeResolver(propertiesProvider);
        assertThat(localeResolver).isInstanceOf(OmegaLocaleResolver.class);

        FilterRegistrationBean<I18nLocaleFilter> registration =
                configuration.i18nLocaleFilter(localeResolver);
        assertThat(registration.getFilter()).isInstanceOf(I18nLocaleFilter.class);
        assertThat(registration.getUrlPatterns()).containsExactly("/*");
        assertThat(registration.getOrder()).isEqualTo(
                org.springframework.core.Ordered.HIGHEST_PRECEDENCE + 10);
        assertThat(DispatcherServlet.LOCALE_RESOLVER_BEAN_NAME).isEqualTo("localeResolver");
    }
}
