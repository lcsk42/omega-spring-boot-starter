package com.lcsk42.frameworks.starter.gateway.handler;

import com.lcsk42.frameworks.starter.gateway.util.ServerUtil;
import com.lcsk42.frameworks.starter.i18n.context.I18nContext;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.NotFoundException;
import org.springframework.context.i18n.LocaleContext;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.lang.NonNull;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.i18n.LocaleContextResolver;
import reactor.core.publisher.Mono;

import java.util.Locale;
import java.util.Optional;

@Slf4j
@Order(-1)
public class GatewayExceptionHandler implements ErrorWebExceptionHandler {

    private final I18nMessageResolver messageResolver;
    private final LocaleContextResolver localeContextResolver;

    public GatewayExceptionHandler() {
        this(null, null);
    }

    public GatewayExceptionHandler(I18nMessageResolver messageResolver,
            LocaleContextResolver localeContextResolver) {
        this.messageResolver = messageResolver;
        this.localeContextResolver = localeContextResolver;
    }

    private record StatusMessage(HttpStatusCode code, String message) {
        public static StatusMessage of(HttpStatusCode code, String message) {
            return new StatusMessage(code, message);
        }
    }

    @Override
    @NonNull
    public Mono<Void> handle(@NonNull ServerWebExchange exchange, @NonNull Throwable ex) {
        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        Locale locale = resolveLocale(exchange);
        response.getHeaders().set(HttpHeaders.CONTENT_LANGUAGE, locale.toLanguageTag());

        ServerHttpRequest request = exchange.getRequest();
        String requestId = ServerUtil.getRequestId(request);

        StatusMessage statusMessage = switch (ex) {
            case NotFoundException ignored -> {
                log.error("404 Not Found: {}", ex.getMessage());
                yield StatusMessage.of(HttpStatus.NOT_FOUND,
                        resolveGatewayMessage(HttpStatus.NOT_FOUND, locale));
            }
            case ResponseStatusException statusException -> {
                log.error("Response Status Exception: {}", statusException.getMessage());
                String reason = Optional.ofNullable(statusException.getReason())
                        .filter(StringUtils::isNotBlank)
                        .orElseGet(() -> resolveGatewayMessage(statusException.getStatusCode(),
                                locale));
                yield StatusMessage.of(statusException.getStatusCode(), reason);
            }
            default -> {
                log.error("Internal Server Error: {}", ex.getMessage(), ex);
                yield StatusMessage.of(HttpStatus.INTERNAL_SERVER_ERROR,
                        resolveGatewayMessage(HttpStatus.INTERNAL_SERVER_ERROR, locale));
            }
        };

        return ServerUtil.write(response, statusMessage.code, statusMessage.message, requestId);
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

    private String resolveGatewayMessage(HttpStatusCode statusCode, Locale locale) {
        String key;
        String defaultMessage;
        HttpStatus resolved = HttpStatus.resolve(statusCode.value());
        defaultMessage = resolved != null ? resolved.getReasonPhrase() : "Request failed";
        key = switch (statusCode.value()) {
            case 400 -> "error.gateway.bad-request";
            case 401 -> "error.gateway.unauthorized";
            case 403 -> "error.gateway.forbidden";
            case 404 -> "error.gateway.not-found";
            case 405 -> "error.gateway.method-not-allowed";
            case 429 -> "error.gateway.too-many-requests";
            case 503 -> "error.gateway.service-unavailable";
            case 500 -> "error.gateway.internal-error";
            default -> "error.gateway.request-failed";
        };
        if (messageResolver != null) {
            return messageResolver.getMessage(key, null, defaultMessage, locale);
        }
        return defaultMessage;
    }
}
