package com.lcsk42.frameworks.starter.apidoc.handler;

import com.fasterxml.jackson.databind.type.TypeFactory;
import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import io.swagger.v3.core.converter.AnnotatedType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;

import java.lang.reflect.Method;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BaseEnumParameterHandlerTest {

    enum Status implements BaseEnum<Integer> {
        OFF(0, "关闭"),
        ON(1, "开启");

        private final Integer value;
        private final String description;

        Status(Integer value, String description) {
            this.value = value;
            this.description = description;
        }

        @Override
        public Integer getValue() {
            return value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    static class Demo {
        public void method(Status status, List<Status> statuses, String plain) {}
    }

    @Test
    void customizesMethodParameterSchemaAndDescription() throws Exception {
        Method method = Demo.class.getDeclaredMethod("method", Status.class, List.class,
                String.class);
        BaseEnumParameterHandler handler = new BaseEnumParameterHandler();

        Parameter parameter = new Parameter().description("状态");
        Parameter customized = handler.customize(parameter, new MethodParameter(method, 0));

        assertThat(customized.getSchema().getEnum().stream().map(Object.class::cast).toList())
                .containsExactly("0", "1");
        assertThat(customized.getSchema().getType()).isEqualTo("integer");
        assertThat(customized.getSchema().getFormat()).isEqualTo("int32");
        assertThat(customized.getDescription()).contains("状态", "color:red", "关闭", "开启");

        Parameter plain = new Parameter().description("普通参数");
        assertThat(handler.customize(plain, new MethodParameter(method, 2))).isSameAs(plain);
    }

    @Test
    void customizesPropertySchemaForSimpleAndCollectionTypes() {
        BaseEnumParameterHandler handler = new BaseEnumParameterHandler();

        Schema<?> simpleSchema = new Schema<>().description("desc");
        Schema<?> customized = handler.customize(simpleSchema,
                new AnnotatedType(TypeFactory.defaultInstance().constructType(Status.class)));
        assertThat(customized.getEnum().stream().map(Object.class::cast).toList())
                .containsExactly("0", "1");
        assertThat(customized.getType()).isEqualTo("integer");
        assertThat(customized.getDescription()).contains("desc", "color:red");

        Schema<?> collectionSchema = new Schema<>();
        Schema<?> customizedCollection = handler.customize(collectionSchema,
                new AnnotatedType(TypeFactory.defaultInstance()
                        .constructCollectionType(List.class, Status.class)));
        assertThat(customizedCollection.getEnum().stream().map(Object.class::cast).toList())
                .containsExactly("0", "1");
    }
}
