package com.lcsk42.frameworks.starter.web;

import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.convention.exception.RemoteException;
import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.core.constant.HttpHeaderConstant;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsClientExceptionToBadRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaderConstant.REQUEST_ID, "req-client");

        ResponseEntity<Result<Void>> response =
                handler.abstractException(request, new ClientException("bad input"));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getMessage()).isEqualTo("bad input");
        assertThat(response.getBody().getRequestId()).isEqualTo("req-client");
    }

    @Test
    void mapsServiceAndRemoteExceptionsToMatchingStatus() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ServiceException serviceException = new ServiceException("server error");
        ResponseEntity<Result<Void>> serviceResponse =
                handler.abstractException(request, serviceException);
        assertThat(serviceResponse.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);

        ResponseEntity<Result<Void>> remoteResponse =
                handler.abstractException(request, new RemoteException("remote error"));
        assertThat(remoteResponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void handlesExceptionWithCauseAndDefaultThrowable() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/demo");
        ClientException withCause = new ClientException("wrapped",
                new IllegalStateException("cause"),
                com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode.CLIENT_ERROR);
        ResponseEntity<Result<Void>> response = handler.abstractException(request, withCause);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getRequestId()).isNotBlank();

        Result<Void> defaultResult = handler.defaultErrorHandler(request,
                new IllegalStateException("unexpected"));
        assertThat(defaultResult.getMessage()).isEqualTo("unexpected");
        assertThat(defaultResult.getRequestId()).isNotBlank();
    }
}
