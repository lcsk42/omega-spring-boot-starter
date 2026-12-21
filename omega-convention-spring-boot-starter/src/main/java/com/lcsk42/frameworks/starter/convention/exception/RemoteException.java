package com.lcsk42.frameworks.starter.convention.exception;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.model.I18nMessage;

import java.util.Arrays;

/**
 * RemoteException
 * <p>
 * 远程异常
 * <p>
 * 表示在远程或第三方服务交互期间发生的异常。 它封装了标准化的 {@link ErrorCode} 与国际化消息 Key
 * 以实现一致的错误处理。
 */
public class RemoteException extends AbstractException {

    /**
     * 使用 {@link BaseErrorCode#REMOTE_ERROR} 构造一个默认的远程异常。
     */
    public RemoteException() {
        this(BaseErrorCode.REMOTE_ERROR);
    }

    /**
     * 使用特定错误代码构造远程异常。
     *
     * @param errorCode 关联的错误代码。
     */
    public RemoteException(ErrorCode errorCode) {
        super(errorCode, null, null);
    }

    /**
     * 使用国际化消息与错误代码构造远程异常。
     *
     * @param message 国际化消息
     * @param errorCode 关联的错误代码
     */
    public RemoteException(I18nMessage message, ErrorCode errorCode) {
        super(errorCode, message, null);
    }

    /**
     * 使用国际化消息、异常原因与错误代码构造远程异常。
     *
     * @param message 国际化消息
     * @param throwable 异常的底层原因
     * @param errorCode 关联的错误代码
     */
    public RemoteException(I18nMessage message, Throwable throwable, ErrorCode errorCode) {
        super(errorCode, message, throwable);
    }

    /**
     * 根据错误代码与消息参数创建远程异常。
     *
     * @param errorCode 错误代码
     * @param args 消息参数
     * @return 远程异常
     */
    public static RemoteException of(ErrorCode errorCode, Object... args) {
        return new RemoteException(I18nMessage.of(errorCode.getMessageKey(), args), errorCode);
    }

    /**
     * 根据国际化消息与错误代码创建远程异常。
     *
     * @param i18nMessage 国际化消息
     * @param errorCode 错误代码
     * @return 远程异常
     */
    public static RemoteException of(I18nMessage i18nMessage, ErrorCode errorCode) {
        return new RemoteException(i18nMessage, errorCode);
    }

    /**
     * 根据消息 Key、参数与错误代码创建远程异常。
     *
     * @param messageKey 消息 Key
     * @param args 消息参数
     * @param errorCode 错误代码
     * @return 远程异常
     */
    public static RemoteException of(String messageKey, Object[] args, ErrorCode errorCode) {
        return new RemoteException(I18nMessage.of(messageKey, args), errorCode);
    }

    /**
     * 根据消息 Key、参数、异常原因与错误代码创建远程异常。
     *
     * @param messageKey 消息 Key
     * @param args 消息参数
     * @param throwable 异常原因
     * @param errorCode 错误代码
     * @return 远程异常
     */
    public static RemoteException of(String messageKey, Object[] args, Throwable throwable,
            ErrorCode errorCode) {
        return new RemoteException(I18nMessage.of(messageKey, args), throwable, errorCode);
    }

    /**
     * 返回异常的字符串表示形式。
     *
     * @return 包含错误代码和消息 Key 的字符串。
     */
    @Override
    public String toString() {
        return """
                RemoteException {
                    code='%s',
                    messageKey='%s',
                    args=%s
                }""".formatted(errorCode, messageKey, Arrays.toString(messageArgs));
    }
}
