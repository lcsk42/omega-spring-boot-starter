package com.lcsk42.frameworks.starter.idempotent.exception;

import com.lcsk42.frameworks.starter.convention.enums.BusinessDomainEnum;
import com.lcsk42.frameworks.starter.convention.enums.ErrorSourceEnum;
import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.model.ErrorNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum IdempotentErrorCode implements ErrorCode {

    IDEMPOTENT_TOKEN_NULL_ERROR(ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.IDEMPOTENT,
            ErrorNumber.of(1),
            "error.idempotent.idempotent-token-null-error"),

    IDEMPOTENT_TOKEN_DELETE_ERROR(ErrorSourceEnum.CLIENT,
            BusinessDomainEnum.IDEMPOTENT,
            ErrorNumber.of(2),
            "error.idempotent.idempotent-token-delete-error"),

    ;

    /**
     * 错误来源（客户端/服务端/远程）。
     */
    private final ErrorSourceEnum errorSourceEnum;

    /**
     * 错误发生的业务域。
     */
    private final BusinessDomainEnum businessDomainEnum;

    /**
     * 业务域内的唯一错误编号。
     */
    private final ErrorNumber errorNumber;

    /**
     * 国际化消息 Key，对应 messages*.properties 中的文案键。
     */
    private final String messageKey;
}
