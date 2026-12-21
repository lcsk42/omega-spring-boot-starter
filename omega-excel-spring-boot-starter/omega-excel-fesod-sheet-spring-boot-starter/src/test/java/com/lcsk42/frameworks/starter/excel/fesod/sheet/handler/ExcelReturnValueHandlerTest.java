package com.lcsk42.frameworks.starter.excel.fesod.sheet.handler;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.ExcelResponse;
import org.apache.fesod.sheet.support.ExcelTypeEnum;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelReturnValueHandlerTest {

    static class Demo {
        @ExcelResponse(name = "report", excelType = ExcelTypeEnum.CSV)
        public List<String> csv() {
            return List.of("a");
        }
    }

    static class RecordingHandler implements SheetDataWriteHandler {
        AtomicBoolean written = new AtomicBoolean(false);

        @Override
        public boolean support(Object o) {
            return true;
        }

        @Override
        public void write(Object o, jakarta.servlet.http.HttpServletResponse response,
                ExcelResponse excelResponse) {
            written.set(true);
        }
    }

    @Test
    void writesCorrectContentTypeAndFilenameForConfiguredType() throws Exception {
        RecordingHandler recordingHandler = new RecordingHandler();
        ExcelReturnValueHandler handler =
                new ExcelReturnValueHandler(List.of(recordingHandler));
        MethodParameter parameter = new MethodParameter(Demo.class.getDeclaredMethod("csv"), -1);
        assertThat(handler.supportsReturnType(parameter)).isTrue();
        assertThat(handler.supportsReturnType(
                new MethodParameter(ExcelReturnValueHandlerTest.class
                        .getDeclaredMethod("notExcel"), -1)))
                .isFalse();

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        ModelAndViewContainer container = new ModelAndViewContainer();
        handler.handleReturnValue(List.of("a"), parameter, container,
                new ServletWebRequest(request, response));

        assertThat(recordingHandler.written).isTrue();
        assertThat(response.getContentType()).startsWith("text/csv");
        assertThat(response.getHeader("Content-Disposition")).contains("report").contains(".csv");
        assertThat(container.isRequestHandled()).isTrue();
    }

    public void notExcel() {}
}
