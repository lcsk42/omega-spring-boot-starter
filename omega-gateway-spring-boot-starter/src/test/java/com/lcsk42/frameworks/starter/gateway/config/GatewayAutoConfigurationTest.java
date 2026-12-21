package com.lcsk42.frameworks.starter.gateway.config;

import com.lcsk42.frameworks.starter.gateway.filter.TokenValidateGlobalFilter;
import com.lcsk42.frameworks.starter.gateway.handler.GatewayExceptionHandler;
import com.lcsk42.frameworks.starter.gateway.i18n.OmegaLocaleContextResolver;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.web.reactive.WebFluxAutoConfiguration;
import org.springframework.boot.test.context.runner.ReactiveWebApplicationContextRunner;
import org.springframework.web.server.adapter.WebHttpHandlerBuilder;
import org.springframework.web.server.i18n.LocaleContextResolver;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayAutoConfigurationTest {

    private final ReactiveWebApplicationContextRunner runner =
            new ReactiveWebApplicationContextRunner().withConfiguration(
                    AutoConfigurations.of(OmegaI18nAutoConfiguration.class,
                            WebFluxAutoConfiguration.class, GatewayAutoConfiguration.class));

    @Test
    void registersSingleLocaleContextResolverWithWebFluxAutoConfiguration() {
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context).hasSingleBean(LocaleContextResolver.class);
            assertThat(context.getBean(WebHttpHandlerBuilder.LOCALE_CONTEXT_RESOLVER_BEAN_NAME))
                    .isInstanceOf(OmegaLocaleContextResolver.class);
            assertThat(context).hasSingleBean(TokenValidateGlobalFilter.class);
            assertThat(context).hasSingleBean(GatewayExceptionHandler.class);
        });
    }
}
