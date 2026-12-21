package com.lcsk42.frameworks.starter.excel.fesod.sheet.resolver;

import com.lcsk42.frameworks.starter.excel.fesod.sheet.annotation.RequestExcelData;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.mock.web.MockMultipartHttpServletRequest;
import org.springframework.web.context.request.ServletWebRequest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestDataArgumentResolverTest {

    static class Demo {
        public void upload(@RequestExcelData List<String> rows) {}

        public void invalid(@RequestExcelData String rows) {}

        public void missingFile(@RequestExcelData List<String> rows) {}

        public void plain(String value) {}
    }

    private final RequestDataArgumentResolver resolver = new RequestDataArgumentResolver();

    @Test
    void supportsOnlyAnnotatedParameters() throws Exception {
        MethodParameter valid = new MethodParameter(Demo.class.getDeclaredMethod("upload",
                List.class), 0);
        assertThat(resolver.supportsParameter(valid)).isTrue();

        MethodParameter invalid = new MethodParameter(Demo.class.getDeclaredMethod("plain",
                String.class), 0);
        assertThat(resolver.supportsParameter(invalid)).isFalse();
    }

    @Test
    void rejectsNonCollectionParameters() throws Exception {
        MethodParameter parameter = new MethodParameter(Demo.class.getDeclaredMethod("invalid",
                String.class), 0);
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        assertThatThrownBy(() -> resolver.resolveArgument(parameter, null,
                new ServletWebRequest(request), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not List/Collection");
    }

    @Test
    void rejectsMissingMultipartFile() throws Exception {
        MethodParameter parameter = new MethodParameter(Demo.class.getDeclaredMethod("missingFile",
                List.class), 0);
        MockMultipartHttpServletRequest request = new MockMultipartHttpServletRequest();
        assertThatThrownBy(() -> resolver.resolveArgument(parameter, null,
                new ServletWebRequest(request), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Excel upload file not found");
    }
}
