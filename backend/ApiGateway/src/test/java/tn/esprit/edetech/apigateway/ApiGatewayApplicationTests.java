package tn.esprit.edetech.apigateway;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// Eureka desactive : le test ne doit ni dependre d'un serveur Eureka lance,
// ni s'inscrire sous le meme nom que la gateway en cours (sa desinscription la retirerait du registre).
@SpringBootTest(properties = "eureka.client.enabled=false")
class ApiGatewayApplicationTests {

    @Test
    void contextLoads() {
    }

}
