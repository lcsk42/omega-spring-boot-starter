package com.lcsk42.frameworks.starter.i18n.context;

import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.core.task.TaskDecorator;

import java.util.Locale;

/**
 * 将调用线程的 Locale 上下文传递到异步任务执行线程。
 */
public class I18nTaskDecorator implements TaskDecorator {

    @Override
    public Runnable decorate(Runnable runnable) {
        Locale captured = I18nContext.getContextLocale();
        if (captured == null) {
            LocaleContext context = LocaleContextHolder.getLocaleContext();
            if (context != null) {
                captured = LocaleContextHolder.getLocale(context);
            }
        }
        final Locale taskLocale = captured;
        return () -> {
            if (taskLocale == null) {
                runnable.run();
                return;
            }
            I18nContext.runWithLocale(taskLocale, runnable);
        };
    }
}
