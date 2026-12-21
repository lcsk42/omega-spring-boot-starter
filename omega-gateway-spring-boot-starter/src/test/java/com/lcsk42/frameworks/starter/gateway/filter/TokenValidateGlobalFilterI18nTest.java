package com.lcsk42.frameworks.starter.gateway.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.gateway.config.GatewayConfiguration;
import com.lcsk42.frameworks.starter.gateway.i18n.OmegaLocaleContextResolver;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

class TokenValidateGlobalFilterI18nTest {

    private GenericApplicationContext context;

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("objectMapper", new ObjectMapper());
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());
    }

    @AfterEach
    void tearDown() {
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    @Test
    void localizesUnauthorizedResponseByRequestLocale() {
        I18nProperties properties = new I18nProperties();
        I18nMessageResolver resolver = new I18nMessageResolver(
                OmegaI18nAutoConfiguration.buildMessageSource(new MockEnvironment(), properties),
                properties);
        GatewayConfiguration configuration = new GatewayConfiguration();
        configuration.setTokenSecret("01234567890123456789012345678901");
        TokenValidateGlobalFilter filter = new TokenValidateGlobalFilter(configuration, resolver,
                new OmegaLocaleContextResolver(properties));
        GatewayFilterChain chain = mock(GatewayFilterChain.class);

        MockServerWebExchange zh = MockServerWebExchange.from(MockServerHttpRequest.get("/api")
                .header(HttpHeaders.ACCEPT_LANGUAGE, "zh-CN").build());
        filter.filter(zh, chain).block();
        verify(chain, never()).filter(any());
        assertThat(zh.getResponse().getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(zh.getResponse().getHeaders().getFirst(HttpHeaders.CONTENT_LANGUAGE))
                .isEqualTo("zh-CN");
        assertThat(zh.getResponse().getBodyAsString().block()).contains("未认证或登录已失效");

        MockServerWebExchange en = MockServerWebExchange.from(MockServerHttpRequest.get("/api")
                .header(HttpHeaders.ACCEPT_LANGUAGE, "en-US").build());
        filter.filter(en, chain).block();
        assertThat(en.getResponse().getBodyAsString().block()).contains("Unauthorized");
    }
}
