package com.lcsk42.frameworks.starter.apidoc.util;

import com.lcsk42.frameworks.starter.convention.enums.BaseEnum;
import org.junit.jupiter.api.Test;
import org.springdoc.core.models.GroupedOpenApi;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ApiDocUtilTest {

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

    enum Code implements BaseEnum<Long> {
        A(10L, "A");

        private final Long value;
        private final String description;

        Code(Long value, String description) {
            this.value = value;
            this.description = description;
        }

        @Override
        public Long getValue() {
            return value;
        }

        @Override
        public String getDescription() {
            return description;
        }
    }

    @RestController
    static class DemoController {
    }

    static class DemoChildController extends DemoController {
    }

    static class PlainController {
    }

    @Test
    void buildsGroupedOpenApi() {
        GroupedOpenApi api = ApiDocUtil.buildGroupedOpenApi("group", "display",
                new String[] {"/api/**"});
        assertThat(api.getGroup()).isEqualTo("group");
        assertThat(api.getDisplayName()).isEqualTo("display");
        assertThat(api.getPathsToMatch()).containsExactly("/api/**");
    }

    @Test
    void resolvesEnumValueTypeAndFormat() {
        assertThat(ApiDocUtil.getEnumValueTypeAsString(Status.class)).isEqualTo("integer");
        assertThat(ApiDocUtil.getEnumValueTypeAsString(Code.class)).isEqualTo("long");
        assertThat(ApiDocUtil.getEnumValueTypeAsString(PlainController.class)).isEqualTo("string");
        assertThat(ApiDocUtil.resolveFormat("integer")).isEqualTo("int32");
        assertThat(ApiDocUtil.resolveFormat("long")).isEqualTo("int64");
        assertThat(ApiDocUtil.resolveFormat("number")).isEqualTo("double");
        assertThat(ApiDocUtil.resolveFormat("string")).isEqualTo("string");
    }

    @Test
    void detectsRestControllerAnnotationsAndEnumDescriptions() {
        assertThat(ApiDocUtil.hasRestControllerAnnotation(DemoController.class)).isTrue();
        assertThat(ApiDocUtil.hasRestControllerAnnotation(DemoChildController.class)).isTrue();
        assertThat(ApiDocUtil.hasRestControllerAnnotation(PlainController.class)).isFalse();

        Map<Object, String> descMap = ApiDocUtil.getDescMap(Status.class);
        assertThat(descMap).containsEntry(0, "关闭").containsEntry(1, "开启");
    }
}
