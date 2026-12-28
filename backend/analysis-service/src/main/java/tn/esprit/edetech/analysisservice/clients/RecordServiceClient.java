package tn.esprit.edetech.analysisservice.clients;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/** Appels vers record-service, authentifies par le compte de service Keycloak (role SERVICE). */
@Component
@Slf4j
public class RecordServiceClient {

    private final RestClient restClient;
    private final KeycloakTokenProvider tokenProvider;

    public RecordServiceClient(KeycloakTokenProvider tokenProvider,
                               @Value("${record-service.url}") String baseUrl) {
        this.restClient = RestClient.create(baseUrl);
        this.tokenProvider = tokenProvider;
    }

    /**
     * Passe l'enregistrement en ANALYZED.
     * 409 (deja ANALYZED, message recu deux fois) et 404 (enregistrement supprime)
     * ne sont pas des erreurs a retenter. Toute autre erreur est relancee.
     */
    public void markAnalyzed(Long recordingId) {
        try {
            restClient.post()
                    .uri("/api/recordings/{id}/analyzed", recordingId)
                    .headers(headers -> headers.setBearerAuth(tokenProvider.getToken()))
                    .retrieve()
                    .toBodilessEntity();
            log.info("record-service notifie : enregistrement {} ANALYZED", recordingId);
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT || e.getStatusCode() == HttpStatus.NOT_FOUND) {
                log.warn("record-service a repondu {} pour l'enregistrement {} : ignore",
                        e.getStatusCode().value(), recordingId);
                return;
            }
            if (e.getStatusCode() == HttpStatus.UNAUTHORIZED) {
                tokenProvider.invalidate(); // nouveau token au prochain essai
            }
            throw e;
        }
    }
}
