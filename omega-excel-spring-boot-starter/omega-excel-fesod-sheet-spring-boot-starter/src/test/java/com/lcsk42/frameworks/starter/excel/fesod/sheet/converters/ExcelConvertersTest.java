package com.lcsk42.frameworks.starter.excel.fesod.sheet.converters;

import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import org.apache.fesod.sheet.enums.CellDataTypeEnum;
import org.apache.fesod.sheet.metadata.GlobalConfiguration;
import org.apache.fesod.sheet.metadata.data.ReadCellData;
import org.apache.fesod.sheet.metadata.data.WriteCellData;
import org.apache.fesod.sheet.metadata.property.ExcelContentProperty;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExcelConvertersTest {

    enum Status implements BaseEnum<Integer> {
        OFF(0, "关闭"),
        ON(1, "开启");

        private final Integer value;
        private final String description;

        Status(Integer value, String description) {
            this.value = value;
            this.description = description;
        }

        @Override
        public Integer getValue() {
            return value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    static class Demo {
        private Status status;
    }

    @Test
    void convertsBaseEnumByDescription() throws Exception {
        ExcelBaseEnumConverter converter = new ExcelBaseEnumConverter();
        Field field = Demo.class.getDeclaredField("status");
        ExcelContentProperty contentProperty = mock(ExcelContentProperty.class);
        when(contentProperty.getField()).thenReturn(field);

        ReadCellData<?> readCellData = mock(ReadCellData.class);
        when(readCellData.getStringValue()).thenReturn("开启");
        assertThat(converter.convertToJavaData(readCellData, contentProperty,
                new GlobalConfiguration())).isEqualTo(Status.ON);
        when(readCellData.getStringValue()).thenReturn("不存在");
        assertThat(converter.convertToJavaData(readCellData, contentProperty,
                new GlobalConfiguration())).isNull();

        WriteCellData<String> write = converter.convertToExcelData(Status.ON, contentProperty,
                new GlobalConfiguration());
        assertThat(write.getStringValue()).isEqualTo("开启");
        WriteCellData<String> empty = converter.convertToExcelData(null, contentProperty,
                new GlobalConfiguration());
        assertThat(empty.getStringValue()).isEmpty();
    }

    @Test
    void convertsBigNumbersAndHandlesNull() {
        ExcelBigNumberConverter converter = new ExcelBigNumberConverter();
        ReadCellData<?> readCellData = mock(ReadCellData.class);
        when(readCellData.getData()).thenReturn("1234567890123456789");
        assertThat(converter.convertToJavaData(readCellData, null, new GlobalConfiguration()))
                .isEqualTo(1234567890123456789L);

        WriteCellData<Object> large =
                converter.convertToExcelData(1234567890123456789L, null,
                        new GlobalConfiguration());
        assertThat(large.getType()).isEqualTo(CellDataTypeEnum.STRING);
        assertThat(large.getStringValue()).isEqualTo("1234567890123456789");

        WriteCellData<Object> small = converter.convertToExcelData(123L, null,
                new GlobalConfiguration());
        assertThat(small.getType()).isEqualTo(CellDataTypeEnum.NUMBER);

        WriteCellData<Object> empty = converter.convertToExcelData(null, null,
                new GlobalConfiguration());
        assertThat(empty.getStringValue()).isEmpty();
    }

    @Test
    void convertsListsReadingAndWriting() {
        ExcelListConverter converter = new ExcelListConverter();
        ReadCellData<?> readCellData = mock(ReadCellData.class);
        when(readCellData.getStringValue()).thenReturn("a,b,c");
        assertThat(converter.convertToJavaData(readCellData, null, new GlobalConfiguration()))
                .containsExactly("a", "b", "c");
        when(readCellData.getStringValue()).thenReturn("  ");
        assertThat(converter.convertToJavaData(readCellData, null, new GlobalConfiguration()))
                .isEqualTo(List.of());

        WriteCellData<Object> write =
                converter.convertToExcelData(List.of("a", "b"), null, new GlobalConfiguration());
        assertThat(write.getStringValue()).isEqualTo("a,b");
        assertThat(converter.convertToExcelData(List.of(), null, new GlobalConfiguration())
                .getStringValue()).isEmpty();

        ExcelListWriteConverter writeConverter = new ExcelListWriteConverter();
        WriteCellData<Object> writeCellData = writeConverter.convertToExcelData(
                List.of("x", "y"), null, new GlobalConfiguration());
        assertThat(writeCellData.getStringValue()).isEqualTo("x,y");
    }
}
