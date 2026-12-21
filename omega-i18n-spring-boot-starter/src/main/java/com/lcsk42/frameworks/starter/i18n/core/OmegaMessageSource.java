package com.lcsk42.frameworks.starter.i18n.core;

import org.springframework.context.support.ResourceBundleMessageSource;

/**
 * Omega 统一消息源。
 * <p>
 * 在 Spring Boot {@link ResourceBundleMessageSource} 基础上承载应用消息包与框架模块消息包。
 * </p>
 */
public class OmegaMessageSource extends ResourceBundleMessageSource {

    public OmegaMessageSource() {
        setFallbackToSystemLocale(false);
        setDefaultEncoding(java.nio.charset.StandardCharsets.UTF_8.name());
    }
}
