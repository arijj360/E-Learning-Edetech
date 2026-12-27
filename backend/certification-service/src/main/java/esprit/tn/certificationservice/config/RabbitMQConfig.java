package esprit.tn.certificationservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String SIMULATION_QUEUE = "simulationFinishedQueue";
    public static final String ATTESTATION_QUEUE = "attestationQueue";

    @Bean
    public Queue simulationFinishedQueue() {
        return new Queue(SIMULATION_QUEUE, true);
    }

    @Bean
    public Queue attestationQueue() {
        return new Queue(ATTESTATION_QUEUE, true);
    }
}