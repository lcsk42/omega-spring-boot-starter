package com.lcsk42.frameworks.starter.ratelimiter.exception;

import com.lcsk42.frameworks.starter.convention.enums.BusinessDomainEnum;
import com.lcsk42.frameworks.starter.convention.enums.ErrorSourceEnum;
import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.model.ErrorNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum RateLimiterErrorCode implements ErrorCode {

    RATE_LIMITER_EXCEPTION(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.RATE_LIMITER,
            ErrorNumber.of(1),
            "error.rate-limiter.rate-limiter-exception"),
    RATE_LIMITER_KEY_EVAL_EXCEPTION(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.RATE_LIMITER,
            ErrorNumber.of(1),
            "error.rate-limiter.rate-limiter-key-eval-exception"),
    RATE_LIMITER_GET_IP_EXCEPTION(
            ErrorSourceEnum.SERVICE,
            BusinessDomainEnum.RATE_LIMITER,
            ErrorNumber.of(1),
            "error.rate-limiter.rate-limiter-get-ip-exception"),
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
