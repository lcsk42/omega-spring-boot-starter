package com.lcsk42.frameworks.starter.web;

import com.lcsk42.frameworks.starter.convention.errorcode.BaseErrorCode;
import com.lcsk42.frameworks.starter.convention.exception.ClientException;
import com.lcsk42.frameworks.starter.convention.exception.RemoteException;
import com.lcsk42.frameworks.starter.convention.exception.ServiceException;
import com.lcsk42.frameworks.starter.convention.model.I18nMessage;
import com.lcsk42.frameworks.starter.convention.model.response.Result;
import com.lcsk42.frameworks.starter.core.constant.HttpHeaderConstant;
import com.lcsk42.frameworks.starter.i18n.core.I18nMessageResolver;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsClientExceptionToBadRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaderConstant.REQUEST_ID, "req-client");

        ResponseEntity<Result<Void>> response = handler.abstractException(request,
                new ClientException(BaseErrorCode.CLIENT_ERROR));

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getCode()).isEqualTo(BaseErrorCode.CLIENT_ERROR.getCode());
        assertThat(response.getBody().getMessage())
                .isEqualTo(BaseErrorCode.CLIENT_ERROR.getMessageKey());
        assertThat(response.getBody().getRequestId()).isEqualTo("req-client");
    }

    @Test
    void mapsServiceAndRemoteExceptionsToMatchingStatus() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        ServiceException serviceException = new ServiceException(BaseErrorCode.SERVICE_ERROR);
        ResponseEntity<Result<Void>> serviceResponse =
                handler.abstractException(request, serviceException);
        assertThat(serviceResponse.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);

        ResponseEntity<Result<Void>> remoteResponse =
                handler.abstractException(request, new RemoteException(BaseErrorCode.REMOTE_ERROR));
        assertThat(remoteResponse.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void handlesExceptionWithCustomMessageKeyAndDefaultThrowable() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/demo");
        ClientException withKey = new ClientException(I18nMessage.of("test.key"),
                new IllegalStateException("cause"), BaseErrorCode.CLIENT_ERROR);
        ResponseEntity<Result<Void>> response = handler.abstractException(request, withKey);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(response.getBody().getMessage()).isEqualTo("test.key");
        assertThat(response.getBody().getRequestId()).isNotBlank();

        Result<Void> defaultResult = handler.defaultErrorHandler(request,
                new IllegalStateException("unexpected"));
        assertThat(defaultResult.getCode()).isEqualTo(BaseErrorCode.SERVICE_ERROR.getCode());
        assertThat(defaultResult.getMessage())
                .isEqualTo(I18nMessageResolver.DEFAULT_INTERNAL_ERROR_KEY);
        assertThat(defaultResult.getRequestId()).isNotBlank();
    }

    @Test
    void mapsAccessDeniedAndAuthenticationExceptionsToMatchingStatus() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaderConstant.REQUEST_ID, "req-auth");

        Result<Void> denied = handler.accessDeniedExceptionHandler(request,
                new AccessDeniedException("denied"));
        assertThat(denied.getCode()).isEqualTo(BaseErrorCode.CLIENT_ERROR.getCode());
        assertThat(denied.getMessage()).isEqualTo("error.common.access-denied");
        assertThat(denied.getRequestId()).isEqualTo("req-auth");

        Result<Void> unauthorized = handler.authenticationExceptionHandler(request,
                new BadCredentialsException("bad"));
        assertThat(unauthorized.getCode()).isEqualTo(BaseErrorCode.CLIENT_ERROR.getCode());
        assertThat(unauthorized.getMessage()).isEqualTo("error.common.unauthorized");
        assertThat(unauthorized.getRequestId()).isEqualTo("req-auth");
    }
}
