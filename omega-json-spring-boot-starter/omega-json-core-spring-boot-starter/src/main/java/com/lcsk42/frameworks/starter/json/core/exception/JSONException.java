package com.lcsk42.frameworks.starter.json.core.exception;

/**
 * JSON 序列化/反序列化技术异常，不作为面向用户的国际化业务异常暴露。
 */
public class JSONException extends RuntimeException {

    public JSONException(String message) {
        super(message);
    }
}
