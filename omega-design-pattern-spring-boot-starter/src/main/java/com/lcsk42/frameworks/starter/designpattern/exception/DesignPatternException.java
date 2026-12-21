package com.lcsk42.frameworks.starter.designpattern.exception;

/**
 * 策略/责任链配置错误等技术异常，不作为面向用户的国际化业务异常暴露。
 */
public class DesignPatternException extends RuntimeException {

    public DesignPatternException(String message) {
        super(message);
    }
}
