package com.lcsk42.frameworks.starter.excel.fesod.sheet.resolver;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.RequestExcelData;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.converters.ExcelBaseEnumConverter;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.converters.ExcelBigNumberConverter;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.converters.ExcelListConverter;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.event.ListAnalysisEventListener;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.fesod.sheet.FesodSheet;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.BeanUtils;
import org.springframework.core.MethodParameter;
import org.springframework.core.ResolvableType;
import org.springframework.ui.ModelMap;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartRequest;

import java.io.InputStream;
import java.util.Collection;

public class RequestDataArgumentResolver implements HandlerMethodArgumentResolver {

    @Override
    public boolean supportsParameter(@NonNull MethodParameter parameter) {
        return parameter.hasParameterAnnotation(RequestExcelData.class);
    }

    @Override
    public @Nullable Object resolveArgument(@NonNull MethodParameter parameter,
            @Nullable ModelAndViewContainer mavContainer, @NonNull NativeWebRequest webRequest,
            @Nullable WebDataBinderFactory binderFactory) throws Exception {
        Class<?> parameterType = parameter.getParameterType();
        if (!Collection.class.isAssignableFrom(parameterType)) {
            throw new IllegalArgumentException(
                    "Excel upload request resolver error, @RequestExcelData parameter is not List/Collection "
                            + parameterType);
        }

        RequestExcelData requestExcelData =
                parameter.getParameterAnnotation(RequestExcelData.class);
        if (requestExcelData == null) {
            throw new IllegalArgumentException("@RequestExcelData annotation is missing");
        }
        Class<? extends ListAnalysisEventListener<?>> readListenerClass =
                requestExcelData.readListener();
        ListAnalysisEventListener<?> readListener = BeanUtils.instantiateClass(readListenerClass);

        HttpServletRequest request = webRequest.getNativeRequest(HttpServletRequest.class);
        if (request == null) {
            throw new IllegalStateException("HttpServletRequest is unavailable");
        }
        InputStream inputStream;
        if (request instanceof MultipartRequest) {
            MultipartFile file = ((MultipartRequest) request).getFile(requestExcelData.fileName());
            if (file == null) {
                throw new IllegalArgumentException(
                        "Excel upload file not found: " + requestExcelData.fileName());
            }
            inputStream = file.getInputStream();
        } else {
            inputStream = request.getInputStream();
        }

        // 获取目标类型
        Class<?> excelModelClass =
                ResolvableType.forMethodParameter(parameter).getGeneric(0).resolve();

        // 这里需要指定读用哪个 class 去读，然后读取第一个 sheet 文件流会自动关闭
        FesodSheet.read(inputStream, excelModelClass, readListener)
                // 自动转换大数值
                .registerConverter(new ExcelBigNumberConverter())
                // 自动转换枚举
                .registerConverter(new ExcelBaseEnumConverter())
                // 自动转换 List
                .registerConverter(new ExcelListConverter())
                .ignoreEmptyRow(requestExcelData.ignoreEmptyRow())
                .sheet()
                .headRowNumber(requestExcelData.headRowNumber())
                .doRead();

        // 校验失败的数据处理 交给 BindResult
        if (binderFactory != null && mavContainer != null) {
            WebDataBinder dataBinder =
                    binderFactory.createBinder(webRequest, readListener.listErrors(), "excel");
            ModelMap model = mavContainer.getModel();
            model.put(BindingResult.MODEL_KEY_PREFIX + "excel", dataBinder.getBindingResult());
        }

        return readListener.listData();
    }
}
