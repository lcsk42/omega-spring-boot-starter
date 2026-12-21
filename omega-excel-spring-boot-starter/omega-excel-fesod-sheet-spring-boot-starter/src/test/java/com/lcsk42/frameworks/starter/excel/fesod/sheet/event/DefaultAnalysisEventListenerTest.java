package com.lcsk42.frameworks.starter.excel.fesod.sheet.event;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.ExcelLine;
import jakarta.validation.constraints.NotBlank;
import org.apache.fesod.sheet.context.AnalysisContext;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class DefaultAnalysisEventListenerTest {

    static class Row {
        @NotBlank
        public String name;
        @ExcelLine
        public Long line;

        Row(String name) {
            this.name = name;
        }
    }

    @Test
    void collectsDataAndValidationErrorsWithLineNumbers() {
        DefaultAnalysisEventListener listener = new DefaultAnalysisEventListener();
        AnalysisContext context = mock(AnalysisContext.class);

        Row invalid = new Row("");
        listener.invoke(invalid, context);
        assertThat(listener.listErrors()).hasSize(1);
        assertThat(listener.listErrors().getFirst().getLineNumber()).isEqualTo(2L);
        assertThat(listener.listErrors().getFirst().getErrors()).isNotEmpty();

        Row valid = new Row("alice");
        listener.invoke(valid, context);
        listener.doAfterAllAnalysed(context);

        assertThat(listener.listErrors()).hasSize(1);
        assertThat(valid.line).isEqualTo(3L);
        assertThat(listener.listData()).containsExactly(invalid, valid);
    }
}
