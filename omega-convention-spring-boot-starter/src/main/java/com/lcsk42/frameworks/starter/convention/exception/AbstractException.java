package com.lcsk42.frameworks.starter.convention.exception;

import com.lcsk42.frameworks.starter.convention.enums.ErrorSourceEnum;
import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.model.I18nMessage;
import lombok.Getter;

import java.util.Objects;

/**
 * AbstractException
 * <p>
 * 自定义运行时异常的基类，携带标准化的错误代码、错误来源与国际化的消息 Key 与参数。
 * </p>
 */
@Getter
public abstract class AbstractException extends RuntimeException {

    /**
     * 表示错误类型的标准化错误代码。
     */
    public final String errorCode;

    /**
     * 错误来源，用于网关/全局异常处理器映射 HTTP 状态码。
     */
    public final ErrorSourceEnum errorSourceEnum;

    /**
     * 国际化消息 Key。
     */
    public final String messageKey;

    /**
     * 国际化消息格式化参数。
     */
    public final Object[] messageArgs;

    /**
     * 使用错误代码与国际化消息构造异常。
     *
     * @param errorCode 关联的错误代码
     * @param message 国际化消息 Key 与参数，为 null 时使用错误代码对应的消息 Key
     * @param throwable 异常的根源原因
     */
    protected AbstractException(ErrorCode errorCode, I18nMessage message, Throwable throwable) {
        super(buildTechnicalMessage(errorCode, message), throwable);
        Objects.requireNonNull(errorCode, "errorCode must not be null");
        I18nMessage resolved = message != null ? message
                : I18nMessage.of(errorCode.getMessageKey());
        this.errorCode = errorCode.getCode();
        this.errorSourceEnum = errorCode.getErrorSourceEnum();
        this.messageKey = resolved.key();
        this.messageArgs = resolved.args();
    }

    private static String buildTechnicalMessage(ErrorCode errorCode, I18nMessage message) {
        Objects.requireNonNull(errorCode, "errorCode must not be null");
        String key = message != null ? message.key() : errorCode.getMessageKey();
        return errorCode.getCode() + " [" + key + "]";
    }
}
