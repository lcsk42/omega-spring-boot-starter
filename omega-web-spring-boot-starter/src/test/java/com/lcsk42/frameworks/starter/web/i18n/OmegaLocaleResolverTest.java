package com.lcsk42.frameworks.starter.web.i18n;

import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class OmegaLocaleResolverTest {

    @Test
    void resolvesLocaleFromAcceptLanguageHeader() {
        OmegaLocaleResolver resolver = new OmegaLocaleResolver(new I18nProperties());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.ACCEPT_LANGUAGE, "en-US,en;q=0.9");
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.US);

        request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.ACCEPT_LANGUAGE, "zh-CN,zh;q=0.9");
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.SIMPLIFIED_CHINESE);

        request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.ACCEPT_LANGUAGE, "ja-JP");
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.SIMPLIFIED_CHINESE);
    }

    @Test
    void supportsRequestScopedLocaleOverride() {
        OmegaLocaleResolver resolver = new OmegaLocaleResolver(new I18nProperties());
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.ACCEPT_LANGUAGE, "en-US");

        resolver.setLocale(request, new MockHttpServletResponse(), Locale.SIMPLIFIED_CHINESE);
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.SIMPLIFIED_CHINESE);

        resolver.setLocale(request, new MockHttpServletResponse(), null);
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.US);
    }
}
