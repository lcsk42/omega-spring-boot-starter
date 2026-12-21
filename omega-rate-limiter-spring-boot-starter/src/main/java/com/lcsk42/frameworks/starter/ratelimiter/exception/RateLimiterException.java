package com.lcsk42.frameworks.starter.ratelimiter.exception;

import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.convention.model.I18nMessage;

public class RateLimiterException extends ServiceException {

    public RateLimiterException(ErrorCode errorCode) {
        super(errorCode);
    }

    public RateLimiterException(I18nMessage message, ErrorCode errorCode) {
        super(message, errorCode);
    }

    public RateLimiterException(I18nMessage message, Throwable throwable, ErrorCode errorCode) {
        super(message, throwable, errorCode);
    }

    public static RateLimiterException of(ErrorCode errorCode, Object... args) {
        return new RateLimiterException(I18nMessage.of(errorCode.getMessageKey(), args), errorCode);
    }

    public static RateLimiterException of(I18nMessage message, ErrorCode errorCode) {
        return new RateLimiterException(message, errorCode);
    }

    public static RateLimiterException of(String messageKey, Object[] args, ErrorCode errorCode) {
        return new RateLimiterException(I18nMessage.of(messageKey, args), errorCode);
    }
}
