package com.lcsk42.frameworks.starter.security.xss.filter;

import com.lcsk42.frameworks.starter.security.xss.configuration.XssProperties;
import com.lcsk42.frameworks.starter.security.xss.enums.XssMode;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XssServletRequestWrapperTest {

    @Test
    void shouldNotConsumeMultipartRequestBody() throws Exception {
        byte[] multipartBody = ("------boundary\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"a.txt\"\r\n"
                + "Content-Type: text/plain\r\n\r\n"
                + "hello\r\n------boundary--\r\n")
                .getBytes(StandardCharsets.UTF_8);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/file/upload");
        request.setContentType("multipart/form-data; boundary=----boundary");
        request.setContent(multipartBody);

        XssServletRequestWrapper wrapper =
                new XssServletRequestWrapper(request, new XssProperties());

        assertArrayEquals(multipartBody, wrapper.getInputStream().readAllBytes());
    }

    @Test
    void shouldSanitizeJsonRequestBody() throws Exception {
        XssProperties properties = new XssProperties();
        properties.setMode(XssMode.ESCAPE);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/demo");
        request.setContentType("application/json;charset=UTF-8");
        request.setContent("{\"name\":\"<script>alert(1)</script>\"}"
                .getBytes(StandardCharsets.UTF_8));

        XssServletRequestWrapper wrapper = new XssServletRequestWrapper(request, properties);
        String sanitized = new String(wrapper.getInputStream().readAllBytes(),
                StandardCharsets.UTF_8);

        assertFalse(sanitized.contains("<script>"));
        assertTrue(sanitized.contains("&lt;script&gt;"));
    }
}
