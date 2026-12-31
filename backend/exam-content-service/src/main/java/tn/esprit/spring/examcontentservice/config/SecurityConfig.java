package tn.esprit.spring.examcontentservice.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/**
 * Profil "keycloak" actif : un token JWT Keycloak est exige et les roles sont verifies.
 * Sinon : tout reste ouvert, comme avant.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    @Profile("keycloak")
    public SecurityFilterChain keycloakFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Sans cela, une erreur 400 ou 500 serait transformee en 401
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/actuator/health", "/actuator/prometheus").permitAll()
                        // Sujets, grilles, criteres et descripteurs
                        // Preserve human access. Only the Analysis service can read as a machine here.
                        .requestMatchers(HttpMethod.GET, "/api/grids/{level:[BC][12]}",
                                "/api/topics/{id:[0-9]+}")
                        .access((supplier, context) -> {
                            var principal = supplier.get();
                            var authorities = principal.getAuthorities();
                            boolean human = authorities.stream().anyMatch(a ->
                                    List.of("ROLE_APPRENANT", "ROLE_FORMATEUR", "ROLE_ETABLISSEMENT")
                                            .contains(a.getAuthority()));
                            boolean analysis = principal.getPrincipal() instanceof Jwt token
                                    && "analysis-service".equals(token.getClaimAsString("azp"))
                                    && authorities.stream().anyMatch(a -> "ROLE_SERVICE".equals(a.getAuthority()));
                            return new org.springframework.security.authorization.AuthorizationDecision(
                                    human || analysis);
                        })
                        .requestMatchers(HttpMethod.GET, "/api/**")
                        .hasAnyRole("APPRENANT", "FORMATEUR", "ETABLISSEMENT")
                        .requestMatchers("/api/**").hasRole("FORMATEUR")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(keycloakConverter())))
                .build();
    }

    @Bean
    @Profile("!keycloak")
    public SecurityFilterChain openFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .headers(AbstractHttpConfigurer::disable) // sinon la console H2 (frames) est bloquee
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll())
                .build();
    }

    private static JwtAuthenticationConverter keycloakConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(SecurityConfig::realmRoles);
        return converter;
    }

    /** Keycloak place les roles du realm dans realm_access.roles : FORMATEUR devient ROLE_FORMATEUR. */
    private static Collection<GrantedAuthority> realmRoles(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaimAsMap("realm_access");
        if (realmAccess == null || !(realmAccess.get("roles") instanceof Collection<?> roles)) {
            return List.of();
        }
        return roles.stream()
                .<GrantedAuthority>map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }
}
