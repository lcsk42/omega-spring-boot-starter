package com.lcsk42.frameworks.starter.excel.fesod.sheet.event;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.vo.ExcelImportErrorMessage;
import org.apache.fesod.sheet.event.AnalysisEventListener;

import java.util.List;

public abstract class ListAnalysisEventListener<T> extends AnalysisEventListener<T> {

    /**
     * 获取 excel 解析的对象列表
     *
     * @return 集合
     */
    public abstract List<T> listData();

    /**
     * 获取异常校验结果
     *
     * @return 集合
     */
    public abstract List<ExcelImportErrorMessage> listErrors();

}
