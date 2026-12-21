package com.lcsk42.frameworks.starter.web.filter;

import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpHeaders;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.LocaleResolver;

import java.io.IOException;
import java.util.Locale;

/**
 * 请求 Locale 上下文过滤器。
 * <p>
 * 解析请求 Locale 并同步写入 Spring {@link LocaleContextHolder} 与 Omega {@link I18nContext}，
 * 同时在响应中设置 Content-Language 头，请求结束后清理上下文。
 * </p>
 */
public class I18nLocaleFilter extends OncePerRequestFilter {

    private final LocaleResolver localeResolver;

    public I18nLocaleFilter(LocaleResolver localeResolver) {
        this.localeResolver = localeResolver;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Locale locale = localeResolver.resolveLocale(request);
        if (locale == null) {
            locale = Locale.getDefault();
        }
        Locale previousLocale = I18nContext.getContextLocale();
        LocaleContext previousContext = LocaleContextHolder.getLocaleContext();
        try {
            LocaleContextHolder.setLocale(locale);
            I18nContext.setLocale(locale);
            response.setHeader(HttpHeaders.CONTENT_LANGUAGE, locale.toLanguageTag());
            filterChain.doFilter(request, response);
        } finally {
            if (previousLocale == null) {
                I18nContext.clear();
            } else {
                I18nContext.setLocale(previousLocale);
            }
            if (previousContext == null) {
                LocaleContextHolder.resetLocaleContext();
            } else {
                LocaleContextHolder.setLocaleContext(previousContext);
            }
        }
    }
}
