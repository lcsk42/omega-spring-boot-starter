package com.lcsk42.frameworks.starter.excel.fesod.sheet.handler;


import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.ExcelResponse;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.Sheet;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.exception.ExcelErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.collections4.CollectionUtils;
import org.apache.fesod.sheet.ExcelWriter;
import org.apache.fesod.sheet.FesodSheet;
import org.apache.fesod.sheet.write.metadata.WriteSheet;

import java.util.List;

public class SingleSheetDataWriteHandler implements SheetDataWriteHandler {

    @Override
    public boolean support(Object o) {
        if (o instanceof List<?> dataList) {
            // 空列表默认按单 sheet 处理，避免导出空文件
            return dataList.isEmpty() || !(dataList.getFirst() instanceof List);
        }
        throw ExcelErrorCode.EXCEL_RETURN_TYPE_NOT_LIST.toServiceException();
    }

    @Override
    public void write(Object o, HttpServletResponse response, ExcelResponse excelResponse) {
        check(excelResponse);
        List<?> dataList = (List<?>) o;
        ExcelWriter excelWriter = getExcelWriter(response, excelResponse);

        try {
            Sheet sheet = excelResponse.sheets()[0];
            WriteSheet writeSheet;
            if (CollectionUtils.isEmpty(dataList)) {
                Integer sheetNo = sheet.sheetNo() >= 0 ? sheet.sheetNo() : null;
                writeSheet = FesodSheet.writerSheet(sheetNo, sheet.sheetName()).build();
            } else {
                Class<?> dataClass = dataList.getFirst().getClass();
                writeSheet = getWriteSheet(sheet, dataClass);
            }
            excelWriter.write(dataList, writeSheet);
        } finally {
            excelWriter.finish();
        }
    }
}
