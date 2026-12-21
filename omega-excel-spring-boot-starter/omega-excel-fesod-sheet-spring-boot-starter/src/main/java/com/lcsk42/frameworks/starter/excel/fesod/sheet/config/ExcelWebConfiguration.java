package com.lcsk42.frameworks.starter.excel.fesod.sheet.config;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.handler.ExcelReturnValueHandler;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.handler.SheetDataWriteHandler;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.resolver.RequestDataArgumentResolver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.HandlerMethodReturnValueHandler;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter;
import org.springframework.web.servlet.mvc.method.annotation.RequestResponseBodyMethodProcessor;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Slf4j
@RequiredArgsConstructor
public class ExcelWebConfiguration implements WebMvcConfigurer, SmartInitializingSingleton {

    private final List<SheetDataWriteHandler> sheetDataWriteHandlerList;

    /**
     * 使用 ObjectProvider 延迟获取，避免与 WebMvcAutoConfiguration 形成循环依赖
     */
    private final ObjectProvider<RequestMappingHandlerAdapter> handlerAdapterProvider;

    @Override
    public void addArgumentResolvers(List<HandlerMethodArgumentResolver> resolvers) {
        resolvers.add(new RequestDataArgumentResolver());
    }

    @Override
    public void addReturnValueHandlers(List<HandlerMethodReturnValueHandler> handlers) {
        handlers.addFirst(new ExcelReturnValueHandler(sheetDataWriteHandlerList));
    }

    @Override
    public void afterSingletonsInstantiated() {
        RequestMappingHandlerAdapter handlerAdapter = handlerAdapterProvider.getObject();
        List<HandlerMethodReturnValueHandler> handlers = new ArrayList<>(
                Objects.requireNonNull(handlerAdapter.getReturnValueHandlers()));

        // 移除 addReturnValueHandlers 已添加的实例，避免重复
        handlers.removeIf(ExcelReturnValueHandler.class::isInstance);

        // 插入到 RequestResponseBodyMethodProcessor 之前，确保优先于 @ResponseBody 生效
        int insertIndex = 0;
        for (int i = 0; i < handlers.size(); i++) {
            if (handlers.get(i) instanceof RequestResponseBodyMethodProcessor) {
                insertIndex = i;
                break;
            }
        }
        handlers.add(insertIndex, new ExcelReturnValueHandler(sheetDataWriteHandlerList));

        handlerAdapter.setReturnValueHandlers(handlers);
        log.debug("[Omega] - Auto Configuration 'Excel' completed initialization.");
    }
}
