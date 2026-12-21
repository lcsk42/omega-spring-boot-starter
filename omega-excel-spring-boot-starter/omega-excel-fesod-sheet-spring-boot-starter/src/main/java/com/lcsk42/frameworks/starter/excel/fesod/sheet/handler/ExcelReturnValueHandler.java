package com.lcsk42.frameworks.starter.excel.fesod.sheet.handler;

import com.lcsk42.frameworks.starter.common.util.TimeStringTemplateUtil;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.ExcelResponse;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.core.MethodParameter;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodReturnValueHandler;
import org.springframework.web.method.support.ModelAndViewContainer;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;

@RequiredArgsConstructor
public class ExcelReturnValueHandler implements HandlerMethodReturnValueHandler {


    private final List<SheetDataWriteHandler> sheetDataWriteHandlerList;

    @Override
    public boolean supportsReturnType(MethodParameter returnType) {
        return returnType.hasMethodAnnotation(ExcelResponse.class);
    }

    @Override
    public void handleReturnValue(Object returnValue,
            @NonNull MethodParameter returnType,
            ModelAndViewContainer mavContainer,
            NativeWebRequest webRequest) throws Exception {
        mavContainer.setRequestHandled(true);
        HttpServletResponse response = webRequest.getNativeResponse(HttpServletResponse.class);
        if (Objects.isNull(response)) {
            return;
        }

        ExcelResponse excelResponse = returnType.getMethodAnnotation(ExcelResponse.class);

        if (Objects.isNull(excelResponse)) {
            return;
        }

        String name = excelResponse.name();
        String fileName = TimeStringTemplateUtil.format(name);
        String excelType = excelResponse.excelType().getValue();

        // 设置响应头
        response.setHeader(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename(fileName + excelType, StandardCharsets.UTF_8).build().toString());
        String contentType = switch (excelResponse.excelType()) {
            case XLSX ->
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet;charset=UTF-8";
            case XLS -> "application/vnd.ms-excel;charset=UTF-8";
            case CSV -> "text/csv;charset=UTF-8";
        };
        response.setContentType(contentType);

        sheetDataWriteHandlerList.stream()
                .filter(handler -> handler.support(returnValue))
                .findFirst()
                .ifPresent(handler -> handler.write(returnValue, response, excelResponse));
        // 标记已经处理过了，阻止后续解析逻辑
        mavContainer.setRequestHandled(true);
    }
}
