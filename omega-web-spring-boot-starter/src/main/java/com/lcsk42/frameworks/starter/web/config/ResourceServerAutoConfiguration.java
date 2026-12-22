package com.lcsk42.frameworks.starter.web.config;

import com.lcsk42.frameworks.starter.core.security.ResourceServerProperties;
import com.lcsk42.frameworks.starter.web.security.PermissionChecker;
import com.lcsk42.frameworks.starter.web.security.UserContextBridgeInterceptor;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Servlet 应用的 Spring Security OAuth2 Resource Server 自动配置。
 */
@Slf4j
@AutoConfigureBefore(SecurityAutoConfiguration.class)
@EnableConfigurationProperties(ResourceServerProperties.class)
@ConditionalOnProperty(prefix = ResourceServerProperties.PREFIX, name = "enabled",
        havingValue = "true", matchIfMissing = true)
@EnableMethodSecurity
public class ResourceServerAutoConfiguration {

    private static final String[] DEFAULT_PUBLIC_PATHS = {
            "/",
            "/initialize/**",
            "/error",
            "/actuator/health",
            "/actuator/info",
            "/doc.html",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/webjars/**",
            "/favicon.ico"
    };

    @Bean
    @ConditionalOnMissingBean
    public JwtDecoder jwtDecoder(ResourceServerProperties properties) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.getJwkSetUri())
                .build();
        decoder.setJwtValidator(StringUtils.isBlank(properties.getIssuer())
                ? JwtValidators.createDefault()
                : JwtValidators.createDefaultWithIssuer(properties.getIssuer()));
        return decoder;
    }

    @Bean
    @ConditionalOnMissingBean
    public SecurityFilterChain resourceServerSecurityFilterChain(HttpSecurity http,
            JwtDecoder jwtDecoder, ResourceServerProperties properties) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(authorize -> {
                    authorize.requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                            .requestMatchers(DEFAULT_PUBLIC_PATHS).permitAll();
                    if (!properties.getPublicPaths().isEmpty()) {
                        authorize
                                .requestMatchers(properties.getPublicPaths().toArray(String[]::new))
                                .permitAll();
                    }
                    for (ResourceServerProperties.HttpEndpoint endpoint : properties
                            .getPublicEndpoints()) {
                        if (StringUtils.isNotBlank(endpoint.getPath())) {
                            String method = StringUtils.isBlank(endpoint.getMethod()) ? null
                                    : endpoint.getMethod().trim().toUpperCase();
                            authorize.requestMatchers(
                                    new AntPathRequestMatcher(endpoint.getPath(), method))
                                    .permitAll();
                        }
                    }
                    authorize.anyRequest().authenticated();
                })
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt -> jwt
                        .decoder(jwtDecoder)
                        .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    @Bean("permissionChecker")
    @ConditionalOnMissingBean(name = "permissionChecker")
    public PermissionChecker permissionChecker() {
        return new PermissionChecker();
    }

    @Bean
    public WebMvcConfigurer userContextBridgeWebMvcConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addInterceptors(InterceptorRegistry registry) {
                registry.addInterceptor(new UserContextBridgeInterceptor())
                        .addPathPatterns("/**");
            }
        };
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::extractAuthorities);
        return converter;
    }

    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        Object claim = jwt.getClaim("authorities");
        List<GrantedAuthority> authorities = new ArrayList<>();
        if (claim instanceof Collection<?> values) {
            values.stream()
                    .map(String::valueOf)
                    .filter(value -> !value.isBlank())
                    .distinct()
                    .forEach(value -> authorities.add(new SimpleGrantedAuthority(value)));
        } else if (claim instanceof String value && !value.isBlank()) {
            authorities.add(new SimpleGrantedAuthority(value));
        }
        return authorities;
    }

    @PostConstruct
    public void postConstruct() {
        log.debug("[Omega] - Auto Configuration 'Resource Server' completed initialization.");
    }
}
