package com.lcsk42.frameworks.starter.gateway.config;

import com.lcsk42.frameworks.starter.core.security.ResourceServerProperties;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.security.reactive.ReactiveSecurityAutoConfiguration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Mono;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 响应式网关的 Spring Security OAuth2 Resource Server 自动配置。
 */
@Slf4j
@Configuration
@EnableWebFluxSecurity
@AutoConfigureBefore(ReactiveSecurityAutoConfiguration.class)
@EnableConfigurationProperties(ResourceServerProperties.class)
@ConditionalOnProperty(prefix = ResourceServerProperties.PREFIX, name = "enabled",
        havingValue = "true", matchIfMissing = true)
public class GatewayResourceServerAutoConfiguration {

    private static final String[] DEFAULT_PUBLIC_PATHS = {
            "/",
            "/doc.html",
            "/favicon.ico",
            "/swagger-ui.html",
            "/swagger-ui/**",
            "/v3/api-docs/**",
            "/webjars/**",
            "/*/doc/**",
            "/*/v2/api-docs/**",
            "/*/v3/api-docs/**",
            "/*/webjars/**",
            "/*/swagger-resources/**",
            "/*/swagger-ui.html",
            "/actuator/health",
            "/actuator/info",
            "/.well-known/appspecific/**"
    };

    @Bean
    @ConditionalOnMissingBean
    public ReactiveJwtDecoder reactiveJwtDecoder(ResourceServerProperties properties) {
        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder
                .withJwkSetUri(properties.getJwkSetUri())
                .build();
        decoder.setJwtValidator(StringUtils.isBlank(properties.getIssuer())
                ? JwtValidators.createDefault()
                : JwtValidators.createDefaultWithIssuer(properties.getIssuer()));
        return decoder;
    }

    @Bean
    @ConditionalOnMissingBean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http,
            ReactiveJwtDecoder reactiveJwtDecoder, ResourceServerProperties properties) {
        http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)
                .authorizeExchange(exchanges -> {
                    exchanges.pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                            .pathMatchers(DEFAULT_PUBLIC_PATHS).permitAll();
                    if (!properties.getPublicPaths().isEmpty()) {
                        exchanges.pathMatchers(properties.getPublicPaths().toArray(String[]::new))
                                .permitAll();
                    }
                    for (ResourceServerProperties.HttpEndpoint endpoint : properties
                            .getPublicEndpoints()) {
                        if (StringUtils.isBlank(endpoint.getPath())) {
                            continue;
                        }
                        if (StringUtils.isBlank(endpoint.getMethod())) {
                            exchanges.pathMatchers(endpoint.getPath()).permitAll();
                        } else {
                            exchanges.pathMatchers(
                                    HttpMethod.valueOf(endpoint.getMethod().trim().toUpperCase()),
                                    endpoint.getPath()).permitAll();
                        }
                    }
                    exchanges.anyExchange().authenticated();
                })
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt
                        .jwtDecoder(reactiveJwtDecoder)
                        .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    private Converter<Jwt, Mono<AbstractAuthenticationToken>> jwtAuthenticationConverter() {
        return jwt -> {
            Collection<GrantedAuthority> authorities = extractAuthorities(jwt);
            return Mono.just(new JwtAuthenticationToken(jwt, authorities, jwt.getSubject()));
        };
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
        log.debug(
                "[Omega] - Auto Configuration 'Gateway Resource Server' completed initialization.");
    }
}
