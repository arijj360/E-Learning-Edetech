package tn.esprit.edetech.feedbackservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;
import tn.esprit.edetech.feedbackservice.config.RabbitMQConfig;
import tn.esprit.edetech.feedbackservice.entities.Feedback;

/**
 * Producteur RabbitMQ publiant les événements métier du microservice feedback.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FeedbackEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishFeedbackCreated(Feedback feedback) {
        double averageScore = computeAverageScore(feedback);
        FeedbackCreatedEvent event = new FeedbackCreatedEvent(
                feedback.getId(),
                feedback.getUserId(),
                feedback.getEstimatedLevel(),
                averageScore
        );
        sendSafely(RabbitMQConfig.EDETECH_EXCHANGE, RabbitMQConfig.FEEDBACK_CREATED_ROUTING_KEY, event);
    }

    public void publishFeedbackValidated(Feedback feedback) {
        double averageScore = computeAverageScore(feedback);
        FeedbackValidatedEvent event = new FeedbackValidatedEvent(
                feedback.getId(),
                feedback.getRecordingId(),
                feedback.getUserId(),
                feedback.getStatus() != null ? feedback.getStatus().name() : null,
                averageScore
        );
        sendSafely(RabbitMQConfig.ORAL_PLATFORM_EXCHANGE, RabbitMQConfig.FEEDBACK_VALIDATED_ROUTING_KEY, event);
    }

    private void sendSafely(String exchange, String routingKey, Object payload) {
        try {
            rabbitTemplate.convertAndSend(exchange, routingKey, payload);
            log.info("Événement publié sur {} [{}]: {}", exchange, routingKey, payload);
        } catch (Exception ex) {
            log.warn("Broker RabbitMQ indisponible, événement {} non publié ({}): {}",
                    routingKey, exchange, ex.getMessage());
        }
    }

    private double computeAverageScore(Feedback feedback) {
        double grammar = feedback.getGrammarScore() != null ? feedback.getGrammarScore() : 0.0;
        double lexicon = feedback.getLexiconScore() != null ? feedback.getLexiconScore() : 0.0;
        double intonation = feedback.getIntonationScore() != null ? feedback.getIntonationScore() : 0.0;
        return Math.round(((grammar + lexicon + intonation) / 3.0) * 100.0) / 100.0;
    }
}
