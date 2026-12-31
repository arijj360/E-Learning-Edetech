package com.edetech.recordservice;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.OAuthFlow;
import io.swagger.v3.oas.annotations.security.OAuthFlows;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "Record Service API",
                version = "1.0.0",
                description = "Microservice de gestion des enregistrements de la plateforme E-Learning Edetech.",
                contact = @Contact(
                        name = "Equipe Edetech",
                        email = "contact@edetech.com"
                )
        ),
        security = @SecurityRequirement(name = "keycloak")
        // Pas de "servers" en dur : springdoc deduit l'URL de la requete et des en-tetes
        // X-Forwarded-* de la gateway (http://localhost:8089/record ou http://localhost:8037).
)
@SecurityScheme(
        name = "keycloak",
        type = SecuritySchemeType.OAUTH2,
        description = "Connectez-vous avec votre nom d'utilisateur et votre mot de passe. "
                + "Laissez client_id tel quel et client_secret vide.",
        flows = @OAuthFlows(password = @OAuthFlow(tokenUrl =
                "${spring.security.oauth2.resourceserver.jwt.issuer-uri}/protocol/openid-connect/token"))
)
public class OpenApiConfig {

    /** Tous les endpoints sont proteges : 401 et 403 sont documentes ici une seule fois. */
    @Bean
    OpenApiCustomizer securityResponses() {
        return openApi -> openApi.getPaths().values().forEach(path -> path.readOperations().forEach(operation ->
                operation.getResponses()
                        .addApiResponse("401", error("Token absent, invalide ou expire"))
                        .addApiResponse("403", error("Role insuffisant ou enregistrement d'un autre utilisateur"))));
    }

    private static ApiResponse error(String description) {
        var schema = new Schema<>().$ref("#/components/schemas/ErrorResponse");
        return new ApiResponse().description(description)
                .content(new Content().addMediaType("application/json", new MediaType().schema(schema)));
    }
}