package com.lcsk42.frameworks.starter.core.security;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Spring Security OAuth2 Resource Server 配置。
 */
@Getter
@Setter
@NoArgsConstructor
@ConfigurationProperties(prefix = ResourceServerProperties.PREFIX)
public class ResourceServerProperties {

    public static final String PREFIX = "framework.security.resource-server";

    /**
     * 是否启用资源服务器自动配置。
     */
    private boolean enabled = true;

    /**
     * OAuth2 授权服务器的 JWK Set 地址。
     */
    private String jwkSetUri = "http://localhost:8080/oauth2/jwks";

    /**
     * OAuth2 Token 的签发者（issuer）。
     */
    private String issuer = "http://localhost:8080";

    /**
     * 额外放行的路径（不区分 HTTP 方法）。
     */
    private List<String> publicPaths = new ArrayList<>();

    /**
     * 额外放行的端点（可按 HTTP 方法区分）。
     */
    private List<HttpEndpoint> publicEndpoints = new ArrayList<>();

    @Getter
    @Setter
    @NoArgsConstructor
    public static class HttpEndpoint {

        /**
         * HTTP 方法，为空表示不限制。
         */
        private String method;

        /**
         * 路径匹配规则，如 /info、/info/** 等。
         */
        private String path;
    }
}
