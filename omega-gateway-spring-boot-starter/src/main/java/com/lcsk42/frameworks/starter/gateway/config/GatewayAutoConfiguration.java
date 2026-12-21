package com.lcsk42.frameworks.starter.gateway.config;

import com.lcsk42.frameworks.starter.core.YamlPropertySourceFactory;
import com.lcsk42.frameworks.starter.gateway.controller.DevToolsController;
import com.lcsk42.frameworks.starter.gateway.filter.RequestIdFilter;
import com.lcsk42.frameworks.starter.gateway.filter.TokenValidateGlobalFilter;
import com.lcsk42.frameworks.starter.gateway.handler.GatewayExceptionHandler;
import com.lcsk42.frameworks.starter.gateway.i18n.OmegaLocaleContextResolver;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.web.reactive.WebFluxAutoConfiguration;
import org.springframework.boot.autoconfigure.web.reactive.error.ErrorWebFluxAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.PropertySource;
import org.springframework.web.server.adapter.WebHttpHandlerBuilder;
import org.springframework.web.server.i18n.LocaleContextResolver;

@Slf4j
@AutoConfigureBefore({WebFluxAutoConfiguration.class, ErrorWebFluxAutoConfiguration.class})
@EnableConfigurationProperties(GatewayConfiguration.class)
@RequiredArgsConstructor
@PropertySource(value = "classpath:default-gateway.yml", factory = YamlPropertySourceFactory.class)
public class GatewayAutoConfiguration {

    private final GatewayConfiguration gatewayConfiguration;

    /**
     * Request ID 过滤器
     */
    @Bean
    @ConditionalOnMissingBean
    public RequestIdFilter requestIdFilter() {
        return new RequestIdFilter();
    }

    /**
     * Token 过滤器
     */
    @Bean
    @ConditionalOnMissingBean
    public TokenValidateGlobalFilter tokenValidateGlobalFilter(
            GatewayConfiguration gatewayConfiguration,
            ObjectProvider<I18nMessageResolver> messageResolverProvider,
            ObjectProvider<LocaleContextResolver> localeContextResolverProvider) {
        return new TokenValidateGlobalFilter(gatewayConfiguration,
                messageResolverProvider.getIfAvailable(),
                localeContextResolverProvider.getIfAvailable());
    }

    /**
     * Gateway 异常处理器
     *
     * @return gatewayExceptionHandler
     */
    @Bean
    @ConditionalOnMissingBean
    public GatewayExceptionHandler gatewayExceptionHandler(
            ObjectProvider<I18nMessageResolver> messageResolverProvider,
            ObjectProvider<LocaleContextResolver> localeContextResolverProvider) {
        return new GatewayExceptionHandler(messageResolverProvider.getIfAvailable(),
                localeContextResolverProvider.getIfAvailable());
    }

    /**
     * WebFlux Locale 上下文解析器。
     */
    @Bean(name = WebHttpHandlerBuilder.LOCALE_CONTEXT_RESOLVER_BEAN_NAME)
    @ConditionalOnMissingBean(name = WebHttpHandlerBuilder.LOCALE_CONTEXT_RESOLVER_BEAN_NAME)
    @ConditionalOnProperty(prefix = I18nProperties.PREFIX, name = "enabled", havingValue = "true",
            matchIfMissing = true)
    public LocaleContextResolver localeContextResolver(
            ObjectProvider<I18nProperties> propertiesProvider) {
        return new OmegaLocaleContextResolver(
                propertiesProvider.getIfAvailable(I18nProperties::new));
    }

    /**
     * 解决浏览器接口调试报错问题
     * .well-known/appspecific/com.chrome.devtools.json
     */
    @Bean
    public DevToolsController initializeDispatcherServletController() {
        return new DevToolsController();
    }

    @PostConstruct
    public void postConstruct() {
        log.debug("[Omega] - Auto Configuration 'Gateway' completed initialization.");
    }
}
