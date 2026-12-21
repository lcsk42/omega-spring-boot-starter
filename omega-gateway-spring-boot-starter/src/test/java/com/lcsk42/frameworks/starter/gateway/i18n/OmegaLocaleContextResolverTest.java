package com.lcsk42.frameworks.starter.gateway.i18n;

import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import org.junit.jupiter.api.Test;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.context.i18n.SimpleLocaleContext;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class OmegaLocaleContextResolverTest {

    @Test
    void resolvesLocaleFromAcceptLanguageHeader() {
        OmegaLocaleContextResolver resolver =
                new OmegaLocaleContextResolver(new I18nProperties());
        MockServerWebExchange enExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api").header(HttpHeaders.ACCEPT_LANGUAGE, "en-US")
                        .build());
        assertThat(resolver.resolveLocaleContext(enExchange).getLocale()).isEqualTo(Locale.US);

        MockServerWebExchange zhExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api").header(HttpHeaders.ACCEPT_LANGUAGE, "zh-CN")
                        .build());
        assertThat(resolver.resolveLocaleContext(zhExchange).getLocale())
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);

        MockServerWebExchange noHeaderExchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/api").build());
        assertThat(resolver.resolveLocaleContext(noHeaderExchange).getLocale())
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
    }

    @Test
    void supportsExchangeScopedLocaleOverride() {
        OmegaLocaleContextResolver resolver =
                new OmegaLocaleContextResolver(new I18nProperties());
        MockServerWebExchange exchange = MockServerWebExchange
                .from(MockServerHttpRequest.get("/api").build());
        LocaleContext context = new SimpleLocaleContext(Locale.US);
        resolver.setLocaleContext(exchange, context);
        assertThat(resolver.resolveLocaleContext(exchange).getLocale()).isEqualTo(Locale.US);

        resolver.setLocaleContext(exchange, null);
        assertThat(resolver.resolveLocaleContext(exchange).getLocale())
                .isEqualTo(Locale.SIMPLIFIED_CHINESE);
    }
}
