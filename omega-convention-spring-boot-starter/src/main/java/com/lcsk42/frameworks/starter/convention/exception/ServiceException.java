package com.lcsk42.frameworks.starter.convention.exception;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.model.I18nMessage;

import java.util.Arrays;

/**
 * ServiceException
 * <p>
 * 服务异常
 * <p>
 * 表示在内部服务逻辑执行期间发生的异常。 封装了 {@link ErrorCode} 与国际化消息 Key，以提供结构化的错误信息。
 */
public class ServiceException extends AbstractException {

    /**
     * 使用 {@link BaseErrorCode#SERVICE_ERROR} 构造一个默认的服务异常。
     */
    public ServiceException() {
        this(BaseErrorCode.SERVICE_ERROR);
    }

    /**
     * 使用特定错误代码构造服务异常。
     *
     * @param errorCode 关联的错误代码。
     */
    public ServiceException(ErrorCode errorCode) {
        super(errorCode, null, null);
    }

    /**
     * 使用国际化消息与错误代码构造服务异常。
     *
     * @param message 国际化消息
     * @param errorCode 关联的错误代码
     */
    public ServiceException(I18nMessage message, ErrorCode errorCode) {
        super(errorCode, message, null);
    }

    /**
     * 使用国际化消息、异常原因与错误代码构造服务异常。
     *
     * @param message 国际化消息
     * @param throwable 异常的底层原因
     * @param errorCode 关联的错误代码
     */
    public ServiceException(I18nMessage message, Throwable throwable, ErrorCode errorCode) {
        super(errorCode, message, throwable);
    }

    /**
     * 根据错误代码与消息参数创建服务异常。
     *
     * @param errorCode 错误代码
     * @param args 消息参数
     * @return 服务异常
     */
    public static ServiceException of(ErrorCode errorCode, Object... args) {
        return new ServiceException(I18nMessage.of(errorCode.getMessageKey(), args), errorCode);
    }

    /**
     * 根据国际化消息与错误代码创建服务异常。
     *
     * @param i18nMessage 国际化消息
     * @param errorCode 错误代码
     * @return 服务异常
     */
    public static ServiceException of(I18nMessage i18nMessage, ErrorCode errorCode) {
        return new ServiceException(i18nMessage, errorCode);
    }

    /**
     * 根据消息 Key、参数与错误代码创建服务异常。
     *
     * @param messageKey 消息 Key
     * @param args 消息参数
     * @param errorCode 错误代码
     * @return 服务异常
     */
    public static ServiceException of(String messageKey, Object[] args, ErrorCode errorCode) {
        return new ServiceException(I18nMessage.of(messageKey, args), errorCode);
    }

    /**
     * 根据消息 Key、参数、异常原因与错误代码创建服务异常。
     *
     * @param messageKey 消息 Key
     * @param args 消息参数
     * @param throwable 异常原因
     * @param errorCode 错误代码
     * @return 服务异常
     */
    public static ServiceException of(String messageKey, Object[] args, Throwable throwable,
            ErrorCode errorCode) {
        return new ServiceException(I18nMessage.of(messageKey, args), throwable, errorCode);
    }

    /**
     * 返回异常的字符串表示形式。
     *
     * @return 包含错误代码和消息 Key 的字符串。
     */
    @Override
    public String toString() {
        return """
                ServiceException {
                    code='%s',
                    messageKey='%s',
                    args=%s
                }""".formatted(errorCode, messageKey, Arrays.toString(messageArgs));
    }
}
