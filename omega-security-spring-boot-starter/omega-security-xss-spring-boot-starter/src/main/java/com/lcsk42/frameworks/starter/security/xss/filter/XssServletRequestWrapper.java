package com.lcsk42.frameworks.starter.security.xss.filter;

import com.lcsk42.frameworks.starter.security.xss.configuration.XssProperties;
import com.lcsk42.frameworks.starter.security.xss.enums.XssMode;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import org.apache.commons.io.IOUtils;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 针对 XssServletRequest 进行过滤的包装类
 */
public class XssServletRequestWrapper extends HttpServletRequestWrapper {

    private final XssProperties xssProperties;

    private final Charset charset;

    private String body = StringUtils.EMPTY;

    /**
     * 是否已读取并缓存了需要 XSS 过滤的请求体；未缓存时输入流保持原始请求的输入流，
     * 避免破坏 multipart/form-data、二进制等非文本请求体。
     */
    private final boolean bodyCaptured;

    private static final String HTML_MARK = "(<[^<]*?>)|(<[\\s]*?/[^<]*?>)|(<[^<]*?/[\\s]*?>)";

    public XssServletRequestWrapper(HttpServletRequest request, XssProperties xssProperties)
            throws IOException {
        super(request);
        this.xssProperties = xssProperties;
        String charsetName = StringUtils.defaultIfBlank(request.getCharacterEncoding(),
                StandardCharsets.UTF_8.name());
        this.charset = Charset.forName(charsetName);

        if (isTextContentType(request.getContentType())
                && StringUtils.equalsAnyIgnoreCase(
                        request.getMethod().toUpperCase(Locale.ROOT),
                        HttpMethod.GET.name(),
                        HttpMethod.POST.name(),
                        HttpMethod.PATCH.name(),
                        HttpMethod.PUT.name())) {
            body = IOUtils.toString(request.getInputStream(), this.charset);
            if (StringUtils.isNotBlank(body)) {
                body = this.handleTag(body);
            }
            this.bodyCaptured = true;
        } else {
            this.bodyCaptured = false;
        }
    }

    private static boolean isTextContentType(String contentType) {
        if (StringUtils.isBlank(contentType)) {
            return true;
        }
        String lowerContentType = contentType.toLowerCase(Locale.ROOT);
        return lowerContentType.startsWith(MediaType.APPLICATION_JSON_VALUE)
                || lowerContentType.contains("+json")
                || lowerContentType.startsWith(MediaType.APPLICATION_XML_VALUE)
                || lowerContentType.contains("+xml")
                || lowerContentType.startsWith("text/");
    }

    @Override
    public BufferedReader getReader() throws IOException {
        if (!bodyCaptured) {
            return super.getReader();
        }
        return IOUtils.toBufferedReader(new StringReader(body));
    }

    @Override
    public ServletInputStream getInputStream() throws IOException {
        if (!bodyCaptured) {
            return super.getInputStream();
        }
        return getServletInputStream(body, charset);
    }

    @Override
    public String getQueryString() {
        return this.handleTag(super.getQueryString());
    }

    @Override
    public String getParameter(String name) {
        return this.handleTag(super.getParameter(name));
    }

    @Override
    public String[] getParameterValues(String name) {
        String[] values = super.getParameterValues(name);
        if (ArrayUtils.isEmpty(values)) {
            return values;
        }
        int length = values.length;
        String[] resultValues = new String[length];
        for (int i = 0; i < length; i++) {
            resultValues[i] = this.handleTag(values[i]);
        }
        return resultValues;
    }

    /**
     * 对文本内容进行 XSS 处理
     *
     * @param content 文本内容
     * @return 返回处理过后内容
     */
    private String handleTag(String content) {
        if (StringUtils.isBlank(content)) {
            return content;
        }
        XssMode mode = xssProperties.getMode();
        // 转义
        if (XssMode.ESCAPE.equals(mode)) {

            List<String> htmlTags = new ArrayList<>();
            Matcher matcher = Pattern.compile(HTML_MARK).matcher(content);
            while (matcher.find()) {
                htmlTags.add(matcher.group());
            }
            if (htmlTags.isEmpty()) {
                return content;
            }
            for (String tag : htmlTags) {
                String escapedTag = StringEscapeUtils.escapeHtml4(tag);
                escapedTag = StringUtils.replace(escapedTag, "\\", "");
                content = StringUtils.replace(content, tag, escapedTag);
            }
            return content;
        }
        // 清理
        return content.replaceAll(HTML_MARK, StringUtils.EMPTY);
    }

    static ServletInputStream getServletInputStream(String body) {
        return getServletInputStream(body, StandardCharsets.UTF_8);
    }

    static ServletInputStream getServletInputStream(String body, Charset charset) {
        final ByteArrayInputStream byteArrayInputStream =
                new ByteArrayInputStream(body.getBytes(charset));
        return new ServletInputStream() {
            @Override
            public int read() {
                return byteArrayInputStream.read();
            }

            @Override
            public boolean isFinished() {
                return byteArrayInputStream.available() == 0;
            }

            @Override
            public boolean isReady() {
                return true;
            }

            @Override
            public void setReadListener(ReadListener readListener) {
                // 设置监听器
            }
        };
    }

}
