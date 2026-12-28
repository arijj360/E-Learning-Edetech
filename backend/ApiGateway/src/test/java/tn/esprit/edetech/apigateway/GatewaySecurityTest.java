package tn.esprit.edetech.apigateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;

/** Aucun service n'est lance : 503 signifie que la gateway a laisse passer la requete. */
@SpringBootTest(properties = "eureka.client.enabled=false")
@AutoConfigureWebTestClient
class GatewaySecurityTest {

    private static final String RULES = "/record/api/recordings/rules";

    @Autowired WebTestClient client;
    @MockitoBean ReactiveJwtDecoder jwtDecoder;

    /** Le token de test est le nom du role ; "faux" est refuse. */
    @BeforeEach
    void setUp() {
        given(jwtDecoder.decode(anyString())).willAnswer(call -> {
            String token = call.getArgument(0);
            if (token.equals("faux")) return Mono.error(new BadJwtException("signature invalide"));
            return Mono.just(Jwt.withTokenValue(token).header("alg", "RS256").subject("uuid")
                    .claim("realm_access", Map.of("roles", List.of("offline_access", token))).build());
        });
    }

    @ParameterizedTest
    @ValueSource(strings = {RULES, "/analysis/api/analyses/hello", "/certification/api/hello",
            "/exam-content/api/hello", "/feedback/x", "/simulation/x", "/user-progress/x",
            "/record/h2-console", "/record/actuator/metrics", "/fallback/simulation"})
    void sansToken401(String path) {
        client.get().uri(path).exchange()
                .expectStatus().isUnauthorized()
                .expectHeader().valueMatches(HttpHeaders.WWW_AUTHENTICATE, "Bearer.*")
                .expectBody().jsonPath("$.error").isEqualTo("UNAUTHORIZED");
    }

    @Test
    void tokenInvalide401() {
        get(RULES, "faux").expectStatus().isUnauthorized();
    }

    @ParameterizedTest
    @ValueSource(strings = {"APPRENANT", "FORMATEUR", "ETABLISSEMENT"})
    void rolesDeLaPlateformeAcceptes(String role) {
        get(RULES, role).expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @ParameterizedTest
    @ValueSource(strings = {"SERVICE", "INCONNU"})
    void autresRoles403(String role) {
        get(RULES, role).expectStatus().isForbidden()
                .expectBody().jsonPath("$.error").isEqualTo("FORBIDDEN");
    }

    @Test
    void circuitBreakerToujoursActif() {
        get("/simulation/x", "APPRENANT").expectStatus().isOk()
                .expectBody().jsonPath("$.degraded").isEqualTo(true);
    }

    @ParameterizedTest
    @ValueSource(strings = {"/record/v3/api-docs", "/analysis/v3/api-docs", "/record/actuator/health"})
    void docEtHealthDesServicesPublics(String path) {
        client.get().uri(path).exchange().expectStatus().isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
    }

    @Test
    void swaggerDeLaGatewayPublic() {
        client.get().uri("/swagger-ui.html").exchange().expectStatus().is3xxRedirection();
        client.get().uri("/v3/api-docs/swagger-config").exchange().expectStatus().isOk();
    }

    private WebTestClient.ResponseSpec get(String path, String token) {
        return client.get().uri(path).headers(headers -> headers.setBearerAuth(token)).exchange();
    }
}
