package com.edetech.recordservice;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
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
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "access_token Keycloak (voir backend/keycloak/README.md)"
)
public class OpenApiConfig {
}