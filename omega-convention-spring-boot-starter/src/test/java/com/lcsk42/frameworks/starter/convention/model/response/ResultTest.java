package com.lcsk42.frameworks.starter.convention.model.response;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ResultTest {

    @Test
    void okResultsAreSuccessful() {
        Result<Void> empty = Result.ok();
        assertThat(empty.isSucceed()).isTrue();
        assertThat(empty.getData()).isNull();

        Result<String> ok = Result.ok("data").withRequestId("req-1");
        assertThat(ok.isSucceed()).isTrue();
        assertThat(ok.getData()).isEqualTo("data");
        assertThat(ok.getRequestId()).isEqualTo("req-1");
    }

    @Test
    void failResultsContainErrorCodeAndMessage() {
        Result<Void> fail = Result.fail("failed");
        assertThat(fail.isSucceed()).isFalse();
        assertThat(fail.getCode()).isEqualTo(BaseErrorCode.SERVICE_ERROR.getCode());
        assertThat(fail.getMessage()).isEqualTo("failed");

        Result<Void> defaultFail = Result.fail();
        assertThat(defaultFail.getCode()).isEqualTo(BaseErrorCode.SERVICE_ERROR.getCode());
        assertThat(defaultFail.getMessage()).isEqualTo(BaseErrorCode.SERVICE_ERROR.getMessage());
    }

    @Test
    void failFromExceptionUsesExceptionFields() {
        ClientException exception = new ClientException("invalid argument");
        Result<Void> result = Result.fail(exception);
        assertThat(result.isSucceed()).isFalse();
        assertThat(result.getCode()).isEqualTo(exception.getErrorCode());
        assertThat(result.getMessage()).isEqualTo("invalid argument");
    }

    @Test
    void failWithCustomDataKeepsData() {
        Map<String, String> errors = Map.of("field", "invalid");
        Result<Map<String, String>> result =
                Result.fail("CODE-1", "bad request", errors).withRequestId("req-2");
        assertThat(result.getCode()).isEqualTo("CODE-1");
        assertThat(result.getMessage()).isEqualTo("bad request");
        assertThat(result.getData()).isEqualTo(errors);
        assertThat(result.getRequestId()).isEqualTo("req-2");
    }
}
