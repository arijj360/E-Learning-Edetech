package tn.esprit.edetech.feedbackservice.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration RabbitMQ pour les échanges asynchrones avec user-progress-service
 * et les événements de validation du microservice feedback.
 */
@Configuration
public class RabbitMQConfig {

    public static final String ORAL_PLATFORM_EXCHANGE = "oral-platform.events";
    public static final String FEEDBACK_VALIDATED_ROUTING_KEY = "feedback.validated";

    public static final String EDETECH_EXCHANGE = "edetech.events";
    public static final String ANALYSIS_QUEUE = "feedback.analysis-completed";

    @Bean
    public Queue analysisFailedQueue() {
        return QueueBuilder.durable(ANALYSIS_QUEUE + ".failed").build();
    }

    @Bean
    public Queue analysisCompletedQueue() {
        return QueueBuilder.durable(ANALYSIS_QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(ANALYSIS_QUEUE + ".failed").build();
    }

    @Bean
    public Binding analysisCompletedBinding(
            @Qualifier("analysisCompletedQueue") Queue queue,
            @Qualifier("edetechExchange") TopicExchange exchange) {
        return BindingBuilder.bind(queue).to(exchange).with("analysis.completed");
    }

    public static final String USER_DELETED_QUEUE = "feedback.user-deleted";
    public static final String USER_DELETED_ROUTING_KEY = "user.deleted";
    public static final String FEEDBACK_CREATED_ROUTING_KEY = "feedback.created";

    @Bean
    public TopicExchange oralPlatformExchange() {
        return new TopicExchange(ORAL_PLATFORM_EXCHANGE, true, false);
    }

    @Bean
    public TopicExchange edetechExchange() {
        return new TopicExchange(EDETECH_EXCHANGE, true, false);
    }

    @Bean
    public Queue userDeletedQueue() {
        return QueueBuilder.durable(USER_DELETED_QUEUE).build();
    }

    @Bean
    public Binding userDeletedBinding(
            @Qualifier("userDeletedQueue") Queue userDeletedQueue,
            @Qualifier("edetechExchange") TopicExchange edetechExchange) {
        return BindingBuilder.bind(userDeletedQueue)
                .to(edetechExchange)
                .with(USER_DELETED_ROUTING_KEY);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter jsonMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter);
        return template;
    }
}
