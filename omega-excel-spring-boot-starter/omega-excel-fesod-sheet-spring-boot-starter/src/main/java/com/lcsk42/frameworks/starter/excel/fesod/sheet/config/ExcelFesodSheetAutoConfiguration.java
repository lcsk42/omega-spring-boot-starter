package com.lcsk42.frameworks.starter.excel.fesod.sheet.config;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.handler.MultiSheetDataWriteHandler;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.handler.SheetDataWriteHandler;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.handler.SingleSheetDataWriteHandler;
import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;

import java.util.List;

@Slf4j
@AllArgsConstructor
public class ExcelFesodSheetAutoConfiguration {
    /**
     * 单 sheet 写入处理器
     */
    @Bean
    @ConditionalOnMissingBean
    public SingleSheetDataWriteHandler singleSheetDataWriteHandler() {
        return new SingleSheetDataWriteHandler();
    }

    /**
     * 多 sheet 写入处理器
     */
    @Bean
    @ConditionalOnMissingBean
    public MultiSheetDataWriteHandler multiSheetDataWriteHandler() {
        return new MultiSheetDataWriteHandler();
    }

    @Bean
    public ExcelWebConfiguration excelWebConfiguration(
            List<SheetDataWriteHandler> sheetDataWriteHandlerList,
            ObjectProvider<RequestMappingHandlerAdapter> handlerAdapterProvider) {
        return new ExcelWebConfiguration(sheetDataWriteHandlerList, handlerAdapterProvider);
    }


    @PostConstruct
    public void postConstruct() {
        log.debug("[Omega] - Auto Configuration 'Excel' completed initialization.");
    }
}
