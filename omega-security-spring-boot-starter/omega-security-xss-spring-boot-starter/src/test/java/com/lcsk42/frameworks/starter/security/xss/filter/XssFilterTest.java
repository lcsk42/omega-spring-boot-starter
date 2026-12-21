package com.lcsk42.frameworks.starter.security.xss.filter;

import com.lcsk42.frameworks.starter.security.xss.configuration.XssProperties;
import com.lcsk42.frameworks.starter.security.xss.enums.XssMode;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class XssFilterTest {

    private ServletRequest runFilter(XssProperties properties, MockHttpServletRequest request)
            throws Exception {
        XssFilter filter = new XssFilter(properties);
        AtomicReference<ServletRequest> captured = new AtomicReference<>();
        FilterChain chain = (req, res) -> captured.set(req);
        filter.doFilter(request, new MockHttpServletResponse(), chain);
        return captured.get();
    }

    @Test
    void wrapsRequestsByDefault() throws Exception {
        XssProperties properties = new XssProperties();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/items");
        request.setContentType("application/json");
        request.setContent("<b>hello</b>".getBytes());
        ServletRequest result = runFilter(properties, request);
        assertThat(result).isInstanceOf(XssServletRequestWrapper.class);
        assertThat(new String(result.getInputStream().readAllBytes())).isEqualTo("hello");
    }

    private MockHttpServletRequest request(String method, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest(method, uri);
        request.setServletPath(uri);
        return request;
    }

    @Test
    void respectsExcludeAndIncludePatterns() throws Exception {
        XssProperties properties = new XssProperties();
        properties.setExcludePatterns(List.of("/public/**"));
        MockHttpServletRequest excluded = request("GET", "/public/info");
        assertThat(runFilter(properties, excluded)).isSameAs(excluded);

        properties.setExcludePatterns(List.of());
        properties.setIncludePatterns(List.of("/api/**"));
        MockHttpServletRequest notIncluded = request("GET", "/other");
        assertThat(runFilter(properties, notIncluded)).isSameAs(notIncluded);

        MockHttpServletRequest included = request("GET", "/api/items");
        assertThat(runFilter(properties, included)).isInstanceOf(XssServletRequestWrapper.class);
    }

    @Test
    void passesThroughWhenDisabled() throws Exception {
        XssProperties properties = new XssProperties();
        properties.setEnabled(false);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/items");
        assertThat(runFilter(properties, request)).isSameAs(request);
    }

    @Test
    void wrapperCleansOrEscapesTagsInBodyBodyQueryAndParameters() throws Exception {
        XssProperties cleanProperties = new XssProperties();
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/items");
        request.setContentType("application/json");
        request.setContent("<script>alert(1)</script>hello".getBytes());
        request.setQueryString("<b>q</b>");
        request.addParameter("name", "<b>v</b>");
        XssServletRequestWrapper clean = new XssServletRequestWrapper(request, cleanProperties);
        assertThat(new String(clean.getInputStream().readAllBytes())).isEqualTo("alert(1)hello");
        assertThat(clean.getQueryString()).isEqualTo("q");
        assertThat(clean.getParameter("name")).isEqualTo("v");
        assertThat(clean.getParameterValues("name")).containsExactly("v");
        assertThat(clean.getReader().readLine()).isEqualTo("alert(1)hello");
        assertThat(clean.getInputStream().isReady()).isTrue();

        XssProperties escapeProperties = new XssProperties();
        escapeProperties.setMode(XssMode.ESCAPE);
        MockHttpServletRequest escapeRequest = new MockHttpServletRequest("POST", "/api/items");
        escapeRequest.setContentType("text/plain");
        escapeRequest.setContent("<b>hello</b>".getBytes());
        XssServletRequestWrapper escaped =
                new XssServletRequestWrapper(escapeRequest, escapeProperties);
        assertThat(new String(escaped.getInputStream().readAllBytes()))
                .contains("&lt;b&gt;").contains("hello").contains("&lt;/b&gt;");
    }
}
