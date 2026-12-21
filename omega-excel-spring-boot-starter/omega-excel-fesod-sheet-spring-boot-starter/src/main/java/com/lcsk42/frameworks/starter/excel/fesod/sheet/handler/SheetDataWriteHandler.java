package com.lcsk42.frameworks.starter.excel.fesod.sheet.handler;

import com.lcsk42.frameworks.starter.core.constant.StringConstant;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.ExcelResponse;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.Sheet;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.constant.ExcelConstant;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.converters.ExcelBaseEnumConverter;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.converters.ExcelBigNumberConverter;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.converters.ExcelListConverter;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.converters.ExcelListWriteConverter;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.exception.ExcelErrorCode;
import jakarta.servlet.http.HttpServletResponse;
import lombok.SneakyThrows;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.fesod.sheet.ExcelWriter;
import org.apache.fesod.sheet.FesodSheet;
import org.apache.fesod.sheet.converters.Converter;
import org.apache.fesod.sheet.write.builder.ExcelWriterBuilder;
import org.apache.fesod.sheet.write.builder.ExcelWriterSheetBuilder;
import org.apache.fesod.sheet.write.handler.WriteHandler;
import org.apache.fesod.sheet.write.metadata.WriteSheet;
import org.apache.fesod.sheet.write.style.column.LongestMatchColumnWidthStyleStrategy;
import org.springframework.beans.BeanUtils;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;

public interface SheetDataWriteHandler {


    /**
     * 是否支持
     */
    boolean support(Object o);

    /**
     * 校验
     */
    default void check(ExcelResponse excelResponse) {
        if (ArrayUtils.isEmpty(excelResponse.sheets())) {
            throw ExcelErrorCode.EXCEL_SHEET_CONFIG_INVALID.toServiceException();
        }
    }

    /**
     * 写成对象
     */
    void write(Object o, HttpServletResponse response, ExcelResponse excelResponse);


    @SuppressWarnings("rawtypes")
    @SneakyThrows(IOException.class)
    default ExcelWriter getExcelWriter(HttpServletResponse response, ExcelResponse excelResponse) {
        ExcelWriterBuilder excelWriterBuilder = FesodSheet.write(response.getOutputStream())
                // 自动适配宽度
                .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy())
                // 自动转换大数值
                .registerConverter(new ExcelBigNumberConverter())
                // 自动转换枚举
                .registerConverter(new ExcelBaseEnumConverter())
                // 自动转换 List
                .registerConverter(new ExcelListConverter())
                .autoCloseStream(true)
                .excelType(excelResponse.excelType())
                .inMemory(excelResponse.inMemory());

        boolean randomPassword = excelResponse.randomPassword();
        if (randomPassword) {
            String password = UUID.randomUUID().toString().replace(StringConstant.DASHED,
                    StringConstant.EMPTY);
            excelWriterBuilder.password(password);
            response.setHeader(ExcelConstant.EXCEL_PASSWORD, password);
        } else {
            String password = excelResponse.password();
            if (StringUtils.isNotBlank(password)) {
                excelWriterBuilder.password(password);
            }
        }

        for (Class<? extends WriteHandler> clazz : excelResponse.writeHandler()) {
            excelWriterBuilder.registerWriteHandler(BeanUtils.instantiateClass(clazz));
        }


        for (Class<? extends Converter> clazz : excelResponse.converter()) {
            excelWriterBuilder.registerConverter(BeanUtils.instantiateClass(clazz));
        }

        return excelWriterBuilder.build();
    }

    default WriteSheet getWriteSheet(Sheet sheet, Class<?> dataClass) {

        Integer sheetNo = sheet.sheetNo() >= 0 ? sheet.sheetNo() : null;
        String sheetName = sheet.sheetName();

        ExcelWriterSheetBuilder excelWriterSheetBuilder =
                FesodSheet.writerSheet(sheetNo, sheetName)
                        // 自动转换大数值
                        .registerConverter(new ExcelBigNumberConverter())
                        // 自动转换枚举
                        .registerConverter(new ExcelBaseEnumConverter())
                        // 自动转换 List
                        .registerConverter(new ExcelListWriteConverter())
                        // 自动列宽
                        .registerWriteHandler(new LongestMatchColumnWidthStyleStrategy());

        if (Objects.nonNull(dataClass)) {
            excelWriterSheetBuilder.head(dataClass);
            return excelWriterSheetBuilder.build();
        } else {
            throw ExcelErrorCode.EXCEL_EXPORT_HEADER_MISSING.toServiceException();
        }
    }
}
