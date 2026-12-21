package com.lcsk42.frameworks.starter.i18n.context;

import com.alibaba.ttl.TransmittableThreadLocal;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.LocaleContextHolder;

import java.util.Locale;
import java.util.concurrent.Callable;

/**
 * 国际化上下文工具。
 * <p>
 * 使用 {@link TransmittableThreadLocal} 保存显式设置的 Locale，并在未设置时回退到 Spring
 * {@link LocaleContextHolder}，便于 Servlet、异步线程与 MQ 消费场景共享统一语言上下文。
 * </p>
 */
public final class I18nContext {

    private static final TransmittableThreadLocal<Locale> LOCALE = new TransmittableThreadLocal<>();

    private I18nContext() {}

    /**
     * 设置当前线程 Locale。
     *
     * @param locale Locale，传 null 时清除
     */
    public static void setLocale(Locale locale) {
        if (locale == null) {
            LOCALE.remove();
        } else {
            LOCALE.set(locale);
        }
    }

    /**
     * 获取当前线程的显式 Locale（不读取 Spring LocaleContextHolder）。
     *
     * @return Locale 或 null
     */
    public static Locale getContextLocale() {
        return LOCALE.get();
    }

    /**
     * 获取当前 Locale，优先返回显式设置的 Locale，其次回退到 Spring LocaleContextHolder。
     *
     * @return 当前 Locale
     */
    public static Locale getLocale() {
        Locale locale = LOCALE.get();
        return locale != null ? locale : LocaleContextHolder.getLocale();
    }

    /**
     * 清理当前线程 Locale。
     */
    public static void clear() {
        LOCALE.remove();
    }

    /**
     * 在指定 Locale 下执行有返回值任务，结束后恢复原上下文。
     *
     * @param locale Locale
     * @param action 任务
     * @param <T> 返回值类型
     * @return 任务返回值
     * @throws Exception 任务异常
     */
    public static <T> T callWithLocale(Locale locale, Callable<T> action) throws Exception {
        Locale previousLocale = LOCALE.get();
        LocaleContext previousContext = LocaleContextHolder.getLocaleContext();
        try {
            setLocale(locale);
            LocaleContextHolder.setLocale(locale);
            return action.call();
        } finally {
            if (previousLocale == null) {
                LOCALE.remove();
            } else {
                LOCALE.set(previousLocale);
            }
            if (previousContext == null) {
                LocaleContextHolder.resetLocaleContext();
            } else {
                LocaleContextHolder.setLocaleContext(previousContext);
            }
        }
    }

    /**
     * 在指定 Locale 下执行无返回值任务，结束后恢复原上下文。
     *
     * @param locale Locale
     * @param action 任务
     */
    public static void runWithLocale(Locale locale, Runnable action) {
        try {
            callWithLocale(locale, () -> {
                action.run();
                return null;
            });
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to execute i18n scoped task", ex);
        }
    }
}
