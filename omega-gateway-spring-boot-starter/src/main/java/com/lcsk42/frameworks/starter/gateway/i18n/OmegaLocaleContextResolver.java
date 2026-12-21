package com.lcsk42.frameworks.starter.gateway.i18n;

import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.core.I18nLocaleUtils;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.SimpleLocaleContext;
import org.springframework.http.HttpHeaders;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.i18n.LocaleContextResolver;

import java.util.Locale;

/**
 * 基于 Accept-Language 的 WebFlux Locale 上下文解析器。
 */
public class OmegaLocaleContextResolver implements LocaleContextResolver {

    private static final String LOCALE_CONTEXT_ATTRIBUTE =
            OmegaLocaleContextResolver.class.getName() + ".LOCALE_CONTEXT";

    private final I18nProperties properties;

    public OmegaLocaleContextResolver(I18nProperties properties) {
        this.properties = properties != null ? properties : new I18nProperties();
    }

    @Override
    public LocaleContext resolveLocaleContext(ServerWebExchange exchange) {
        Object override = exchange.getAttribute(LOCALE_CONTEXT_ATTRIBUTE);
        if (override instanceof LocaleContext localeContext) {
            return localeContext;
        }
        Locale locale = I18nLocaleUtils.resolveLocaleFromAcceptLanguage(
                exchange.getRequest().getHeaders().getFirst(HttpHeaders.ACCEPT_LANGUAGE),
                properties);
        return new SimpleLocaleContext(locale);
    }

    @Override
    public void setLocaleContext(ServerWebExchange exchange, LocaleContext localeContext) {
        if (localeContext == null) {
            exchange.getAttributes().remove(LOCALE_CONTEXT_ATTRIBUTE);
        } else {
            exchange.getAttributes().put(LOCALE_CONTEXT_ATTRIBUTE, localeContext);
        }
    }
}
