package com.lcsk42.frameworks.starter.gateway.filter;

import com.lcsk42.frameworks.starter.common.util.JwtUtil;
import com.lcsk42.frameworks.starter.core.constant.OrderedConstant;
import com.lcsk42.frameworks.starter.gateway.config.GatewayConfiguration;
import com.lcsk42.frameworks.starter.gateway.util.ServerUtil;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.PathContainer;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.i18n.LocaleContextResolver;
import org.springframework.web.util.pattern.PathPattern;
import org.springframework.web.util.pattern.PathPatternParser;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

@Order(OrderedConstant.Filter.TOKEN)
public class TokenValidateGlobalFilter implements GlobalFilter {

    private final GatewayConfiguration configuration;
    private final I18nMessageResolver messageResolver;
    private final LocaleContextResolver localeContextResolver;

    public TokenValidateGlobalFilter(GatewayConfiguration configuration) {
        this(configuration, null, null);
    }

    public TokenValidateGlobalFilter(GatewayConfiguration configuration,
            I18nMessageResolver messageResolver, LocaleContextResolver localeContextResolver) {
        this.configuration = configuration;
        this.messageResolver = messageResolver;
        this.localeContextResolver = localeContextResolver;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {

        if (!configuration.getValidateToken()) {
            return chain.filter(exchange);
        }

        ServerHttpRequest request = exchange.getRequest();

        if (isRequestAllowed(request, configuration.getAllowList())) {
            return chain.filter(exchange);
        }

        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);

        return Optional.ofNullable(authorization)
                .flatMap(token -> JwtUtil.parseToken(token, configuration.getTokenSecret()))
                .map(userInfoDTO -> chain.filter(exchange))
                .orElseGet(() -> {
                    ServerHttpResponse response = exchange.getResponse();
                    Locale locale = resolveLocale(exchange);
                    response.getHeaders().set(HttpHeaders.CONTENT_LANGUAGE, locale.toLanguageTag());
                    String message = messageResolver != null
                            ? messageResolver.getMessage("error.gateway.unauthorized", null,
                                    HttpStatus.UNAUTHORIZED.getReasonPhrase(), locale)
                            : HttpStatus.UNAUTHORIZED.getReasonPhrase();
                    String requestId = ServerUtil.getRequestId(request);
                    return ServerUtil.write(
                            response,
                            HttpStatus.UNAUTHORIZED,
                            message,
                            requestId);
                });
    }

    private Locale resolveLocale(ServerWebExchange exchange) {
        LocaleContext localeContext = null;
        if (localeContextResolver != null) {
            localeContext = localeContextResolver.resolveLocaleContext(exchange);
        }
        if (localeContext == null) {
            localeContext = exchange.getLocaleContext();
        }
        if (localeContext != null && localeContext.getLocale() != null) {
            return localeContext.getLocale();
        }
        return I18nContext.getLocale();
    }


    private boolean isRequestAllowed(ServerHttpRequest request,
            List<GatewayConfiguration.HttpEndpoint> allowList) {

        HttpMethod requestMethod = request.getMethod();
        String requestPath = request.getPath().toString();

        // 忽略文档相关接口
        if (Stream.of(
                "/",
                "/doc.html",
                "/favicon.ico",
                "/swagger-ui.html",
                "/swagger-ui/**",
                "/v3/api-docs/**",
                "/webjars/**",
                "/*/doc/**",
                "/*/v2/api-docs/**",
                "/*/v3/api-docs/**",
                "/*/webjars/**",
                "/*/swagger-resources/**",
                "/*/swagger-ui.html")
                .anyMatch(resourcePath -> isPathMatch(requestPath, resourcePath))) {
            return true;
        }

        // 白名单为空，直接返回 false
        if (CollectionUtils.isEmpty(allowList)) {
            return false;
        }

        // 是否在白名单中
        return allowList.stream()
                .anyMatch(endpoint -> isMethodMatch(requestMethod, endpoint.getMethod()) &&
                        isPathMatch(requestPath, endpoint.getPath()));
    }

    private static boolean isMethodMatch(HttpMethod requestMethod, String endpointMethod) {
        if (StringUtils.isBlank(endpointMethod)) {
            return true;
        }
        return requestMethod.name().equalsIgnoreCase(endpointMethod);
    }

    private static boolean isPathMatch(String requestPath, String endpointPath) {
        if (StringUtils.isAnyBlank(requestPath, endpointPath)) {
            return false;
        }
        PathPattern pattern = PathPatternParser.defaultInstance.parse(endpointPath);
        return pattern.matches(PathContainer.parsePath(requestPath));
    }
}
