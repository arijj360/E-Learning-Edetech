package tn.esprit.edetech.feedbackservice.messaging;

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
 * RabbitMQ topology shared with user-progress-service.
 * - feedback-service PUBLISHES "feedback.created" (user notification is handled asynchronously by user-progress-service).
 * - feedback-service CONSUMES "user.deleted" (asynchronous cleanup of the user's feedbacks).
 */
@Configuration
public class RabbitConfig {

    public static final String EVENT_EXCHANGE = "edetech.events";
    public static final String FEEDBACK_CREATED_KEY = "feedback.created";
    public static final String USER_DELETED_QUEUE = "feedback.user-deleted";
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
    public Queue userDeletedQueue() {
        return QueueBuilder.durable(USER_DELETED_QUEUE).build();
    }

    @Bean
    public Binding userDeletedBinding() {
        return BindingBuilder.bind(userDeletedQueue()).to(eventExchange()).with(USER_DELETED_KEY);
    }
}
