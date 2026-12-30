package com.edetech.recordservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Exchange, file et format JSON des événements publiés vers analysis-service. */
@Configuration
@ConditionalOnProperty(name = "recording.events.publisher", havingValue = "rabbit", matchIfMissing = true)
public class RabbitConfig {

    public static final String EXCHANGE = "edetech.events";
    public static final String ROUTING_KEY = "recording.transcribed";
    public static final String ANALYSIS_QUEUE = "analysis.recording-transcribed";

    @Bean
    TopicExchange eventsExchange() {
        return new TopicExchange(EXCHANGE);
    }

    /** File durable : les messages attendent si analysis-service est arrêté. */
    @Bean
    Queue analysisQueue() {
        return QueueBuilder.durable(ANALYSIS_QUEUE).build();
    }

    @Bean
    Binding analysisBinding(Queue analysisQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(analysisQueue).to(eventsExchange).with(ROUTING_KEY);
    }

    @Bean
    Jackson2JsonMessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
