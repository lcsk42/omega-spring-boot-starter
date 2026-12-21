package com.lcsk42.frameworks.starter.web.i18n;

import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.core.I18nLocaleUtils;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.web.servlet.LocaleResolver;

import java.util.Locale;

/**
 * 基于 Accept-Language 的 Locale 解析器。
 */
public class OmegaLocaleResolver implements LocaleResolver {

    public static final String LOCALE_OVERRIDE_ATTRIBUTE =
            OmegaLocaleResolver.class.getName() + ".LOCALE";

    private final I18nProperties properties;

    public OmegaLocaleResolver(I18nProperties properties) {
        this.properties = properties != null ? properties : new I18nProperties();
    }

    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        Object override = request.getAttribute(LOCALE_OVERRIDE_ATTRIBUTE);
        if (override instanceof Locale locale) {
            return I18nLocaleUtils.resolveLocale(locale, properties);
        }
        return I18nLocaleUtils.resolveLocaleFromAcceptLanguage(
                request.getHeader(HttpHeaders.ACCEPT_LANGUAGE), properties);
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
        if (locale == null) {
            request.removeAttribute(LOCALE_OVERRIDE_ATTRIBUTE);
        } else {
            request.setAttribute(LOCALE_OVERRIDE_ATTRIBUTE, locale);
        }
    }
}
