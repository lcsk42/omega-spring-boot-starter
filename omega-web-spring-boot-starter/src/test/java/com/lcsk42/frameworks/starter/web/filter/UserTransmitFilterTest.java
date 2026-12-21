package com.lcsk42.frameworks.starter.web.filter;

import com.lcsk42.frameworks.starter.common.util.UserContext;
import com.lcsk42.frameworks.starter.convention.model.BaseUserInfoDTO;
import com.lcsk42.frameworks.starter.web.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserTransmitFilterTest {

    @AfterEach
    void tearDown() {
        UserContext.removeUser();
    }

    @Test
    void bindsUserContextDuringRequestAndClearsAfterwards() throws Exception {
        TokenService tokenService = mock(TokenService.class);
        BaseUserInfoDTO user = BaseUserInfoDTO.of(5L, "tester", "Bearer token");
        when(tokenService.handlerToken("Bearer token")).thenReturn(user);
        UserTransmitFilter filter = new UserTransmitFilter(tokenService);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<Long> userId = new AtomicReference<>();
        AtomicReference<String> username = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> {
            userId.set(UserContext.getUserId());
            username.set(UserContext.getUser().getUsername());
        });

        verify(tokenService).handlerToken("Bearer token");
        assertThat(userId).hasValue(5L);
        assertThat(username).hasValue("tester");
        assertThat(UserContext.getUser()).isNull();
    }

    @Test
    void skipsTokenParsingWhenAuthorizationHeaderIsAbsent() throws Exception {
        TokenService tokenService = mock(TokenService.class);
        UserTransmitFilter filter = new UserTransmitFilter(tokenService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<BaseUserInfoDTO> user = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> user.set(UserContext.getUser()));

        assertThat(user).hasValue(null);
        verify(tokenService, org.mockito.Mockito.never()).handlerToken(
                org.mockito.ArgumentMatchers.anyString());
    }
}
