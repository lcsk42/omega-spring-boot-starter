package com.lcsk42.frameworks.starter.gateway.handler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.lcsk42.frameworks.starter.core.ApplicationContextHolder;
import com.lcsk42.frameworks.starter.gateway.i18n.OmegaLocaleContextResolver;
import com.lcsk42.frameworks.starter.i18n.config.I18nProperties;
import com.lcsk42.frameworks.starter.i18n.config.OmegaI18nAutoConfiguration;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayExceptionHandlerI18nTest {

    private GenericApplicationContext context;
    private GatewayExceptionHandler handler;

    @BeforeEach
    void setUp() {
        context = new GenericApplicationContext();
        context.getBeanFactory().registerSingleton("objectMapper", new ObjectMapper());
        context.refresh();
        ApplicationContextHolder holder = new ApplicationContextHolder();
        holder.setApplicationContext(context);
        holder.postProcessBeanFactory(context.getBeanFactory());

        I18nProperties properties = new I18nProperties();
        I18nMessageResolver resolver = new I18nMessageResolver(
                OmegaI18nAutoConfiguration.buildMessageSource(
                        new org.springframework.mock.env.MockEnvironment(),
                        properties),
                properties);
        handler = new GatewayExceptionHandler(resolver, new OmegaLocaleContextResolver(properties));
    }

    @AfterEach
    void tearDown() {
        context.close();
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "applicationContext", null);
        ReflectionTestUtils.setField(ApplicationContextHolder.class, "beanFactory", null);
    }

    @Test
    void localizesUnexpectedExceptionByAcceptLanguage() {
        MockServerWebExchange zh = MockServerWebExchange.from(MockServerHttpRequest.get("/api")
                .header(HttpHeaders.ACCEPT_LANGUAGE, "zh-CN").build());
        handler.handle(zh, new IllegalStateException("boom")).block();
        assertThat(zh.getResponse().getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(zh.getResponse().getHeaders().getFirst(HttpHeaders.CONTENT_LANGUAGE))
                .isEqualTo("zh-CN");
        assertThat(zh.getResponse().getBodyAsString().block()).contains("服务器内部错误")
                .doesNotContain("boom");

        MockServerWebExchange en = MockServerWebExchange.from(MockServerHttpRequest.get("/api")
                .header(HttpHeaders.ACCEPT_LANGUAGE, "en-US").build());
        handler.handle(en, new IllegalStateException("boom")).block();
        assertThat(en.getResponse().getBodyAsString().block()).contains("Internal server error");
    }

    @Test
    void localizesStatusExceptionWithoutReasonAndPreservesCustomReason() {
        MockServerWebExchange zh = MockServerWebExchange.from(MockServerHttpRequest.get("/api")
                .header(HttpHeaders.ACCEPT_LANGUAGE, "zh-CN").build());
        handler.handle(zh, new ResponseStatusException(HttpStatus.BAD_REQUEST)).block();
        assertThat(zh.getResponse().getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(zh.getResponse().getBodyAsString().block()).contains("请求参数错误");

        MockServerWebExchange custom = MockServerWebExchange.from(MockServerHttpRequest.get("/api")
                .header(HttpHeaders.ACCEPT_LANGUAGE, "en-US").build());
        handler.handle(custom, new ResponseStatusException(HttpStatus.BAD_REQUEST, "custom reason"))
                .block();
        assertThat(custom.getResponse().getBodyAsString().block()).contains("custom reason");
    }
}
