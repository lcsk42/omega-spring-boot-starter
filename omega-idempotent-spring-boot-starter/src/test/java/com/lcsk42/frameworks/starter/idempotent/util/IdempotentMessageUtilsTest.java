package com.lcsk42.frameworks.starter.idempotent.util;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.idempotent.annotation.Idempotent;
import com.lcsk42.frameworks.starter.idempotent.exception.IdempotentErrorCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class IdempotentMessageUtilsTest {

    @Test
    void annotationDefaultMessageKeyIsBlankForI18nDefault() throws Exception {
        assertThat(Idempotent.class.getMethod("messageKey").getDefaultValue()).isEqualTo("");
    }

    @Test
    void usesDefaultKeyWhenAnnotationMessageKeyIsBlank() {
        Idempotent idempotent = mock(Idempotent.class);
        when(idempotent.messageKey()).thenReturn(" ");

        ClientException exception = IdempotentMessageUtils.createException(idempotent,
                IdempotentErrorCode.IDEMPOTENT_TOKEN_DELETE_ERROR);
        assertThat(exception.getMessageKey()).isEqualTo(IdempotentMessageUtils.DEFAULT_MESSAGE_KEY);
        assertThat(exception.getErrorCode())
                .isEqualTo(IdempotentErrorCode.IDEMPOTENT_TOKEN_DELETE_ERROR.getCode());
    }

    @Test
    void usesExplicitMessageKey() {
        Idempotent keyed = mock(Idempotent.class);
        when(keyed.messageKey()).thenReturn("error.idempotent.idempotent-token-null-error");
        ClientException keyedException =
                IdempotentMessageUtils.createException(keyed, BaseErrorCode.CLIENT_ERROR);
        assertThat(keyedException.getMessageKey())
                .isEqualTo("error.idempotent.idempotent-token-null-error");
        assertThat(keyedException.getErrorCode()).isEqualTo(BaseErrorCode.CLIENT_ERROR.getCode());
    }
}
