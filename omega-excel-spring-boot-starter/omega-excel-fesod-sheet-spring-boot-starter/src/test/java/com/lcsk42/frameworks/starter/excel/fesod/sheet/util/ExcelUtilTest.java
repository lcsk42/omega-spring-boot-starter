package com.lcsk42.frameworks.starter.excel.fesod.sheet.util;

import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelUtilTest {

    public static class Row {
        @ExcelProperty("name")
        private String name;

        public Row() {}

        public Row(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }
    }

    @Test
    void exportsListAsXlsxResponse() {
        MockHttpServletResponse response = new MockHttpServletResponse();
        ExcelUtil.export(List.of(new Row("a"), new Row("b")), "report", Row.class, response);

        assertThat(response.getContentType())
                .startsWith("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        assertThat(response.getHeader("Content-Disposition")).contains("report").contains(".xlsx");
        assertThat(response.getContentAsByteArray()).isNotEmpty();
    }
}
