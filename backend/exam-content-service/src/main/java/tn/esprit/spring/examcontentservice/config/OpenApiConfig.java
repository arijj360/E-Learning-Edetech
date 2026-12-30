package tn.esprit.spring.examcontentservice.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI examContentServiceOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Exam Content Service API")
                        .version("1.0.0")
                        .description("Microservice de gestion du contenu des examens "
                                + "de la plateforme E-Learning Edetech : sujets d'examen oral "
                                + "(avec tirage aléatoire), grilles d'évaluation, critères "
                                + "et descripteurs.")
                        .contact(new Contact()
                                .name("Équipe Edetech")
                                .email("contact@edetech.tn"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0")))
                // Bouton "Authorize" : y coller le token Keycloak
                .components(new Components().addSecuritySchemes("bearerAuth", new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList("bearerAuth"))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:8082")
                                .description("Acces direct au service"),
                        new Server()
                                .url("http://localhost:8089/exam-content")
                                .description("Via l'API Gateway")));
    }
}