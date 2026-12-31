package tn.esprit.edetech.analysisservice.clients;

import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/** Appels vers record-service, authentifies par le compte de service Keycloak (role SERVICE). */
@Component
@RequiredArgsConstructor
@Slf4j
public class RecordServiceClient {

    private final RecordServiceApi recordServiceApi;
    private final KeycloakTokenProvider tokenProvider;

    /**
     * Passe l'enregistrement en ANALYZED.
     * 409 (deja ANALYZED, message recu deux fois) et 404 (enregistrement supprime)
     * ne sont pas des erreurs a retenter. Toute autre erreur est relancee.
     */
    public void markAnalyzed(Long recordingId) {
        try {
            recordServiceApi.markAnalyzed(recordingId);
            log.info("record-service notifie : enregistrement {} ANALYZED", recordingId);
        } catch (FeignException.Conflict | FeignException.NotFound e) {
            log.warn("record-service a repondu {} pour l'enregistrement {} : ignore", e.status(), recordingId);
        } catch (FeignException.Unauthorized e) {
            tokenProvider.invalidate(); // nouveau token au prochain essai
            throw e;
        }
    }
}
