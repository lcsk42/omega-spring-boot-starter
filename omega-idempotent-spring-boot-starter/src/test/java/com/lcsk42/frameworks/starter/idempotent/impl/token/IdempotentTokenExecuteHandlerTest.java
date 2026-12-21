package com.lcsk42.frameworks.starter.idempotent.impl.token;

import com.lcsk42.frameworks.starter.cache.redisson.DistributedCache;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.core.constant.HttpHeaderConstant;
import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.model.IdempotentContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class IdempotentTokenExecuteHandlerTest {

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
        IdempotentContext.clean();
    }

    private Idempotent annotation() {
        Idempotent idempotent = mock(Idempotent.class);
        when(idempotent.messageKey()).thenReturn("idempotent.token.custom");
        return idempotent;
    }

    @Test
    void createsTokenWithExpirationAndDeletesOnUse() {
        DistributedCache cache = mock(DistributedCache.class);
        IdempotentTokenExecuteHandler handler = new IdempotentTokenExecuteHandler(cache);

        String token = handler.createToken(1000L);
        assertThat(token).startsWith("idempotent:token:");
        verify(cache).put(eq(token), eq(""), eq(Duration.ofMillis(1000)));

        handler.createToken(null);
        verify(cache, org.mockito.Mockito.times(2)).put(any(), eq(""),
                any(Duration.class));
    }

    @Test
    void deletesTokenFromHeaderAndRejectsMissingOrInvalidToken() {
        DistributedCache cache = mock(DistributedCache.class);
        IdempotentTokenExecuteHandler handler = new IdempotentTokenExecuteHandler(cache);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/order");
        request.addHeader(HttpHeaderConstant.IDEMPOTENT_TOKEN, "token-1");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        when(cache.delete("token-1")).thenReturn(true);

        handler.execute(null, annotation());
        verify(cache).delete("token-1");

        request.removeHeader(HttpHeaderConstant.IDEMPOTENT_TOKEN);
        assertThatThrownBy(() -> handler.execute(null, annotation()))
                .isInstanceOf(ClientException.class)
                .satisfies(ex -> assertThat(((ClientException) ex).getMessageKey())
                        .isEqualTo("error.idempotent.idempotent-token-null-error"));

        request.addHeader(HttpHeaderConstant.IDEMPOTENT_TOKEN, "token-2");
        when(cache.delete("token-2")).thenReturn(false);
        assertThatThrownBy(() -> handler.execute(null, annotation()))
                .isInstanceOf(ClientException.class)
                .satisfies(ex -> {
                    ClientException clientException = (ClientException) ex;
                    assertThat(clientException.getMessageKey())
                            .isEqualTo("idempotent.token.custom");
                    assertThat(clientException.getErrorCode())
                            .isEqualTo("CLIENT-IDEMPOTENT-002");
                });
    }

    @Test
    void supportsTokenFromQueryParameter() {
        DistributedCache cache = mock(DistributedCache.class);
        IdempotentTokenExecuteHandler handler = new IdempotentTokenExecuteHandler(cache);
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/order");
        request.setParameter(HttpHeaderConstant.IDEMPOTENT_TOKEN_PARAM, "query-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        when(cache.delete("query-token")).thenReturn(true);

        handler.execute(null, annotation());
        verify(cache).delete("query-token");
    }
}
