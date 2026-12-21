package com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.event.DefaultAnalysisEventListener;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.event.ListAnalysisEventListener;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 获取 Excel 数据注解
 */
@Documented
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface RequestExcelData {

    /**
     * 前端上传文件字段名称 file
     */
    String fileName() default "file";

    /**
     * 是否跳过空行
     *
     * @return 默认跳过
     */
    boolean ignoreEmptyRow() default false;

    /**
     * 读取的标题行数
     */
    int headRowNumber() default 1;

    /**
     * 读取的监听器类
     */
    Class<? extends ListAnalysisEventListener<?>> readListener() default DefaultAnalysisEventListener.class;
}
