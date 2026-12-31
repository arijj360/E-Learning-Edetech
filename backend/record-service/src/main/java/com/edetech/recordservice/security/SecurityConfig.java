package com.edetech.recordservice.security;

import com.edetech.recordservice.dto.ErrorResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.security.servlet.PathRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.SecurityFilterChain;

import java.io.IOException;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Vérifie les JWT émis par Keycloak et contrôle l'accès par rôle.
 * Le contrôle du propriétaire est fait par {@link RecordingAccess}.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final String RECORDINGS = "/api/recordings/**";

    /** Console H2 : désactivée par défaut, car elle donne accès à toute la base sans token. */
    @Bean
    @Order(1)
    @ConditionalOnProperty(name = "spring.h2.console.enabled", havingValue = "true")
    SecurityFilterChain h2ConsoleFilterChain(HttpSecurity http) throws Exception {
        return http
                .securityMatcher(PathRequest.toH2Console())
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .csrf(AbstractHttpConfigurer::disable)
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .build();
    }

    @Bean
    @Order(2)
    SecurityFilterChain apiFilterChain(HttpSecurity http, ObjectMapper mapper) throws Exception {
        var entryPoint = new BearerTokenAuthenticationEntryPoint();
        var deniedHandler = new BearerTokenAccessDeniedHandler();
        return http
                // API sans cookie ni session : le token est envoyé à chaque requête
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/v3/api-docs/**", "/v3/api-docs.yaml", "/swagger-ui/**", "/swagger-ui.html",
                                "/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/recordings/rules").authenticated()
                        .requestMatchers(HttpMethod.POST, "/api/recordings/*/analyzed").hasRole("SERVICE")
                        .requestMatchers(HttpMethod.GET, "/api/recordings/*/audio",
                                "/api/recordings/*/transcript", "/api/recordings/{id:[0-9]+}")
                                .hasAnyRole("APPRENANT", "FORMATEUR", "SERVICE")
                        .requestMatchers(HttpMethod.GET, RECORDINGS).hasAnyRole("APPRENANT", "FORMATEUR")
                        .requestMatchers(RECORDINGS).hasRole("APPRENANT")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint((request, response, ex) -> {
                            entryPoint.commence(request, response, ex);
                            writeError(mapper, response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                                    "Token absent, invalide ou expire");
                        })
                        .accessDeniedHandler((request, response, ex) -> {
                            deniedHandler.handle(request, response, ex);
                            writeError(mapper, response, HttpStatus.FORBIDDEN, "FORBIDDEN",
                                    "Votre role ne permet pas cette action");
                        }))
                .build();
    }

    private static JwtAuthenticationConverter jwtAuthenticationConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return converter;
    }

    /** Keycloak place les rôles dans {@code realm_access.roles} : APPRENANT devient ROLE_APPRENANT. */
    static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        if (jwt.getClaim("realm_access") instanceof Map<?, ?> access && access.get("roles") instanceof List<?> roles) {
            return roles.stream()
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        }
        return List.of();
    }

    private static void writeError(ObjectMapper mapper, HttpServletResponse response, HttpStatus status,
                                   String code, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), new ErrorResponse(code, message));
    }
}
