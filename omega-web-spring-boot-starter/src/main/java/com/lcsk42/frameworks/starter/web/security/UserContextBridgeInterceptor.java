package com.lcsk42.frameworks.starter.web.security;

import com.lcsk42.frameworks.starter.common.util.UserContext;
import com.lcsk42.frameworks.starter.convention.model.BaseUserInfoDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.StringUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 将 Spring Security JWT 认证结果桥接到业务代码使用的 UserContext。
 */
public class UserContextBridgeInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response,
            Object handler) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            Jwt jwt = jwtAuthentication.getToken();
            Long userId = resolveUserId(jwt);
            String username = jwt.getClaimAsString("username");
            if (StringUtils.isBlank(username)) {
                username = jwt.getSubject();
            }
            String token = StringUtils.defaultString(request.getHeader(HttpHeaders.AUTHORIZATION));
            UserContext.setUser(BaseUserInfoDTO.of(userId, username, token));
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
            Object handler, Exception ex) {
        UserContext.removeUser();
    }

    private Long resolveUserId(Jwt jwt) {
        Long userId = longClaim(jwt, "uid");
        if (userId == null) {
            userId = longClaim(jwt, "id");
        }
        return userId;
    }

    private Long longClaim(Jwt jwt, String name) {
        Object value = jwt.getClaim(name);
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text && StringUtils.isNotBlank(text)) {
            try {
                return Long.valueOf(text);
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }
}
