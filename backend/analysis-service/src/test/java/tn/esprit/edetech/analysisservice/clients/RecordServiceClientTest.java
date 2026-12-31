package tn.esprit.edetech.analysisservice.clients;

import com.sun.net.httpserver.HttpServer;
import feign.Feign;
import feign.FeignException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.openfeign.support.SpringMvcContract;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Appel authentifie vers record-service, avec un faux Keycloak et un faux record-service. */
class RecordServiceClientTest {

    private final List<String> tokenRequests = new CopyOnWriteArrayList<>();
    private final List<String> authorizations = new CopyOnWriteArrayList<>();
    private volatile int recordStatus = 200;
    private HttpServer server;
    private RecordServiceClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/realm/protocol/openid-connect/token", exchange -> {
            tokenRequests.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] body = ("{\"access_token\":\"token-" + tokenRequests.size() + "\",\"expires_in\":900}").getBytes();
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/api/recordings/5/analyzed", exchange -> {
            authorizations.add(exchange.getRequestHeaders().getFirst("Authorization"));
            exchange.sendResponseHeaders(recordStatus, -1);
            exchange.close();
        });
        server.start();
        String url = "http://" + server.getAddress().getAddress().getHostAddress() + ":" + server.getAddress().getPort();
        var tokenProvider = new KeycloakTokenProvider(url + "/realm", "analysis-service", "secret");
        var api = Feign.builder()
                .contract(new SpringMvcContract())
                .requestInterceptor(new RecordServiceApi.BearerToken().bearerTokenInterceptor(tokenProvider))
                .target(RecordServiceApi.class, url);
        client = new RecordServiceClient(api, tokenProvider);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void envoieLeTokenEtLeReutilise() {
        client.markAnalyzed(5L);
        client.markAnalyzed(5L);

        assertThat(authorizations).containsExactly("Bearer token-1", "Bearer token-1");
        assertThat(tokenRequests).singleElement().asString()
                .contains("grant_type=client_credentials", "client_id=analysis-service", "client_secret=secret");
    }

    @Test
    void demandeUnNouveauTokenApresUn401() {
        recordStatus = 401;
        assertThatThrownBy(() -> client.markAnalyzed(5L)).isInstanceOf(FeignException.Unauthorized.class);

        recordStatus = 200;
        client.markAnalyzed(5L);
        assertThat(authorizations).containsExactly("Bearer token-1", "Bearer token-2");
    }

    @Test
    void ignore409Et404MaisPas403() {
        recordStatus = 409;
        assertThatCode(() -> client.markAnalyzed(5L)).doesNotThrowAnyException();
        recordStatus = 404;
        assertThatCode(() -> client.markAnalyzed(5L)).doesNotThrowAnyException();
        recordStatus = 403;
        assertThatThrownBy(() -> client.markAnalyzed(5L)).isInstanceOf(FeignException.Forbidden.class);
    }
}
