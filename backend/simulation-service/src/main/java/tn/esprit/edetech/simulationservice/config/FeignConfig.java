package tn.esprit.edetech.simulationservice.config;

import feign.Logger;
import feign.RequestInterceptor;
import feign.codec.ErrorDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

/** Volontairement sans @Configuration : ne s'applique qu'au client qui la reference. */
public class FeignConfig {

    @Bean
    public Logger.Level feignLoggerLevel() {
        return Logger.Level.FULL;
    }

    /** Transmet a exam-content-service le token recu par simulation-service (rien si pas de token). */
    @Bean
    public RequestInterceptor authorizationInterceptor() {
        return template -> {
            if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes) {
                String token = attributes.getRequest().getHeader(HttpHeaders.AUTHORIZATION);
                if (token != null) {
                    template.header(HttpHeaders.AUTHORIZATION, token);
                }
            }
        };
    }

    @Bean
    public ErrorDecoder errorDecoder() {
        return (methodKey, response) -> switch (response.status()) {
            case 404 -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "Aucun sujet ou aucune grille pour ce niveau et cette langue");
            // Le load balancer repond 503 quand Eureka ne connait plus aucune instance
            case 503 -> new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "exam-content-service est indisponible");
            default -> new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "exam-content-service a repondu avec le statut " + response.status());
        };
    }
}
