package com.lcsk42.frameworks.starter.excel.fesod.sheet.exception;

import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

class ExcelErrorCodeI18nTest {

    @Test
    void resolvesExcelErrorMessagesByLocale() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("i18n/omega/excel/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);

        for (ExcelErrorCode code : ExcelErrorCode.values()) {
            assertThat(code.getMessageKey()).startsWith("error.excel.");
            assertThat(source.getMessage(code.getMessageKey(), null, Locale.US)).isNotBlank();
            assertThat(source.getMessage(code.getMessageKey(), null, Locale.SIMPLIFIED_CHINESE))
                    .isNotBlank();
        }
        assertThat(source.getMessage("error.excel.export-failed", null,
                Locale.SIMPLIFIED_CHINESE)).isEqualTo("导出 Excel 出现错误");
        assertThat(source.getMessage("error.excel.export-failed", null, Locale.US))
                .isEqualTo("Failed to export Excel");
    }
}
