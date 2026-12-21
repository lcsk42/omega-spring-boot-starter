package com.lcsk42.frameworks.starter.idempotent.exception;

/**
 * 幂等配置或使用方式错误的技术异常，不作为面向用户的国际化业务异常暴露。
 */
public class IdempotentException extends RuntimeException {

    public IdempotentException(String message) {
        super(message);
    }
}
