package tn.esprit.edetech.analysisservice.clients;

import feign.RequestInterceptor;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpHeaders;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

/** API de record-service, trouve par son nom dans Eureka. */
@FeignClient(name = "RECORD-SERVICE", configuration = RecordServiceApi.BearerToken.class)
public interface RecordServiceApi {

    @PostMapping("/api/recordings/{id}/analyzed")
    void markAnalyzed(@PathVariable("id") Long id);

    /** Ajoute le token du compte de service. Pas de @Configuration : reserve a ce client. */
    class BearerToken {
        @Bean
        RequestInterceptor bearerTokenInterceptor(KeycloakTokenProvider tokenProvider) {
            return request -> request.header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenProvider.getToken());
        }
    }
}
