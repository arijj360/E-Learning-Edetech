package tn.esprit.edetech.feedbackservice.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/**
 * Asynchronous producer: notifies user-progress-service that a new feedback exists.
 * Fire-and-forget: a broker outage never blocks feedback creation.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class FeedbackEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishFeedbackCreated(FeedbackCreatedEvent event) {
        try {
            rabbitTemplate.convertAndSend(RabbitConfig.EVENT_EXCHANGE, RabbitConfig.FEEDBACK_CREATED_KEY, event);
            log.info("Published feedback.created event for feedbackId={} userId={}",
                    event.feedbackId(), event.userId());
        } catch (Exception ex) {
            log.error("Failed to publish feedback.created event for feedbackId={}: {}",
                    event.feedbackId(), ex.getMessage());
        }
    }
}
