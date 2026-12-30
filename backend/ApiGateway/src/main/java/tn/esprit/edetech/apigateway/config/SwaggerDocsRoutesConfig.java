package tn.esprit.edetech.apigateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.server.reactive.ServerHttpRequest;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Swagger unifie : quand la Gateway sert le /v3/api-docs d'un microservice,
 * on remplace la liste "servers" par l'adresse de la Gateway (ex. http://localhost:8089/exam-content).
 * Ainsi, "Try it out" dans http://localhost:8089/swagger-ui.html passe par la Gateway
 * au lieu d'appeler directement le port du service (bloque par le navigateur : CORS).
 */
@Configuration
public class SwaggerDocsRoutesConfig {

    /** Prefixe de route dans la Gateway -> nom du service dans Eureka. */
    private static final Map<String, String> SERVICES = new LinkedHashMap<>();

    static {
        SERVICES.put("analysis", "ANALYSIS-SERVICE");
        SERVICES.put("certification", "CERTIFICATION-SERVICE");
        SERVICES.put("exam-content", "EXAM-CONTENT-SERVICE");
        SERVICES.put("feedback", "FEEDBACK-SERVICE");
        SERVICES.put("record", "RECORD-SERVICE");
        SERVICES.put("simulation", "SIMULATION-SERVICE");
        SERVICES.put("user-progress", "USER-PROGRESS-SERVICE");
    }

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final boolean keycloakEnabled;

    public SwaggerDocsRoutesConfig(Environment environment) {
        this.keycloakEnabled = environment.acceptsProfiles(Profiles.of("keycloak"));
    }

    @Bean
    public RouteLocator swaggerDocsRoutes(RouteLocatorBuilder builder) {
        RouteLocatorBuilder.Builder routes = builder.routes();
        SERVICES.forEach((prefix, serviceId) -> routes.route(prefix + "-api-docs", r -> r
                .order(-1) // prioritaire sur la route generique /prefix/**
                .path("/" + prefix + "/v3/api-docs")
                .filters(f -> f.stripPrefix(1)
                        .modifyResponseBody(String.class, String.class,
                                (exchange, body) -> Mono.justOrEmpty(
                                        rewriteServers(body, exchange.getRequest(), prefix))))
                .uri("lb://" + serviceId)));
        return routes.build();
    }

    private String rewriteServers(String body, ServerHttpRequest request, String prefix) {
        if (body == null) {
            return null;
        }
        try {
            ObjectMapper mapper = objectMapper;
            if (!(mapper.readTree(body) instanceof ObjectNode doc)) {
                return body;
            }
            URI uri = request.getURI();
            String gatewayUrl = uri.getScheme() + "://" + uri.getAuthority() + "/" + prefix;
            ArrayNode servers = mapper.createArrayNode();
            servers.addObject().put("url", gatewayUrl).put("description", "Via l'API Gateway");
            doc.set("servers", servers);
            if (keycloakEnabled) { // bouton "Authorize" pour coller le token Keycloak
                doc.withObject("/components/securitySchemes/bearerAuth")
                        .put("type", "http").put("scheme", "bearer").put("bearerFormat", "JWT");
                doc.putArray("security").addObject().putArray("bearerAuth");
            }
            return mapper.writeValueAsString(doc);
        } catch (Exception e) {
            return body; // reponse non JSON : on la laisse telle quelle
        }
    }
}
