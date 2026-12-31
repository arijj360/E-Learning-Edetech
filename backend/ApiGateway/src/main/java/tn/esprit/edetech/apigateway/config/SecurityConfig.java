package tn.esprit.edetech.apigateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Verifie les JWT Keycloak (signature, expiration, issuer) et exige un role de la plateforme.
 * Le token est transmis aux services, qui gardent leurs propres regles (proprietaire, lecture seule...).
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /** Documentation et health, sur la gateway et sur chaque service (/record/v3/api-docs...). */
    private static final String[] PUBLIC_PATHS = {
            "/swagger-ui.html", "/swagger-ui/**", "/webjars/**", "/v3/api-docs/**",
            "/*/swagger-ui.html", "/*/swagger-ui/**", "/*/v3/api-docs/**",
            // prometheus : metriques de la gateway seulement ; a fermer si elle est exposee sur Internet
            "/actuator/health/**", "/actuator/info", "/actuator/prometheus",
            "/*/actuator/health/**", "/*/actuator/info"
    };

    /** Pas de role SERVICE : les appels entre services ne passent pas par la gateway. */
    private static final String[] USER_ROLES = {"APPRENANT", "FORMATEUR", "ETABLISSEMENT"};

    @Bean
    SecurityWebFilterChain securityFilterChain(ServerHttpSecurity http) {
        return http
                // API sans cookie ni session : le token est envoye a chaque requete
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .securityContextRepository(NoOpServerSecurityContextRepository.getInstance())
                .authorizeExchange(auth -> auth
                        .pathMatchers(PUBLIC_PATHS).permitAll()
                        .anyExchange().hasAnyRole(USER_ROLES))
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                        .authenticationEntryPoint((exchange, ex) -> writeError(exchange.getResponse(),
                                HttpStatus.UNAUTHORIZED,
                                ex instanceof OAuth2AuthenticationException ? "Bearer error=\"invalid_token\"" : "Bearer",
                                "UNAUTHORIZED", "Token absent, invalide ou expire"))
                        .accessDeniedHandler((exchange, ex) -> writeError(exchange.getResponse(),
                                HttpStatus.FORBIDDEN, "Bearer error=\"insufficient_scope\"",
                                "FORBIDDEN", "Votre role ne permet pas cette action")))
                .build();
    }

    private static ReactiveJwtAuthenticationConverterAdapter jwtAuthenticationConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    /** Keycloak place les roles dans realm_access.roles : APPRENANT devient ROLE_APPRENANT. */
    private static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        if (jwt.getClaim("realm_access") instanceof Map<?, ?> access && access.get("roles") instanceof List<?> roles) {
            return roles.stream()
                    .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList();
        }
        return List.of();
    }

    /** Meme format d'erreur que record-service. */
    private static Mono<Void> writeError(ServerHttpResponse response, HttpStatus status, String challenge,
                                         String code, String message) {
        return Mono.defer(() -> {
            response.setStatusCode(status);
            response.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, challenge);
            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
            String json = "{\"error\":\"" + code + "\",\"message\":\"" + message + "\"}";
            DataBuffer body = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
            return response.writeWith(Mono.just(body));
        });
    }
}
