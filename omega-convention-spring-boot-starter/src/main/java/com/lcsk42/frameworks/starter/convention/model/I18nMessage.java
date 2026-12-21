package com.lcsk42.frameworks.starter.convention.model;

import org.springframework.util.StringUtils;

/**
 * 国际化消息描述。
 * <p>
 * 保存消息 Key 与格式化参数，在响应边界根据请求 Locale 解析为具体的本地化消息。
 * </p>
 */
public final class I18nMessage {

    private final String key;
    private final Object[] args;

    /**
     * 创建国际化消息描述。
     *
     * @param key 国际化消息 Key
     * @param args 消息格式化参数
     */
    public I18nMessage(String key, Object[] args) {
        if (!StringUtils.hasText(key)) {
            throw new IllegalArgumentException("I18n message key must not be blank");
        }
        this.key = key;
        this.args = args == null ? new Object[0] : args.clone();
    }

    /**
     * 创建国际化消息。
     *
     * @param key 消息 Key
     * @param args 消息参数
     * @return I18nMessage
     */
    public static I18nMessage of(String key, Object... args) {
        return new I18nMessage(key, args);
    }

    /**
     * 获取消息 Key。
     *
     * @return 消息 Key
     */
    public String key() {
        return key;
    }

    /**
     * 获取消息参数。
     *
     * @return 消息参数副本
     */
    public Object[] args() {
        return args.clone();
    }
}
