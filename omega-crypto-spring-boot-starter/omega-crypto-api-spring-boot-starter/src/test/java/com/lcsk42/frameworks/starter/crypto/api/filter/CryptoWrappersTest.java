package com.lcsk42.frameworks.starter.crypto.api.filter;

import com.lcsk42.frameworks.starter.crypto.core.util.CryptoUtil;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class CryptoWrappersTest {

    @Test
    void requestBodyDecryptWrapperDecryptsBodyWithHeaderKey() throws Exception {
        Pair<String, String> pair = CryptoUtil.generateRsaKeyPair();
        String aesKey = CryptoUtil.generateAesKey(32);
        String aesKeyEncryptedByRsa = CryptoUtil.encryptRsa(
                CryptoUtil.encodeBase64(aesKey), pair.getLeft());
        String encryptedBody = CryptoUtil.encryptAes("{\"name\":\"omega\"}", aesKey);

        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api");
        request.addHeader("X-Api-Crypto", aesKeyEncryptedByRsa);
        request.setContent(encryptedBody.getBytes(StandardCharsets.UTF_8));

        RequestBodyDecryptWrapper wrapper =
                new RequestBodyDecryptWrapper(request, pair.getRight(), "X-Api-Crypto");

        assertThat(wrapper.getContentLength())
                .isEqualTo("{\"name\":\"omega\"}".getBytes(StandardCharsets.UTF_8).length);
        assertThat(wrapper.getContentLengthLong()).isEqualTo(wrapper.getContentLength());
        assertThat(new String(wrapper.getInputStream().readAllBytes(), StandardCharsets.UTF_8))
                .isEqualTo("{\"name\":\"omega\"}");
        assertThat(wrapper.getReader().readLine()).isEqualTo("{\"name\":\"omega\"}");
        assertThat(wrapper.getInputStream().isReady()).isTrue();
    }

    @Test
    void responseBodyEncryptWrapperEncryptsContentAndExposesKeyHeader() throws Exception {
        Pair<String, String> pair = CryptoUtil.generateRsaKeyPair();
        MockHttpServletResponse original = new MockHttpServletResponse();
        ResponseBodyEncryptWrapper wrapper = new ResponseBodyEncryptWrapper(original);
        wrapper.getWriter().write("{\"ok\":true}");
        wrapper.flushBuffer();
        assertThat(wrapper.getContent()).isEqualTo("{\"ok\":true}");
        assertThat(wrapper.getResponseData()).isNotEmpty();

        String encrypted = wrapper.getEncryptContent(original, pair.getLeft(), "X-Api-Crypto");
        assertThat(encrypted).isNotBlank().isNotEqualTo("{\"ok\":true}");

        String headerKey = original.getHeader("X-Api-Crypto");
        assertThat(headerKey).isNotBlank();
        String aesKey = CryptoUtil.decodeBase64(CryptoUtil.decryptRsa(headerKey, pair.getRight()));
        assertThat(CryptoUtil.decryptAes(encrypted, aesKey)).isEqualTo("{\"ok\":true}");
        assertThat(original.getHeader("Access-Control-Allow-Origin")).isEqualTo("*");
    }
}
