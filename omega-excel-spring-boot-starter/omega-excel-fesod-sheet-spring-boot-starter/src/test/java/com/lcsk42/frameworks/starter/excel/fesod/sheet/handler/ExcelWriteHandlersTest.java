package com.lcsk42.frameworks.starter.excel.fesod.sheet.handler;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.ExcelResponse;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.Sheet;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.exception.ExcelErrorCode;
import org.apache.fesod.sheet.FesodSheet;
import org.apache.fesod.sheet.annotation.ExcelProperty;
import org.apache.fesod.sheet.context.AnalysisContext;
import org.apache.fesod.sheet.event.AnalysisEventListener;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.ByteArrayInputStream;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ExcelWriteHandlersTest {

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

    static class Annotations {
        @ExcelResponse(name = "single")
        void single() {}

        @ExcelResponse(name = "multi", sheets = {@Sheet(sheetName = "first"),
                @Sheet(sheetName = "second")})
        void multi() {}
    }

    private ExcelResponse annotation(String method) throws Exception {
        return Annotations.class.getDeclaredMethod(method).getAnnotation(ExcelResponse.class);
    }

    private List<String> readSheetNames(byte[] bytes, List<Row> rows) {
        List<String> sheetNames = new ArrayList<>();
        FesodSheet.read(new ByteArrayInputStream(bytes), Row.class,
                new AnalysisEventListener<Row>() {
                    @Override
                    public void invoke(Row data, AnalysisContext context) {
                        rows.add(data);
                        sheetNames.add(context.readSheetHolder().getSheetName());
                    }

                    @Override
                    public void doAfterAllAnalysed(AnalysisContext context) {}
                }).doReadAll();
        return sheetNames;
    }

    @Test
    void singleSheetHandlerWritesReadableWorkbookAndSupportsEmptyList() throws Exception {
        SingleSheetDataWriteHandler handler = new SingleSheetDataWriteHandler();
        assertThat(handler.support(List.of(new Row("a")))).isTrue();
        assertThat(handler.support(List.of())).isTrue();
        assertThat(handler.support(List.of(List.of(new Row("a"))))).isFalse();
        assertThatThrownBy(() -> handler.support("not-list"))
                .isInstanceOf(Exception.class);

        MockHttpServletResponse response = new MockHttpServletResponse();
        handler.write(List.of(new Row("alice"), new Row("bob")), response, annotation("single"));
        byte[] bytes = response.getContentAsByteArray();
        assertThat(bytes).isNotEmpty();

        List<Row> rows = new ArrayList<>();
        List<String> sheetNames = readSheetNames(bytes, rows);
        assertThat(rows).extracting(Row::getName).containsExactly("alice", "bob");
        assertThat(sheetNames).containsOnly("Sheet1");

        MockHttpServletResponse emptyResponse = new MockHttpServletResponse();
        handler.write(List.of(), emptyResponse, annotation("single"));
        assertThat(emptyResponse.getContentAsByteArray()).isNotEmpty();
    }

    @Test
    void multiSheetHandlerWritesEachListIntoItsOwnSheet() throws Exception {
        MultiSheetDataWriteHandler handler = new MultiSheetDataWriteHandler();
        assertThat(handler.support(List.of(List.of(new Row("a")), List.of(new Row("b")))))
                .isTrue();
        assertThat(handler.support(List.of())).isFalse();

        MockHttpServletResponse response = new MockHttpServletResponse();
        List<List<Row>> data = List.of(List.of(new Row("a1"), new Row("a2")),
                List.of(new Row("b1")));
        handler.write(data, response, annotation("multi"));

        List<Row> rows = new ArrayList<>();
        List<String> sheetNames = readSheetNames(response.getContentAsByteArray(), rows);
        assertThat(rows).extracting(Row::getName).containsExactly("a1", "a2", "b1");
        assertThat(sheetNames).containsExactly("first", "first", "second");
    }

    @Test
    void multiSheetHandlerRejectsMismatchedSheetCount() throws Exception {
        MultiSheetDataWriteHandler handler = new MultiSheetDataWriteHandler();
        MockHttpServletResponse response = new MockHttpServletResponse();
        assertThatThrownBy(() -> handler.write(List.of(List.of(new Row("a"))), response,
                annotation("multi")))
                .satisfies(e -> {
                    assertThat(e).isInstanceOf(
                            ExcelErrorCode.EXCEL_SHEET_CONFIG_INVALID.toServiceException()
                                    .getClass());
                    assertThat(
                            ((com.lcsk42.frameworks.starter.convention.exception.AbstractException) e)
                                    .getMessageKey())
                            .isEqualTo("error.excel.sheet-config-invalid");
                });
    }
}
