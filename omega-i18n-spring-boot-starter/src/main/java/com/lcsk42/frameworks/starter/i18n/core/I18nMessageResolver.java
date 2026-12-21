package com.lcsk42.frameworks.starter.i18n.core;

import com.lcsk42.frameworks.starter.convention.exception.AbstractException;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.MessageSource;
import org.springframework.context.NoSuchMessageException;

import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 国际化消息解析器。
 * <p>
 * 封装 Spring {@link MessageSource}，提供 Locale 规范化、默认语言回退、缺失 Key 兜底与 异常消息解析能力。
 * </p>
 */
@Slf4j
public class I18nMessageResolver {

    public static final String DEFAULT_INTERNAL_ERROR_KEY = "error.common.internal-error";

    private final MessageSource messageSource;
    private final I18nProperties properties;
    private final Set<String> missingKeys = ConcurrentHashMap.newKeySet();

    public I18nMessageResolver(MessageSource messageSource, I18nProperties properties) {
        this.messageSource = messageSource;
        this.properties = properties != null ? properties : new I18nProperties();
    }

    /**
     * 使用当前 Locale 解析消息。
     *
     * @param key 消息 Key
     * @param args 消息参数
     * @return 解析后的消息
     */
    public String getMessage(String key, Object... args) {
        return getMessage(key, args, null, I18nContext.getLocale());
    }

    /**
     * 使用指定 Locale 解析消息。
     *
     * @param key 消息 Key
     * @param args 消息参数
     * @param locale Locale
     * @return 解析后的消息
     */
    public String getMessage(String key, Object[] args, Locale locale) {
        return getMessage(key, args, null, locale);
    }

    /**
     * 解析消息，支持缺失时使用默认消息兜底。
     *
     * @param key 消息 Key
     * @param args 消息参数
     * @param defaultMessage 兜底消息，可为 null
     * @param locale 请求 Locale，可为 null
     * @return 解析后的消息；缺失且无兜底时返回 Key
     */
    public String getMessage(String key, Object[] args, String defaultMessage, Locale locale) {
        if (StringUtils.isBlank(key)) {
            return defaultMessage != null ? defaultMessage : "";
        }
        Locale targetLocale = I18nLocaleUtils.resolveLocale(locale, properties);
        String resolved = resolveFromMessageSource(key, args, targetLocale);
        Locale defaultLocale = I18nLocaleUtils.resolveDefaultLocale(properties);
        if (resolved == null && !targetLocale.equals(defaultLocale)) {
            resolved = resolveFromMessageSource(key, args, defaultLocale);
        }
        if (resolved != null) {
            return resolved;
        }
        if (defaultMessage != null) {
            return defaultMessage;
        }
        logMissingKey(key, targetLocale);
        return key;
    }

    /**
     * 解析异常携带的消息 Key 与参数。
     *
     * @param exception 业务异常
     * @param locale 请求 Locale
     * @return 本地化消息
     */
    public String resolve(AbstractException exception, Locale locale) {
        if (exception == null) {
            return "";
        }
        return getMessage(exception.getMessageKey(), exception.getMessageArgs(), null, locale);
    }

    /**
     * 解析未预期异常消息。
     *
     * @param throwable 异常
     * @param locale 请求 Locale
     * @return 客户端可见异常消息
     */
    public String resolveUnexpectedError(Throwable throwable, Locale locale) {
        if (properties.isExposeInternalMessage() && throwable != null
                && StringUtils.isNotBlank(throwable.getMessage())) {
            return throwable.getMessage();
        }
        return getMessage(DEFAULT_INTERNAL_ERROR_KEY, null, locale);
    }

    /**
     * 获取当前线程 Locale。
     *
     * @return Locale
     */
    public Locale getCurrentLocale() {
        return I18nContext.getLocale();
    }

    private String resolveFromMessageSource(String key, Object[] args, Locale locale) {
        try {
            return messageSource.getMessage(key, args, locale);
        } catch (NoSuchMessageException ex) {
            return null;
        } catch (RuntimeException ex) {
            log.warn("Failed to resolve i18n message for key '{}' and locale '{}'", key, locale,
                    ex);
            return null;
        }
    }

    private void logMissingKey(String key, Locale locale) {
        String marker = locale.toLanguageTag() + ":" + key;
        if (missingKeys.add(marker)) {
            log.warn("No i18n message found for key '{}' and locale '{}'", key, locale);
        }
    }
}
