package com.lcsk42.frameworks.starter.web.config;

import com.alibaba.cloud.nacos.NacosDiscoveryProperties;
import com.lcsk42.frameworks.starter.core.YamlPropertySourceFactory;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.web.GlobalExceptionHandler;
import com.lcsk42.frameworks.starter.web.GlobalResultHandler;
import com.lcsk42.frameworks.starter.web.filter.I18nLocaleFilter;
import com.lcsk42.frameworks.starter.web.filter.UserTransmitFilter;
import com.lcsk42.frameworks.starter.web.i18n.OmegaLocaleResolver;
import com.lcsk42.frameworks.starter.web.initialize.InitializeDispatcherServletController;
import com.lcsk42.frameworks.starter.web.initialize.InitializeDispatcherServletHandler;
import com.lcsk42.frameworks.starter.web.initialize.PortHolder;
import com.lcsk42.frameworks.starter.web.service.TokenService;
import com.lcsk42.frameworks.starter.web.service.impl.TokenServiceDefaultImpl;
import jakarta.annotation.PostConstruct;
import jakarta.validation.Validator;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.PropertySource;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.LocaleResolver;

/**
 * Web 自动化配置类，用于设置通用的 web 相关 bean 和工具组件。
 */
@Slf4j
@AutoConfigureBefore(WebMvcAutoConfiguration.class)
@PropertySource(value = "classpath:default-web.yml", factory = YamlPropertySourceFactory.class)
public class WebAutoConfiguration {

    /**
     * DispatcherServlet 初始化端点路径。
     */
    public static final String INITIALIZE_PATH = "/initialize/dispatcher-servlet";


    /**
     * 全局异常处理器，用于拦截所有控制器级别的异常。
     */
    @Bean
    @ConditionalOnMissingBean
    public GlobalExceptionHandler globalExceptionHandler(
            ObjectProvider<I18nMessageResolver> messageResolverProvider) {
        return new GlobalExceptionHandler(messageResolverProvider.getIfAvailable());
    }

    /**
     * 基于 Accept-Language 的 Locale 解析器。
     */
    @Bean(name = DispatcherServlet.LOCALE_RESOLVER_BEAN_NAME)
    @ConditionalOnMissingBean(name = DispatcherServlet.LOCALE_RESOLVER_BEAN_NAME)
    @ConditionalOnProperty(prefix = I18nProperties.PREFIX, name = "enabled", havingValue = "true",
            matchIfMissing = true)
    public LocaleResolver localeResolver(ObjectProvider<I18nProperties> propertiesProvider) {
        return new OmegaLocaleResolver(propertiesProvider.getIfAvailable(I18nProperties::new));
    }

    /**
     * 请求 Locale 上下文过滤器。
     */
    @Bean
    @ConditionalOnProperty(prefix = I18nProperties.PREFIX, name = "enabled", havingValue = "true",
            matchIfMissing = true)
    public FilterRegistrationBean<I18nLocaleFilter> i18nLocaleFilter(
            @Qualifier(DispatcherServlet.LOCALE_RESOLVER_BEAN_NAME) LocaleResolver localeResolver) {
        FilterRegistrationBean<I18nLocaleFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new I18nLocaleFilter(localeResolver));
        registration.setName("i18nLocaleFilter");
        registration.addUrlPatterns("/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE + 10);
        return registration;
    }

    /**
     * 全局结果处理器，用于统一 API 响应格式。
     */
    @Bean
    @ConditionalOnMissingBean
    public GlobalResultHandler globalResultHandler() {
        return new GlobalResultHandler();
    }

    /**
     * 初始化轻量级控制器，用于提前触发 DispatcherServlet。
     */
    @Bean
    public InitializeDispatcherServletController initializeDispatcherServletController() {
        return new InitializeDispatcherServletController();
    }

    /**
     * PortHolder bean 用于持有 web 服务器端口号。 用于提前初始化 DispatcherServlet。
     */
    @Bean
    public PortHolder portHolder() {
        return new PortHolder();
    }

    /**
     * 带有自定义 HTTP 客户端工厂的 RestTemplate bean。
     */
    @Bean
    public RestTemplate simpleRestTemplate(ClientHttpRequestFactory factory) {
        return new RestTemplate(factory);
    }

    /**
     * 具备超时设置的基础 ClientHttpRequestFactory。 提高容错能力和响应能力。
     */
    @Bean
    public ClientHttpRequestFactory simpleClientHttpRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setReadTimeout(5 * 1_000);
        factory.setConnectTimeout(5 * 1_000);
        return factory;
    }

    /**
     * CommandLineRunner bean，用于在 Spring Boot 启动后立即调用 DispatcherServlet 初始化端点， 减少首次响应延迟。
     */
    @Bean
    public InitializeDispatcherServletHandler initializeDispatcherServletHandler(
            RestTemplate simpleRestTemplate,
            PortHolder portHolder, ConfigurableEnvironment configurableEnvironment) {
        return new InitializeDispatcherServletHandler(simpleRestTemplate, portHolder,
                configurableEnvironment);
    }

    /**
     * 基础 WebMvcConfigurer 实现，为未来扩展预留（如 CORS、格式化器、拦截器等）。
     */
    @Bean
    public WebConfiguration webConfig() {
        return new WebConfiguration();
    }

    /**
     * Validator 配置
     *
     * <p>
     * 处理多语言
     * </p>
     */
    @Bean
    @ConditionalOnMissingBean(Validator.class)
    public Validator validator(MessageSource messageSource) {
        try (LocalValidatorFactoryBean factoryBean = new LocalValidatorFactoryBean()) {
            // 国际化
            factoryBean.setValidationMessageSource(messageSource);
            factoryBean.afterPropertiesSet();
            return factoryBean.getValidator();
        }
    }

    @Bean
    @ConditionalOnMissingBean
    public TokenService tokenService(ConfigurableEnvironment environment) {
        String secret = environment.getProperty("framework.web.token-secret");
        if (StringUtils.isBlank(secret)) {
            secret = environment.getProperty("framework.gateway.token-secret");
        }
        if (StringUtils.isBlank(secret)) {
            secret = System.getenv("FRAMEWORK_GATEWAY_TOKEN_SECRET");
        }
        return new TokenServiceDefaultImpl(secret);
    }

    /**
     * 用户信息传递过滤器
     */
    @Bean
    public FilterRegistrationBean<UserTransmitFilter> globalUserTransmitFilter(
            TokenService tokenService) {
        FilterRegistrationBean<UserTransmitFilter> registration = new FilterRegistrationBean<>();
        registration.setFilter(new UserTransmitFilter(tokenService));
        registration.addUrlPatterns("/*");
        registration.setOrder(100);
        return registration;
    }

    /**
     * 启动时打印 Nacos 配置信息（Nacos Discovery 不可用时跳过，避免强耦合导致启动失败）
     */
    @Bean
    public String printNacosConfiguration(
            ObjectProvider<NacosDiscoveryProperties> discoveryPropertiesProvider) {
        NacosDiscoveryProperties discoveryProperties = discoveryPropertiesProvider.getIfAvailable();
        if (discoveryProperties != null) {
            log.debug(
                    "[Omega] -Nacos Info{serverAddr='{}', username='{}', namespace='{}', group='{}', service='{}', ip='{}'}",
                    discoveryProperties.getServerAddr(),
                    discoveryProperties.getUsername(),
                    discoveryProperties.getNamespace(),
                    discoveryProperties.getGroup(),
                    discoveryProperties.getService(),
                    discoveryProperties.getIp());
        }
        return "[Omega] - Nacos Service Configuration Printed.";
    }

    @PostConstruct
    public void postConstruct() {
        log.debug("[Omega] - Auto Configuration 'Web' completed initialization.");
    }
}
