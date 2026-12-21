package com.lcsk42.frameworks.starter.log.core.wrapper;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class RepeatReadWrappersTest {

    @Test
    void requestWrapperAllowsReadingBodyMultipleTimes() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api");
        request.setContentType(MediaType.APPLICATION_JSON_VALUE);
        request.setContent("{\"name\":\"omega\"}".getBytes(StandardCharsets.UTF_8));

        RepeatReadRequestWrapper wrapper = new RepeatReadRequestWrapper(request);
        assertThat(new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8))
                .isEqualTo("{\"name\":\"omega\"}");
        assertThat(new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8))
                .isEqualTo("{\"name\":\"omega\"}");
        assertThat(wrapper.getReader().readLine()).isEqualTo("{\"name\":\"omega\"}");
        assertThat(new String(wrapper.getCachedContent().toByteArray(), StandardCharsets.UTF_8))
                .isEqualTo("{\"name\":\"omega\"}");
        assertThat(RepeatReadRequestWrapper.of(wrapper)).isSameAs(wrapper);
    }

    @Test
    void responseWrapperCachesBodyAndCopiesToOriginal() throws Exception {
        MockHttpServletResponse original = new MockHttpServletResponse();
        RepeatReadResponseWrapper wrapper = RepeatReadResponseWrapper.of(original);
        wrapper.getOutputStream().write("{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
        assertThat(wrapper.isStreamingResponse()).isFalse();
        assertThat(wrapper.getResponseContent()).isEqualTo("{\"ok\":true}");

        wrapper.copyBodyToResponse();
        assertThat(original.getContentAsByteArray())
                .isEqualTo("{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
        assertThat(RepeatReadResponseWrapper.of(wrapper)).isSameAs(wrapper);
    }

    @Test
    void responseWrapperSkipsSseStreamingResponse() throws Exception {
        MockHttpServletResponse original = new MockHttpServletResponse();
        original.setContentType(MediaType.TEXT_EVENT_STREAM_VALUE);
        RepeatReadResponseWrapper wrapper = new RepeatReadResponseWrapper(original);
        assertThat(wrapper.isStreamingResponse()).isTrue();
        assertThat(wrapper.getResponseContent()).isNull();
        wrapper.copyBodyToResponse();
        assertThat(original.getContentAsByteArray()).isEmpty();
    }
}
