package com.lcsk42.frameworks.starter.i18n.config;

import com.lcsk42.frameworks.starter.i18n.context.I18nTaskDecorator;
import com.lcsk42.frameworks.starter.i18n.core.I18nBundleScanner;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import com.lcsk42.frameworks.starter.i18n.core.OmegaMessageSource;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.SearchStrategy;
import org.springframework.boot.autoconfigure.context.MessageSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.context.MessageSourceProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.context.properties.bind.Bindable;
import org.springframework.boot.context.properties.bind.Binder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.support.AbstractApplicationContext;
import org.springframework.core.env.Environment;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Omega 国际化自动配置。
 */
@Slf4j
@AutoConfiguration(before = MessageSourceAutoConfiguration.class)
@EnableConfigurationProperties(I18nProperties.class)
@ConditionalOnProperty(prefix = I18nProperties.PREFIX, name = "enabled", havingValue = "true",
        matchIfMissing = true)
public class OmegaI18nAutoConfiguration {

    /**
     * 统一消息源，合并应用消息包与框架模块消息包。
     */
    @Bean(name = AbstractApplicationContext.MESSAGE_SOURCE_BEAN_NAME)
    @ConditionalOnMissingBean(value = MessageSource.class, search = SearchStrategy.CURRENT)
    public MessageSource messageSource(Environment environment, I18nProperties properties) {
        return buildMessageSource(environment, properties);
    }

    /**
     * 国际化消息解析器。
     */
    @Bean
    @ConditionalOnMissingBean
    public I18nMessageResolver i18nMessageResolver(
            @Qualifier(AbstractApplicationContext.MESSAGE_SOURCE_BEAN_NAME) MessageSource messageSource,
            I18nProperties properties) {
        return new I18nMessageResolver(messageSource, properties);
    }

    /**
     * 异步任务 Locale 上下文传递装饰器。
     */
    @Bean
    @ConditionalOnMissingBean
    public I18nTaskDecorator i18nTaskDecorator() {
        return new I18nTaskDecorator();
    }

    /**
     * 构建 Omega 消息源。
     *
     * @param environment 环境
     * @param properties 国际化配置
     * @return 消息源
     */
    public static OmegaMessageSource buildMessageSource(Environment environment,
            I18nProperties properties) {
        MessageSourceProperties standardProperties = Binder.get(environment)
                .bind("spring.messages", Bindable.of(MessageSourceProperties.class))
                .orElseGet(MessageSourceProperties::new);
        LinkedHashSet<String> basenames = new LinkedHashSet<>();
        if (StringUtils.hasText(standardProperties.getBasename())) {
            for (String name : StringUtils.commaDelimitedListToStringArray(
                    StringUtils.trimAllWhitespace(standardProperties.getBasename()))) {
                if (StringUtils.hasText(name) && hasResourceBundle(name.trim())) {
                    basenames.add(name.trim());
                }
            }
        }
        if (properties.getBasenames() != null) {
            for (String name : properties.getBasenames()) {
                if (StringUtils.hasText(name)) {
                    basenames.add(name.trim());
                }
            }
        }
        if (properties.isScanModules()) {
            for (String name : I18nBundleScanner.scan()) {
                if (I18nBundleScanner.isValidBasename(name)) {
                    basenames.add(name);
                }
            }
        }
        OmegaMessageSource messageSource = new OmegaMessageSource();
        if (!basenames.isEmpty()) {
            messageSource.setBasenames(basenames.toArray(String[]::new));
        }
        messageSource.setDefaultEncoding(standardProperties.getEncoding() != null
                ? standardProperties.getEncoding().name()
                : StandardCharsets.UTF_8.name());
        messageSource.setFallbackToSystemLocale(standardProperties.isFallbackToSystemLocale());
        messageSource.setAlwaysUseMessageFormat(standardProperties.isAlwaysUseMessageFormat());
        if (standardProperties.getCacheDuration() != null) {
            messageSource.setCacheMillis(standardProperties.getCacheDuration().toMillis());
        }
        messageSource.setUseCodeAsDefaultMessage(false);
        return messageSource;
    }

    private static boolean hasResourceBundle(String basename) {
        String normalized = basename;
        if (normalized.startsWith("classpath:")) {
            normalized = normalized.substring("classpath:".length());
        }
        while (normalized.startsWith("/")) {
            normalized = normalized.substring(1);
        }
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        if (classLoader == null) {
            classLoader = OmegaI18nAutoConfiguration.class.getClassLoader();
        }
        ResourcePatternResolver resolver = new PathMatchingResourcePatternResolver(classLoader);
        try {
            if (resolver.getResource("classpath:" + normalized + ".properties").exists()) {
                return true;
            }
            return resolver.getResources("classpath*:" + normalized + "_*.properties").length > 0;
        } catch (IOException exception) {
            log.debug("Failed to check i18n bundle [{}]", basename, exception);
            return false;
        }
    }

    @PostConstruct
    public void postConstruct() {
        log.debug("[Omega] - Auto Configuration 'I18n' completed initialization.");
    }

    /**
     * 解析框架消息包 basename 列表（便于测试与扩展）。
     *
     * @return basename 列表
     */
    public static List<String> resolveBasenames(I18nProperties properties) {
        LinkedHashSet<String> basenames = new LinkedHashSet<>();
        if (properties.getBasenames() != null) {
            for (String name : properties.getBasenames()) {
                if (StringUtils.hasText(name)) {
                    basenames.add(name.trim());
                }
            }
        }
        if (properties.isScanModules()) {
            basenames.addAll(I18nBundleScanner.scan());
        }
        return List.copyOf(basenames);
    }
}
