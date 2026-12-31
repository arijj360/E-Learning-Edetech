package com.edetech.recordservice.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Événements publiés vers analysis-service et reçus de feedback-service, en JSON. */
@Configuration
@ConditionalOnProperty(name = "recording.events.publisher", havingValue = "rabbit", matchIfMissing = true)
public class RabbitConfig {

    public static final String EXCHANGE = "edetech.events";
    public static final String ROUTING_KEY = "recording.transcribed";
    public static final String ANALYSIS_QUEUE = "analysis.recording-transcribed";

    /** Exchange et clé définis par feedback-service. */
    public static final String FEEDBACK_EXCHANGE = "oral-platform.events";
    public static final String FEEDBACK_ROUTING_KEY = "feedback.validated";
    public static final String FEEDBACK_QUEUE = "record.feedback-validated";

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

    /** Déclaré ici aussi, avec les mêmes paramètres, pour pouvoir démarrer avant feedback-service. */
    @Bean
    TopicExchange feedbackExchange() {
        return new TopicExchange(FEEDBACK_EXCHANGE);
    }

    @Bean
    Queue feedbackQueue() {
        return QueueBuilder.durable(FEEDBACK_QUEUE).build();
    }

    @Bean
    Binding feedbackBinding(Queue feedbackQueue, TopicExchange feedbackExchange) {
        return BindingBuilder.bind(feedbackQueue).to(feedbackExchange).with(FEEDBACK_ROUTING_KEY);
    }

    @Bean
    Jackson2JsonMessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        return new Jackson2JsonMessageConverter(objectMapper);
    }
}
