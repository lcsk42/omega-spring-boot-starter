package com.lcsk42.frameworks.starter.common.util;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;

class ExpressionUtilsTest {

    static class Target {
        public String greet(String name, int count) {
            return name + count;
        }
    }

    @Test
    void evaluatesSpelExpressionWithMethodArguments() throws Exception {
        Method method = Target.class.getMethod("greet", String.class, int.class);
        Object result = ExpressionUtils.eval("#name + '-' + #count", new Target(), method,
                "world", 3);
        assertThat(result).isEqualTo("world-3");
    }

    @Test
    void returnsNullForBlankOrInvalidExpression() throws Exception {
        Method method = Target.class.getMethod("greet", String.class, int.class);
        Target target = new Target();
        assertThat(ExpressionUtils.eval(null, target, method, "world", 3)).isNull();
        assertThat(ExpressionUtils.eval(" ", target, method, "world", 3)).isNull();
        assertThat(ExpressionUtils.eval("#missing", target, method, "world", 3)).isNull();
        assertThat(ExpressionUtils.eval("!!!", target, method, "world", 3)).isNull();
    }
}
