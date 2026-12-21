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
            "@ExcelResponse sheet configuration is invalid"),
    EXCEL_RETURN_TYPE_NOT_LIST(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.FILE,
            ErrorNumber.of(2),
            "@ExcelResponse return value must be of type List"),
    EXCEL_EXPORT_HEADER_MISSING(
            ErrorSourceEnum.REMOTE,
            BusinessDomainEnum.FILE,
            ErrorNumber.of(3),
            "Exported data is missing header information"),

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
     * 人类可读的错误消息。
     * <p>
     * 应提供足够的排错上下文信息，同时确保可以安全暴露给客户端。
     * </p>
     */
    private final String message;
}
