package com.lcsk42.frameworks.starter.log.core.exception;

import com.lcsk42.frameworks.starter.convention.enums.BusinessDomainEnum;
import com.lcsk42.frameworks.starter.convention.enums.ErrorSourceEnum;
import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.model.ErrorNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum LogErrorCode implements ErrorCode {


    MISSING_REQUEST(ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.LOG,
            ErrorNumber.of(401),
            "error.log.missing-request"),

    READ_REQUEST_BODY_FAILED(ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.LOG,
            ErrorNumber.of(402),
            "error.log.read-request-body-failed"),

    MISSING_RESPONSE(ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.LOG,
            ErrorNumber.of(501),
            "error.log.missing-response"),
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
