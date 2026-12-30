package com.oralis.userprogress.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * RabbitMQ topology shared with feedback-service.
 * - user-progress-service CONSUMES "feedback.created" (asynchronous notification of the user's result).
 * - user-progress-service PUBLISHES "user.deleted" (asynchronous cleanup of feedbacks).
 */
@Configuration
public class RabbitConfig {

    public static final String EVENT_EXCHANGE = "edetech.events";
    public static final String FEEDBACK_CREATED_QUEUE = "user-progress.feedback-created";
    public static final String FEEDBACK_CREATED_KEY = "feedback.created";
    public static final String USER_DELETED_KEY = "user.deleted";

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public TopicExchange eventExchange() {
        return ExchangeBuilder.topicExchange(EVENT_EXCHANGE).durable(true).build();
    }

    @Bean
    public Queue feedbackCreatedQueue() {
        return QueueBuilder.durable(FEEDBACK_CREATED_QUEUE).build();
    }

    @Bean
    public Binding feedbackCreatedBinding() {
        return BindingBuilder.bind(feedbackCreatedQueue()).to(eventExchange()).with(FEEDBACK_CREATED_KEY);
    }
}
