package com.lcsk42.frameworks.starter.web.security;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;


import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PermissionCheckerTest {

    private final PermissionChecker checker = new PermissionChecker();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private void authenticate(String... authorities) {
        SecurityContextHolder.getContext().setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated("tester", null,
                        java.util.Arrays.stream(authorities)
                                .map(SimpleGrantedAuthority::new)
                                .toList()));
    }

    @Test
    void shouldDenyWhenNotAuthenticated() {
        assertFalse(checker.has("admin:user:create"));
        assertFalse(checker.hasAny("admin:user:create", "admin:user:update"));
    }

    @Test
    void shouldAllowWhenPermissionPresent() {
        authenticate("admin:user:list", "admin:user:create");
        assertTrue(checker.has("admin:user:create"));
        assertTrue(checker.hasAny("admin:user:delete", "admin:user:list"));
        assertFalse(checker.has("admin:user:delete"));
    }

    @Test
    void superAdminShouldBypassAllPermissions() {
        authenticate("ROLE_SUPER_ADMIN");
        assertTrue(checker.has("admin:user:delete"));
        assertTrue(checker.hasAny("admin:any:missing"));
    }

    @Test
    void blankRequiredPermissionShouldNotMatch() {
        authenticate("admin:user:create");
        assertFalse(checker.has(" "));
        assertFalse(checker.hasAny());
        assertFalse(checker.hasAny((String[]) null));
    }
}
