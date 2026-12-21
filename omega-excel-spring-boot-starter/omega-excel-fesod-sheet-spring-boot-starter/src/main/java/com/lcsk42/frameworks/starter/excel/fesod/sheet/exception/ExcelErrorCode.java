package com.lcsk42.frameworks.starter.excel.fesod.sheet.exception;

import com.lcsk42.frameworks.starter.convention.enums.BusinessDomainEnum;
import com.lcsk42.frameworks.starter.convention.enums.ErrorSourceEnum;
import com.lcsk42.frameworks.starter.convention.errorcode.ErrorCode;
import com.lcsk42.frameworks.starter.convention.model.ErrorNumber;
import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ExcelErrorCode implements ErrorCode {

    EXCEL_SHEET_CONFIG_INVALID(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.FILE,
            ErrorNumber.of(1),
            "error.excel.sheet-config-invalid"),
    EXCEL_RETURN_TYPE_NOT_LIST(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.FILE,
            ErrorNumber.of(2),
            "error.excel.return-type-not-list"),
    EXCEL_EXPORT_HEADER_MISSING(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.FILE,
            ErrorNumber.of(3),
            "error.excel.export-header-missing"),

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
