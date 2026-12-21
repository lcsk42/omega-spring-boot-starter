package com.lcsk42.frameworks.starter.i18n.core;

import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;

/**
 * Locale 解析与规范化工具。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class I18nLocaleUtils {

    public static final Locale DEFAULT_FALLBACK_LOCALE = Locale.SIMPLIFIED_CHINESE;

    /**
     * 将字符串解析为 Locale，支持 zh_CN、zh-CN、en_US 等格式。
     *
     * @param value Locale 字符串
     * @return Locale，无法解析时返回 null
     */
    public static Locale parseLocale(String value) {
        if (StringUtils.isBlank(value)) {
            return null;
        }
        String tag = value.trim().replace('_', '-');
        try {
            Locale locale = Locale.forLanguageTag(tag);
            if (StringUtils.isBlank(locale.getLanguage())) {
                return null;
            }
            return locale;
        } catch (RuntimeException ex) {
            return null;
        }
    }

    /**
     * 解析配置中的默认 Locale。
     *
     * @param properties 国际化配置
     * @return 默认 Locale
     */
    public static Locale resolveDefaultLocale(I18nProperties properties) {
        if (properties == null) {
            return DEFAULT_FALLBACK_LOCALE;
        }
        Locale locale = parseLocale(properties.getDefaultLocale());
        return locale != null ? locale : DEFAULT_FALLBACK_LOCALE;
    }

    /**
     * 解析配置中的支持 Locale 列表，确保默认 Locale 包含在内。
     *
     * @param properties 国际化配置
     * @return 支持 Locale 列表
     */
    public static List<Locale> resolveSupportedLocales(I18nProperties properties) {
        Locale defaultLocale = resolveDefaultLocale(properties);
        LinkedHashSet<Locale> locales = new LinkedHashSet<>();
        if (properties != null && properties.getSupportedLocales() != null) {
            for (String value : properties.getSupportedLocales()) {
                Locale locale = parseLocale(value);
                if (locale != null) {
                    locales.add(locale);
                }
            }
        }
        if (locales.isEmpty()) {
            locales.add(defaultLocale);
        } else if (!locales.contains(defaultLocale)) {
            locales.add(defaultLocale);
        }
        return new ArrayList<>(locales);
    }

    /**
     * 将请求 Locale 匹配到支持列表，未匹配时回退默认 Locale。
     *
     * @param requested 请求 Locale
     * @param properties 国际化配置
     * @return 实际使用的 Locale
     */
    public static Locale resolveLocale(Locale requested, I18nProperties properties) {
        Locale match = matchSupportedLocale(requested, properties);
        return match != null ? match : resolveDefaultLocale(properties);
    }

    /**
     * 从 Accept-Language Header 解析 Locale，支持 q 权重与通配符。
     *
     * @param acceptLanguage Accept-Language Header
     * @param properties 国际化配置
     * @return 实际使用的 Locale
     */
    public static Locale resolveLocaleFromAcceptLanguage(String acceptLanguage,
            I18nProperties properties) {
        Locale defaultLocale = resolveDefaultLocale(properties);
        if (StringUtils.isBlank(acceptLanguage)) {
            return defaultLocale;
        }
        List<Locale.LanguageRange> ranges;
        try {
            ranges = Locale.LanguageRange.parse(acceptLanguage);
        } catch (IllegalArgumentException ex) {
            return defaultLocale;
        }
        for (Locale.LanguageRange range : ranges) {
            String tag = range.getRange();
            if ("*".equals(tag)) {
                return defaultLocale;
            }
            Locale parsed = parseLocale(tag);
            Locale match = matchSupportedLocale(parsed, properties);
            if (match != null) {
                return match;
            }
        }
        return defaultLocale;
    }

    /**
     * 从已解析的请求 Locale 列表中选择第一个受支持的语言。
     *
     * @param requestedLocales 请求 Locale 列表（应按优先级排序）
     * @param properties 国际化配置
     * @return 实际使用的 Locale
     */
    public static Locale resolveLocale(Collection<Locale> requestedLocales,
            I18nProperties properties) {
        if (requestedLocales != null) {
            for (Locale requested : requestedLocales) {
                Locale match = matchSupportedLocale(requested, properties);
                if (match != null) {
                    return match;
                }
            }
        }
        return resolveDefaultLocale(properties);
    }

    private static Locale matchSupportedLocale(Locale requested, I18nProperties properties) {
        if (requested == null) {
            return null;
        }
        List<Locale> supported = resolveSupportedLocales(properties);
        for (Locale supportedLocale : supported) {
            if (supportedLocale.equals(requested)) {
                return supportedLocale;
            }
        }
        for (Locale supportedLocale : supported) {
            if (supportedLocale.getLanguage().equalsIgnoreCase(requested.getLanguage())) {
                return supportedLocale;
            }
        }
        return null;
    }
}
