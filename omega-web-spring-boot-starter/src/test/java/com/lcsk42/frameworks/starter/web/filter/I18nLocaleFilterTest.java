package com.lcsk42.frameworks.starter.web.filter;

import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.web.i18n.OmegaLocaleResolver;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class I18nLocaleFilterTest {

    @AfterEach
    void tearDown() {
        I18nContext.clear();
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void setsLocaleContextAndContentLanguageThenCleansUp() throws Exception {
        I18nLocaleFilter filter =
                new I18nLocaleFilter(new OmegaLocaleResolver(new I18nProperties()));
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.ACCEPT_LANGUAGE, "en-US");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Locale> contextLocale = new AtomicReference<>();
        AtomicReference<Locale> springLocale = new AtomicReference<>();
        FilterChain chain = (req, res) -> {
            contextLocale.set(I18nContext.getLocale());
            springLocale.set(LocaleContextHolder.getLocale());
        };

        filter.doFilter(request, response, chain);

        assertThat(contextLocale.get()).isEqualTo(Locale.US);
        assertThat(springLocale.get()).isEqualTo(Locale.US);
        assertThat(response.getHeader(HttpHeaders.CONTENT_LANGUAGE)).isEqualTo("en-US");
        assertThat(I18nContext.getContextLocale()).isNull();
        assertThat(LocaleContextHolder.getLocaleContext()).isNull();
    }
}
