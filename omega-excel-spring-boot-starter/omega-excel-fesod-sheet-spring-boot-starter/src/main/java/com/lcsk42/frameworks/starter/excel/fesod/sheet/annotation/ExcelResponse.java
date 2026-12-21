package com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation;

import org.apache.fesod.sheet.converters.Converter;
import org.apache.fesod.sheet.support.ExcelTypeEnum;
import org.apache.fesod.sheet.write.handler.WriteHandler;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 返回值转换为 Excel 文件注解
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ExcelResponse {

    /**
     * 文件名称（支持日期表达式和快捷符，需使用大括号包裹）
     * 默认为 yyyyMMddHHmmssSSS 20261116153301123
     * <p>
     * 文件{yyyyMMddHHmmss} -> 文件20261106153705
     * 文件{yyyyMMdd}明细{HHmmss} -> 文件20261106明细153705
     * 文件{datetime} -> 文件20261106153705
     * </p>
     */
    String name() default "{timestamp}";

    /**
     * 文件类型
     */
    ExcelTypeEnum excelType() default ExcelTypeEnum.XLSX;

    /**
     * 是否随机密码
     */
    boolean randomPassword() default false;

    /**
     * 文件密码
     */
    String password() default "";

    /**
     * sheet 名称，支持多个
     */
    Sheet[] sheets() default @Sheet(sheetName = "Sheet1");

    /**
     * 是否内存操作
     */
    boolean inMemory() default false;


    /**
     * 拦截器，自定义样式等处理器
     */
    Class<? extends WriteHandler>[] writeHandler() default {};

    /**
     * 转换器
     */
    Class<? extends Converter>[] converter() default {};
}
