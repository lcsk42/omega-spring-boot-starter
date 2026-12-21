package com.lcsk42.frameworks.starter.i18n.util;

import com.lcsk42.frameworks.starter.convention.exception.AbstractException;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeansException;
import org.springframework.context.ApplicationContext;

import java.util.Locale;

/**
 * 国际化静态工具门面。
 * <p>
 * 懒加载 Spring 容器中的 {@link I18nMessageResolver}，未初始化容器或未启用 i18n 时 返回默认消息或 Key，避免在非
 * Spring 环境下抛出异常。
 * </p>
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class I18nUtil {

    /**
     * 使用当前 Locale 解析消息。
     *
     * @param key 消息 Key
     * @param args 消息参数
     * @return 消息；无容器时返回 Key
     */
    public static String getMessage(String key, Object... args) {
        return getMessage(key, args, null, null);
    }

    /**
     * 使用指定 Locale 解析消息。
     *
     * @param key 消息 Key
     * @param args 消息参数
     * @param locale Locale，null 时使用当前线程 Locale
     * @return 消息
     */
    public static String getMessage(String key, Object[] args, Locale locale) {
        return getMessage(key, args, null, locale);
    }

    /**
     * 解析消息，支持默认消息兜底。
     *
     * @param key 消息 Key
     * @param args 消息参数
     * @param defaultMessage 默认消息
     * @param locale Locale，null 时使用当前线程 Locale
     * @return 消息
     */
    public static String getMessage(String key, Object[] args, String defaultMessage,
            Locale locale) {
        I18nMessageResolver resolver = getResolver();
        if (resolver == null) {
            return defaultMessage != null ? defaultMessage : key;
        }
        Locale target = locale != null ? locale : I18nContext.getLocale();
        return resolver.getMessage(key, args, defaultMessage, target);
    }

    /**
     * 解析业务异常消息。
     *
     * @param exception 业务异常
     * @param locale 请求 Locale
     * @return 本地化异常消息
     */
    public static String resolve(AbstractException exception, Locale locale) {
        I18nMessageResolver resolver = getResolver();
        if (resolver == null) {
            return exception == null ? "" : StringUtils.defaultString(exception.getMessageKey());
        }
        Locale target = locale != null ? locale : I18nContext.getLocale();
        return resolver.resolve(exception, target);
    }

    /**
     * 获取当前线程 Locale。
     *
     * @return Locale
     */
    public static Locale getLocale() {
        return I18nContext.getLocale();
    }

    private static I18nMessageResolver getResolver() {
        ApplicationContext context = ApplicationContextHolder.getInstance();
        if (context == null) {
            return null;
        }
        try {
            return context.getBean(I18nMessageResolver.class);
        } catch (BeansException ex) {
            return null;
        }
    }
}
