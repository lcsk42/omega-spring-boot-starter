package com.lcsk42.frameworks.starter.idempotent.util;

import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.convention.model.I18nMessage;
import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.StringUtils;

/**
 * 幂等注解消息解析工具。
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class IdempotentMessageUtils {

    public static final String DEFAULT_MESSAGE_KEY = "error.idempotent.repeat-operation";

    /**
     * 根据注解消息 Key 构建幂等客户端异常。
     *
     * @param idempotent 幂等注解
     * @param errorCode 错误代码
     * @return 客户端异常
     */
    public static ClientException createException(Idempotent idempotent, ErrorCode errorCode) {
        String messageKey = idempotent != null ? idempotent.messageKey() : null;
        if (StringUtils.isBlank(messageKey)) {
            messageKey = DEFAULT_MESSAGE_KEY;
        }
        return ClientException.of(I18nMessage.of(messageKey.trim()), errorCode);
    }
}
