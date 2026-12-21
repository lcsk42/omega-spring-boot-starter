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

public class MultiSheetDataWriteHandler implements SheetDataWriteHandler {
    @Override
    public boolean support(Object o) {
        if (o instanceof List<?> dataList) {
            return CollectionUtils.isNotEmpty(dataList) && dataList.getFirst() instanceof List;
        }
        throw ExcelErrorCode.EXCEL_RETURN_TYPE_NOT_LIST.toServiceException();
    }

    @Override
    public void write(Object o, HttpServletResponse response, ExcelResponse excelResponse) {
        List<?> dataList = (List<?>) o;
        ExcelWriter excelWriter = getExcelWriter(response, excelResponse);


        Sheet[] sheets = excelResponse.sheets();

        WriteSheet writeSheet;
        for (int i = 0; i < sheets.length; i++) {
            List<?> eleList = (List<?>) dataList.get(i);

            if (CollectionUtils.isEmpty(eleList)) {
                writeSheet = FesodSheet.writerSheet(excelResponse.sheets()[i].sheetName()).build();
            } else {
                Class<?> dataClass = dataList.getFirst().getClass();
                writeSheet = getWriteSheet(excelResponse.sheets()[0], dataClass);
            }
            excelWriter.write(dataList, writeSheet);
        }
        excelWriter.finish();
    }
}
