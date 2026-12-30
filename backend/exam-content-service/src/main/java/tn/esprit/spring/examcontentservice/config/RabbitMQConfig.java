package tn.esprit.spring.examcontentservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String QUEUE_NAME = "examContentQueue";

    @Bean
    public Queue examContentQueue() {
        return new Queue(QUEUE_NAME, true);
    }
}
