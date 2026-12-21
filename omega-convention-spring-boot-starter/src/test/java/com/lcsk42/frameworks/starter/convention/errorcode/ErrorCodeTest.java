package com.lcsk42.frameworks.starter.convention.errorcode;

import com.lcsk42.frameworks.starter.convention.enums.ErrorSourceEnum;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.convention.exception.RemoteException;
import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.convention.model.ErrorNumber;
import com.lcsk42.frameworks.starter.convention.model.query.PageQuery;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ErrorCodeTest {

    @Test
    void errorCodeFormatContainsSourceDomainAndNumber() {
        assertThat(BaseErrorCode.CLIENT_ERROR.getCode()).isEqualTo("CLIENT-COMMON-001");
        assertThat(BaseErrorCode.SERVICE_ERROR.getCode()).isEqualTo("SERVICE-COMMON-001");
        assertThat(BaseErrorCode.REMOTE_ERROR.getCode()).isEqualTo("REMOTE-COMMON-001");
        assertThat(BaseErrorCode.CLIENT_ERROR.getErrorSourceEnum())
                .isEqualTo(ErrorSourceEnum.CLIENT);
    }

    @Test
    void toExceptionCreatesMatchingExceptionType() {
        assertThat(BaseErrorCode.CLIENT_ERROR.toException()).isInstanceOf(ClientException.class);
        assertThat(BaseErrorCode.SERVICE_ERROR.toException()).isInstanceOf(ServiceException.class);
        assertThat(BaseErrorCode.REMOTE_ERROR.toException()).isInstanceOf(RemoteException.class);

        ClientException exception = BaseErrorCode.CLIENT_ERROR.toClientException();
        assertThat(exception.getErrorCode()).isEqualTo("CLIENT-COMMON-001");
        assertThat(exception.getErrorMessage()).isEqualTo(BaseErrorCode.CLIENT_ERROR.getMessage());
        assertThat(exception.getErrorSourceEnum()).isEqualTo(ErrorSourceEnum.CLIENT);
    }

    @Test
    void errorNumberValidatesRangeAndFormatsThreeDigits() {
        assertThat(ErrorNumber.of(5).toString()).isEqualTo("005");
        assertThat(ErrorNumber.of(0).value()).isZero();
        assertThat(ErrorNumber.of(999).toString()).isEqualTo("999");
        assertThatThrownBy(() -> ErrorNumber.of(1000)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ErrorNumber.of(-1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pageQueryHasDefaultPagination() {
        PageQuery query = new PageQuery();
        assertThat(query.getCurrent()).isEqualTo(1L);
        assertThat(query.getSize()).isEqualTo(10L);
    }
}
