package tn.esprit.edetech.analysisservice.clients;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;

import java.time.Instant;

/** Token du compte de service analysis-service (client credentials), garde jusqu'a son expiration. */
@Component
public class KeycloakTokenProvider {

    /** Marge pour ne pas envoyer un token qui expire pendant l'appel. */
    private static final long MARGIN_SECONDS = 30;

    private final RestClient restClient;
    private final String clientId;
    private final String clientSecret;

    private String token;
    private Instant renewAt = Instant.MIN;

    public KeycloakTokenProvider(@Value("${keycloak.issuer-uri}") String issuerUri,
                                 @Value("${keycloak.client-id}") String clientId,
                                 @Value("${keycloak.client-secret}") String clientSecret) {
        this.restClient = RestClient.create(issuerUri);
        this.clientId = clientId;
        this.clientSecret = clientSecret;
    }

    public synchronized String getToken() {
        if (Instant.now().isAfter(renewAt)) {
            var form = new LinkedMultiValueMap<String, String>();
            form.add("grant_type", "client_credentials");
            form.add("client_id", clientId);
            form.add("client_secret", clientSecret);
            TokenResponse response = restClient.post()
                    .uri("/protocol/openid-connect/token")
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(form)
                    .retrieve()
                    .body(TokenResponse.class);
            if (response == null || response.accessToken() == null) {
                throw new IllegalStateException("Keycloak n'a pas renvoye de token");
            }
            token = response.accessToken();
            renewAt = Instant.now().plusSeconds(response.expiresIn() - MARGIN_SECONDS);
        }
        return token;
    }

    /** Oublie le token, par exemple si record-service l'a refuse (cles Keycloak changees). */
    public synchronized void invalidate() {
        renewAt = Instant.MIN;
    }

    record TokenResponse(@JsonProperty("access_token") String accessToken,
                         @JsonProperty("expires_in") long expiresIn) {
    }
}
