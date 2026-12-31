package tn.esprit.edetech.simulationservice.Config;


import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Exchange commun de la plateforme et format JSON des evenements publies. */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "edetech.events";
    public static final String SIMULATION_FINISHED_KEY = "simulation.finished";

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    @Bean
    Jackson2JsonMessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}