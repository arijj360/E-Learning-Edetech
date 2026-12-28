package tn.esprit.edetech.analysisservice.config;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * File RabbitMQ alimentee par record-service.
 *
 * <p>record-service publie sur l'exchange {@code edetech.events} avec la cle
 * {@code recording.transcribed}. La file est declaree ici aussi, avec les memes
 * parametres, pour que analysis-service puisse demarrer avant record-service.</p>
 */
@Configuration
public class RabbitConfig {

    public static final String RECORDING_TRANSCRIBED_QUEUE = "analysis.recording-transcribed";

    @Bean
    Queue recordingTranscribedQueue() {
        return QueueBuilder.durable(RECORDING_TRANSCRIBED_QUEUE).build();
    }

    /** Les messages arrivent en JSON. */
    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
