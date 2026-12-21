package com.lcsk42.frameworks.starter.excel.fesod.sheet.validation;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.ValidationException;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.validator.messageinterpolation.ParameterMessageInterpolator;

import java.util.Set;

/**
 * 校验工具
 */
@NoArgsConstructor(access = AccessLevel.PRIVATE)
public final class Validators {

    private static final Validator VALIDATOR;

    static {
        // 使用 ParameterMessageInterpolator，避免依赖可选的 jakarta.el 实现
        ValidatorFactory factory = Validation.byDefaultProvider()
                .configure()
                .messageInterpolator(new ParameterMessageInterpolator())
                .buildValidatorFactory();
        VALIDATOR = factory.getValidator();
    }

    /**
     * Validates all constraints on {@code object}.
     * 
     * @param object object to validate
     * @param <T> the type of the object to validate
     * @return constraint violations or an empty set if none
     * @throws IllegalArgumentException if object is {@code null} or if {@code null} is
     *         passed to the varargs groups
     * @throws ValidationException if a non recoverable error happens during the
     *         validation process
     */
    public static <T> Set<ConstraintViolation<T>> validate(T object) {
        return VALIDATOR.validate(object);
    }

}
