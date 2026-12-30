package tn.esprit.edetech.feedbackservice.clients;

import feign.RequestInterceptor;
import feign.Response;
import feign.Retryer;
import feign.codec.ErrorDecoder;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import tn.esprit.edetech.feedbackservice.exceptions.ResourceNotFoundException;
import tn.esprit.edetech.feedbackservice.exceptions.ServiceUnavailableException;

/**
 * Configuration OpenFeign conforme au Chapitre 6 :
 * Retryer, ErrorDecoder et propagation du jeton Authorization Bearer.
 */
@Configuration
public class FeignConfig {

    @Bean
    public Retryer feignRetryer() {
        return new Retryer.Default(100L, 1000L, 3);
    }

    @Bean
    public ErrorDecoder feignErrorDecoder() {
        ErrorDecoder defaultDecoder = new ErrorDecoder.Default();
        return (String methodKey, Response response) -> {
            if (response.status() == 404) {
                return new ResourceNotFoundException(
                        "Utilisateur introuvable dans user-progress-service (" + methodKey + ")");
            }
            if (response.status() >= 500 || response.status() == 503) {
                return new ServiceUnavailableException(
                        "Service user-progress-service indisponible (HTTP " + response.status() + ")");
            }
            return defaultDecoder.decode(methodKey, response);
        };
    }

    @Bean
    public RequestInterceptor authTokenPropagationInterceptor() {
        return requestTemplate -> {
            ServletRequestAttributes attributes =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) {
                return;
            }
            HttpServletRequest request = attributes.getRequest();
            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authHeader != null && !authHeader.isBlank()) {
                requestTemplate.header(HttpHeaders.AUTHORIZATION, authHeader);
            }
        };
    }
}
