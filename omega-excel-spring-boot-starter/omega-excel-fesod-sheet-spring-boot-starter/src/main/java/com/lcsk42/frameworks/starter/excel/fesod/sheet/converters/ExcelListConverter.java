package com.lcsk42.frameworks.starter.excel.fesod.sheet.converters;


import com.lcsk42.frameworks.starter.core.constant.StringConstant;
import org.apache.commons.lang3.StringUtils;
import org.apache.fesod.sheet.converters.Converter;
import org.apache.fesod.sheet.enums.CellDataTypeEnum;
import org.apache.fesod.sheet.metadata.GlobalConfiguration;
import org.apache.fesod.sheet.metadata.data.ReadCellData;
import org.apache.fesod.sheet.metadata.data.WriteCellData;
import org.apache.fesod.sheet.metadata.property.ExcelContentProperty;

import java.util.List;

/**
 * Excel List 集合转换器
 *
 * <p>
 * 仅适合 List<基本类型> <=> xxx,xxx 转换
 * </p>
 */
@SuppressWarnings("rawtypes")
public class ExcelListConverter implements Converter<List> {

    @Override
    public Class supportJavaTypeKey() {
        return List.class;
    }

    @Override
    public CellDataTypeEnum supportExcelTypeKey() {
        return CellDataTypeEnum.STRING;
    }

    @Override
    public List convertToJavaData(ReadCellData<?> cellData, ExcelContentProperty contentProperty,
            GlobalConfiguration globalConfiguration) {
        String stringValue = cellData.getStringValue();
        if (StringUtils.isBlank(stringValue)) {
            return List.of();
        }
        String[] values = StringUtils.split(stringValue, StringConstant.COMMA);
        return values == null ? List.of() : List.of(values);
    }

    @Override
    public WriteCellData<Object> convertToExcelData(List value,
            ExcelContentProperty contentProperty,
            GlobalConfiguration globalConfiguration) {
        WriteCellData<Object> writeCellData =
                new WriteCellData<>(StringUtils.join(value, StringConstant.COMMA));
        writeCellData.setType(CellDataTypeEnum.STRING);
        return writeCellData;
    }
}
