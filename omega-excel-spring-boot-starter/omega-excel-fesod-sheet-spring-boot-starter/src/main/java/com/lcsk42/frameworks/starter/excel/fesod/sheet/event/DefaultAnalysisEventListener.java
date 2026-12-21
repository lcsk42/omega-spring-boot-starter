package com.lcsk42.frameworks.starter.excel.fesod.sheet.event;

import com.google.common.collect.Lists;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.ExcelLine;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.validation.Validators;
import com.lcsk42.frameworks.starter.excel.fesod.sheet.vo.ExcelImportErrorMessage;
import jakarta.validation.ConstraintViolation;
import lombok.extern.slf4j.Slf4j;
import org.apache.fesod.sheet.context.AnalysisContext;
import org.springframework.util.ReflectionUtils;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
public class DefaultAnalysisEventListener extends ListAnalysisEventListener<Object> {

    private final List<Object> dataList = Lists.newArrayList();

    private final List<ExcelImportErrorMessage> errorMessageList = Lists.newArrayList();

    private Long lineNumber = 1L;

    @Override
    public List<Object> listData() {
        return dataList;
    }

    @Override
    public List<ExcelImportErrorMessage> listErrors() {
        return errorMessageList;
    }

    @Override
    public void invoke(Object data, AnalysisContext context) {
        lineNumber++;


        Set<ConstraintViolation<Object>> violations = Validators.validate(data);
        if (!violations.isEmpty()) {
            Set<String> messageSet = violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .collect(Collectors.toSet());
            errorMessageList.add(new ExcelImportErrorMessage(lineNumber, messageSet));
        } else {

            // 获取所有的字段
            ReflectionUtils.doWithFields(data.getClass(), field -> {
                // 如果字段上有 @ExcelLine 注解，并且类型为 Long，则设置行号
                if (field.isAnnotationPresent(ExcelLine.class) && field.getType() == Long.class) {
                    // 设置字段可访问
                    ReflectionUtils.makeAccessible(field);
                    // 设置字段值
                    field.set(data, lineNumber);
                }
            });
        }
        dataList.add(data);

    }

    @Override
    public void doAfterAllAnalysed(AnalysisContext context) {
        if (log.isDebugEnabled()) {
            log.debug("[Omega] - Excel, Excel read analysed.");
        }
    }
}
