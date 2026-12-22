package com.lcsk42.frameworks.starter.web.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;
import java.util.stream.Collectors;

/**
 * 基于当前登录用户 {@link Authentication} 的权限校验器，供
 * {@code @PreAuthorize("@permissionChecker.has('...')")} 使用。
 */
public class PermissionChecker {

    public static final String SUPER_ADMIN_ROLE = "ROLE_SUPER_ADMIN";

    /**
     * 是否具备指定权限；超级管理员默认拥有全部权限。
     */
    public boolean has(String permission) {
        return hasAny(permission);
    }

    /**
     * 是否具备任意一个指定权限；超级管理员默认拥有全部权限。
     */
    public boolean hasAny(String... permissions) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || permissions == null || permissions.length == 0) {
            return false;
        }
        Set<String> authorities = authentication.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        if (authorities.contains(SUPER_ADMIN_ROLE)) {
            return true;
        }
        for (String permission : permissions) {
            if (permission != null && !permission.isBlank() && authorities.contains(permission)) {
                return true;
            }
        }
        return false;
    }
}
