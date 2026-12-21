package com.lcsk42.frameworks.starter.convention.exception;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.errorcode.FileErrorCode;
import com.lcsk42.frameworks.starter.convention.model.I18nMessage;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AbstractExceptionTest {

    @Test
    void usesErrorCodeMessageKeyWhenConstructedFromErrorCode() {
        ServiceException exception = new ServiceException(BaseErrorCode.SERVICE_ERROR);
        assertThat(exception.getErrorCode()).isEqualTo(BaseErrorCode.SERVICE_ERROR.getCode());
        assertThat(exception.getErrorSourceEnum())
                .isEqualTo(BaseErrorCode.SERVICE_ERROR.getErrorSourceEnum());
        assertThat(exception.getMessageKey())
                .isEqualTo(BaseErrorCode.SERVICE_ERROR.getMessageKey());
        assertThat(exception.getMessageArgs()).isEmpty();
        assertThat(exception.getMessage()).contains(BaseErrorCode.SERVICE_ERROR.getCode(),
                BaseErrorCode.SERVICE_ERROR.getMessageKey());
    }

    @Test
    void recordsMessageKeyAndArgsForLocalizedExceptions() {
        Throwable cause = new IllegalStateException("cause");
        ServiceException exception = ServiceException.of("error.file.upload-failed-detail",
                new Object[] {"demo.txt"}, cause, FileErrorCode.FILE_UPLOAD_FAILED);
        assertThat(exception.getErrorCode()).isEqualTo(FileErrorCode.FILE_UPLOAD_FAILED.getCode());
        assertThat(exception.getMessageKey()).isEqualTo("error.file.upload-failed-detail");
        assertThat(exception.getMessageArgs()).containsExactly("demo.txt");
        assertThat(exception.getCause()).isSameAs(cause);
    }

    @Test
    void createsLocalizedExceptionFromErrorCodeAndI18nMessage() {
        ServiceException argumentException = ServiceException.of(FileErrorCode.FILE_NOT_FOUND,
                "a.txt");
        assertThat(argumentException.getMessageKey())
                .isEqualTo(FileErrorCode.FILE_NOT_FOUND.getMessageKey());
        assertThat(argumentException.getMessageArgs()).containsExactly("a.txt");

        ClientException clientException = ClientException.of(I18nMessage.of("test.key", 1, 2),
                BaseErrorCode.CLIENT_ERROR);
        assertThat(clientException.getMessageKey()).isEqualTo("test.key");
        assertThat(clientException.getMessageArgs()).containsExactly(1, 2);

        RemoteException remoteException = RemoteException.of("test.remote", new Object[0],
                BaseErrorCode.REMOTE_ERROR);
        assertThat(remoteException.getMessageKey()).isEqualTo("test.remote");

        assertThatThrownBy(() -> I18nMessage.of(" ", "arg"))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
