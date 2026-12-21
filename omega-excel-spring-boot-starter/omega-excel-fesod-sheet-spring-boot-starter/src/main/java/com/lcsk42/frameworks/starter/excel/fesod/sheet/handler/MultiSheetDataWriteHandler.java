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
        check(excelResponse);
        List<?> dataList = (List<?>) o;
        Sheet[] sheets = excelResponse.sheets();
        if (dataList.size() != sheets.length) {
            throw ExcelErrorCode.EXCEL_SHEET_CONFIG_INVALID.toServiceException();
        }
        ExcelWriter excelWriter = getExcelWriter(response, excelResponse);

        try {
            for (int i = 0; i < sheets.length; i++) {
                Sheet sheet = sheets[i];
                List<?> eleList = (List<?>) dataList.get(i);

                WriteSheet writeSheet;
                if (CollectionUtils.isEmpty(eleList)) {
                    Integer sheetNo = sheet.sheetNo() >= 0 ? sheet.sheetNo() : null;
                    writeSheet = FesodSheet.writerSheet(sheetNo, sheet.sheetName()).build();
                } else {
                    Class<?> dataClass = eleList.getFirst().getClass();
                    writeSheet = getWriteSheet(sheet, dataClass);
                }
                excelWriter.write(eleList, writeSheet);
            }
        } finally {
            excelWriter.finish();
        }
    }
}
